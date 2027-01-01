package com.example.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.LocationFix
import com.example.model.LocationStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class LocationTracker(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _fix = MutableStateFlow(
        LocationFix(
            status = if (hasLocationPermission()) LocationStatus.SEARCHING else LocationStatus.NO_PERMISSION
        )
    )
    val fix: StateFlow<LocationFix> = _fix.asStateFlow()

    private var isStarted = false
    private var usingFallback = false
    private var lastGeocodedLocation: Location? = null
    private var currentAddress: String = ""

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { handleLocation(it) }
        }
    }

    private val fallbackListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasLocationPermission()) {
            _fix.value = LocationFix(status = LocationStatus.NO_PERMISSION)
            return
        }
        if (isStarted) return
        isStarted = true
        if (_fix.value.status != LocationStatus.LOCKED) {
            _fix.value = _fix.value.copy(status = LocationStatus.SEARCHING)
        }

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        val request = LocationRequest.Builder(
            if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            2500L,
        )
            .setMinUpdateIntervalMillis(1000L)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) handleLocation(loc)
            }
            fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
                .addOnFailureListener {
                    startLocationManagerFallback()
                }
        }.onFailure {
            startLocationManagerFallback()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationManagerFallback() {
        if (!hasLocationPermission() || usingFallback) return
        usingFallback = true
        runCatching {
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            var subscribedAny = false
            for (provider in providers) {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.getLastKnownLocation(provider)?.let { handleLocation(it) }
                    locationManager.requestLocationUpdates(
                        provider,
                        2500L,
                        1f,
                        fallbackListener,
                        Looper.getMainLooper(),
                    )
                    subscribedAny = true
                }
            }
            if (!subscribedAny && _fix.value.status != LocationStatus.LOCKED) {
                _fix.value = _fix.value.copy(status = LocationStatus.UNAVAILABLE)
            }
        }.onFailure {
            if (_fix.value.status != LocationStatus.LOCKED) {
                _fix.value = _fix.value.copy(status = LocationStatus.UNAVAILABLE)
            }
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
        if (usingFallback) {
            runCatching { locationManager.removeUpdates(fallbackListener) }
            usingFallback = false
        }
    }

    fun refreshPermissionState() {
        if (hasLocationPermission()) {
            start()
        } else {
            stop()
            _fix.value = LocationFix(status = LocationStatus.NO_PERMISSION)
        }
    }

    private fun handleLocation(location: Location) {
        val alt = if (location.hasAltitude()) location.altitude else null
        val acc = if (location.hasAccuracy()) location.accuracy else null
        _fix.value = LocationFix(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = alt,
            accuracyMeters = acc,
            addressLine = currentAddress,
            timestampMillis = location.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
            status = LocationStatus.LOCKED,
        )

        val prev = lastGeocodedLocation
        val movedEnough = prev == null || prev.distanceTo(location) > 25f
        if (movedEnough || currentAddress.isBlank()) {
            lastGeocodedLocation = Location(location)
            reverseGeocode(location.latitude, location.longitude)
        }
    }

    private fun reverseGeocode(lat: Double, lon: Double) {
        if (!Geocoder.isPresent()) return
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    val formatted = formatBestAddress(addresses)
                    if (formatted.isNotBlank()) {
                        currentAddress = formatted
                        _fix.value = _fix.value.copy(addressLine = formatted)
                    }
                }
            }
        } else {
            scope.launch {
                val formatted = runCatching {
                    @Suppress("DEPRECATION")
                    val list = geocoder.getFromLocation(lat, lon, 1).orEmpty()
                    formatBestAddress(list)
                }.getOrDefault("")
                if (formatted.isNotBlank()) {
                    currentAddress = formatted
                    _fix.value = _fix.value.copy(addressLine = formatted)
                }
            }
        }
    }

    private fun formatBestAddress(addresses: List<Address>): String {
        val first = addresses.firstOrNull() ?: return ""
        val line = first.getAddressLine(0)
        if (!line.isNullOrBlank()) return line
        return listOfNotNull(
            first.subThoroughfare,
            first.thoroughfare,
            first.locality,
            first.adminArea,
            first.postalCode,
        ).joinToString(" ").trim()
    }
}
