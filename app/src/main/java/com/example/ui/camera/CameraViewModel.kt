package com.example.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.camera.StampRenderer
import com.example.data.SiteStampRepository
import com.example.data.local.CaptionPresetEntity
import com.example.data.local.PresetType
import com.example.data.local.SitePhotoEntity
import com.example.data.local.SiteTagEntity
import com.example.model.AspectRatioOption
import com.example.model.CaptureMode
import com.example.model.FlashModeOption
import com.example.model.LocationStatus
import com.example.model.PhaseTag
import com.example.model.StampConfig
import com.example.model.TagCategory
import com.example.model.TelemetryState
import com.example.sensor.CompassTracker
import com.example.sensor.LocationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface CameraEvent {
    data class PhotoSaved(val photoId: Long, val message: String) : CameraEvent
    data class Error(val message: String) : CameraEvent
}

class SiteStampViewModel(
    private val appContext: Context,
    val repository: SiteStampRepository,
    val locationTracker: LocationTracker,
    val compassTracker: CompassTracker,
    val stampRenderer: StampRenderer,
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureDefaultTagsSeeded()
        }
    }

    private val clockFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(500L)
        }
    }

    val telemetryState: StateFlow<TelemetryState> = combine(
        clockFlow,
        locationTracker.fix,
        compassTracker.reading,
    ) { millis, fix, compass ->
        TelemetryState(
            epochMillis = millis,
            location = fix,
            compass = compass,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TelemetryState(),
    )

    val stampConfig: StateFlow<StampConfig> = repository.stampConfig.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StampConfig(),
    )

    val allPhotos: StateFlow<List<SitePhotoEntity>> = repository.allPhotos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val latestPhoto: StateFlow<SitePhotoEntity?> = repository.latestPhoto.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val captionPresets: StateFlow<List<CaptionPresetEntity>> = repository.captionPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val projectPresets: StateFlow<List<CaptionPresetEntity>> = repository.projectPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val allTags: StateFlow<List<SiteTagEntity>> = repository.allTags.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(false)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _captureMode = MutableStateFlow(CaptureMode.PHOTO)
    val captureMode: StateFlow<CaptureMode> = _captureMode.asStateFlow()

    private val _isRecordingVideo = MutableStateFlow(false)
    val isRecordingVideo: StateFlow<Boolean> = _isRecordingVideo.asStateFlow()

    private val _isVideoPaused = MutableStateFlow(false)
    val isVideoPaused: StateFlow<Boolean> = _isVideoPaused.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _events = MutableSharedFlow<CameraEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    fun startSensors() {
        compassTracker.start()
        locationTracker.refreshPermissionState()
    }

    fun stopSensors() {
        compassTracker.stop()
        locationTracker.stop()
    }

    fun onLocationPermissionResult() {
        locationTracker.refreshPermissionState()
    }

    fun toggleCameraLens() {
        _isFrontCamera.value = !_isFrontCamera.value
    }

    fun setCaptureMode(mode: CaptureMode) {
        if (!_isRecordingVideo.value) {
            _captureMode.value = mode
        }
    }

    fun setRecordingState(recording: Boolean, elapsedSeconds: Int = 0, paused: Boolean = false) {
        _isRecordingVideo.value = recording
        _recordingSeconds.value = elapsedSeconds
        _isVideoPaused.value = if (recording) paused else false
    }

    fun updateConfig(transform: (StampConfig) -> StampConfig) {
        viewModelScope.launch {
            repository.preferences.updateConfig(transform)
        }
    }

    fun cycleFlashMode() {
        updateConfig { current ->
            val next = when (current.flashMode) {
                FlashModeOption.OFF -> FlashModeOption.AUTO
                FlashModeOption.AUTO -> FlashModeOption.ON
                FlashModeOption.ON -> FlashModeOption.OFF
            }
            current.copy(flashMode = next)
        }
    }

    fun cycleSelfTimer() {
        updateConfig { current ->
            val next = when (current.selfTimer) {
                com.example.model.SelfTimerOption.OFF -> com.example.model.SelfTimerOption.THREE
                com.example.model.SelfTimerOption.THREE -> com.example.model.SelfTimerOption.FIVE
                com.example.model.SelfTimerOption.FIVE -> com.example.model.SelfTimerOption.OFF
            }
            current.copy(selfTimer = next)
        }
    }

    fun cycleAspectRatio() {
        updateConfig { current ->
            val next = when (current.aspectRatio) {
                AspectRatioOption.FOUR_THREE -> AspectRatioOption.SIXTEEN_NINE
                AspectRatioOption.SIXTEEN_NINE -> AspectRatioOption.ONE_ONE
                AspectRatioOption.ONE_ONE -> AspectRatioOption.FULL
                AspectRatioOption.FULL -> AspectRatioOption.FOUR_THREE
            }
            current.copy(aspectRatio = next)
        }
    }

    fun saveCaptionFields(
        projectName: String,
        caption: String,
        inspectorName: String,
        phaseName: String,
        phaseShort: String,
        phaseColorHex: Long,
        weatherName: String,
        weatherColorHex: Long,
    ) {
        updateConfig {
            it.copy(
                projectName = projectName.trim(),
                caption = caption.trim(),
                inspectorName = inspectorName.trim(),
                phaseTagName = phaseName,
                phaseTagShort = phaseShort,
                phaseTagColorHex = phaseColorHex,
                weatherTagName = weatherName,
                weatherTagColorHex = weatherColorHex,
            )
        }
    }

    fun addCaptionPreset(text: String, phaseTag: String) {
        viewModelScope.launch {
            repository.addPreset(text, PresetType.CAPTION, phaseTag)
        }
    }

    fun addProjectPreset(text: String) {
        viewModelScope.launch {
            repository.addPreset(text, PresetType.PROJECT, PhaseTag.NONE.name)
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            repository.deletePreset(id)
        }
    }

    fun addTag(
        name: String,
        shortLabel: String,
        category: TagCategory,
        colorHex: Long,
    ) {
        viewModelScope.launch {
            val inserted = repository.addTag(name, shortLabel, category, colorHex)
            if (inserted) {
                _events.emit(CameraEvent.PhotoSaved(0L, "Tag \"$name\" added"))
            } else {
                _events.emit(CameraEvent.Error("Tag already exists or name is empty"))
            }
        }
    }

    fun deleteTag(id: Long) {
        viewModelScope.launch {
            repository.deleteTag(id)
            _events.emit(CameraEvent.PhotoSaved(0L, "Tag deleted"))
        }
    }

    fun exportTags(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val count = repository.exportTagsToUri(uri)
                _events.emit(CameraEvent.PhotoSaved(0L, "Exported $count tags"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to export tags"))
            }
        }
    }

    fun importTags(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val count = repository.importTagsFromUri(uri)
                val msg = if (count > 0) "Imported $count new tags" else "No new tags to import (all duplicates)"
                _events.emit(CameraEvent.PhotoSaved(0L, msg))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Invalid tags JSON file"))
            }
        }
    }

    fun setCustomLogo(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val previousPath = stampConfig.value.customLogoPath
                val destFile = withContext(Dispatchers.IO) {
                    val file = File(appContext.filesDir, "custom_logo_${System.currentTimeMillis()}.png")
                    val bmp = stampRenderer.decodeWithExif(uri, maxDimension = 1200)
                        ?: error("Could not read selected logo image")
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    bmp.recycle()
                    if (previousPath.isNotBlank()) {
                        runCatching { File(previousPath).delete() }
                    }
                    file
                }
                repository.preferences.updateConfig {
                    it.copy(showLogo = true, customLogoPath = destFile.absolutePath)
                }
                _events.emit(CameraEvent.PhotoSaved(0L, "Custom logo updated"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to load logo image"))
            }
        }
    }

    fun resetCustomLogoToDefault() {
        viewModelScope.launch {
            val previousPath = stampConfig.value.customLogoPath
            withContext(Dispatchers.IO) {
                if (previousPath.isNotBlank()) {
                    runCatching { File(previousPath).delete() }
                }
            }
            repository.preferences.updateConfig {
                it.copy(customLogoPath = "", showLogo = true)
            }
            _events.emit(CameraEvent.PhotoSaved(0L, "Logo reset to PLN Enjiniring"))
        }
    }

    fun recordVideoSaved(uri: Uri, displayName: String, durationSeconds: Int) {
        val configSnapshot = stampConfig.value
        val telemetrySnapshot = telemetryState.value
        val captureTime = System.currentTimeMillis()
        val loc = telemetrySnapshot.location
        val hasLock = loc.status == LocationStatus.LOCKED

        viewModelScope.launch {
            runCatching {
                val id = repository.savePhotoRecord(
                    SitePhotoEntity(
                        uriString = uri.toString(),
                        displayName = displayName,
                        timestampMillis = captureTime,
                        latitude = if (hasLock) loc.latitude else null,
                        longitude = if (hasLock) loc.longitude else null,
                        altitudeMeters = if (hasLock) loc.altitudeMeters else null,
                        accuracyMeters = if (hasLock) loc.accuracyMeters else null,
                        azimuthDegrees = if (telemetrySnapshot.compass.isAvailable) {
                            telemetrySnapshot.compass.azimuthDegrees
                        } else null,
                        addressLine = if (hasLock) loc.addressLine else "",
                        projectName = configSnapshot.projectName,
                        caption = configSnapshot.caption,
                        inspectorName = configSnapshot.inspectorName,
                        phaseTag = configSnapshot.phaseTagName,
                        stampStyle = configSnapshot.style.name,
                        widthPx = 0,
                        heightPx = 0,
                        mediaType = "VIDEO",
                        durationSeconds = durationSeconds,
                        weatherTag = configSnapshot.weatherTagName,
                        phaseColorHex = configSnapshot.phaseTagColorHex,
                    )
                )
                _events.emit(CameraEvent.PhotoSaved(id, "Video saved to SiteStamp"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to save video metadata"))
            }
        }
    }

    fun processCapturedBitmap(
        bitmap: Bitmap,
        rotationDegrees: Int,
        mirrorHorizontally: Boolean,
    ) {
        if (_isCapturing.value) {
            bitmap.recycle()
            return
        }
        val configSnapshot = stampConfig.value
        val telemetrySnapshot = telemetryState.value
        val captureTime = System.currentTimeMillis()

        viewModelScope.launch {
            _isCapturing.value = true
            runCatching {
                val saved = stampRenderer.renderAndSave(
                    source = bitmap,
                    config = configSnapshot,
                    telemetry = telemetrySnapshot,
                    timestampMillis = captureTime,
                    mirrorHorizontally = mirrorHorizontally,
                    rotationDegrees = rotationDegrees,
                )
                bitmap.recycle()
                val loc = telemetrySnapshot.location
                val hasLock = loc.status == LocationStatus.LOCKED
                val id = repository.savePhotoRecord(
                    SitePhotoEntity(
                        uriString = saved.uri.toString(),
                        displayName = saved.displayName,
                        timestampMillis = captureTime,
                        latitude = if (hasLock) loc.latitude else null,
                        longitude = if (hasLock) loc.longitude else null,
                        altitudeMeters = if (hasLock) loc.altitudeMeters else null,
                        accuracyMeters = if (hasLock) loc.accuracyMeters else null,
                        azimuthDegrees = if (telemetrySnapshot.compass.isAvailable) {
                            telemetrySnapshot.compass.azimuthDegrees
                        } else null,
                        addressLine = if (hasLock) loc.addressLine else "",
                        projectName = configSnapshot.projectName,
                        caption = configSnapshot.caption,
                        inspectorName = configSnapshot.inspectorName,
                        phaseTag = configSnapshot.phaseTagName,
                        stampStyle = configSnapshot.style.name,
                        widthPx = saved.widthPx,
                        heightPx = saved.heightPx,
                        mediaType = "PHOTO",
                        durationSeconds = 0,
                        weatherTag = configSnapshot.weatherTagName,
                        phaseColorHex = configSnapshot.phaseTagColorHex,
                    )
                )
                _events.emit(CameraEvent.PhotoSaved(id, "Stamped photo saved to SiteStamp"))
            }.onFailure { err ->
                if (!bitmap.isRecycled) bitmap.recycle()
                _events.emit(CameraEvent.Error(err.message ?: "Failed to save stamped photo"))
            }
            _isCapturing.value = false
        }
    }

    fun importAndStampUri(uri: Uri) {
        val configSnapshot = stampConfig.value
        val telemetrySnapshot = telemetryState.value
        val stampTime = System.currentTimeMillis()

        viewModelScope.launch {
            _isCapturing.value = true
            runCatching {
                val bitmap = withContext(Dispatchers.IO) {
                    stampRenderer.decodeWithExif(uri, maxDimension = 2400)
                } ?: error("Could not decode selected photo")

                val saved = stampRenderer.renderAndSave(
                    source = bitmap,
                    config = configSnapshot,
                    telemetry = telemetrySnapshot,
                    timestampMillis = stampTime,
                    mirrorHorizontally = false,
                    rotationDegrees = 0,
                )
                bitmap.recycle()
                val loc = telemetrySnapshot.location
                val hasLock = loc.status == LocationStatus.LOCKED
                val id = repository.savePhotoRecord(
                    SitePhotoEntity(
                        uriString = saved.uri.toString(),
                        displayName = saved.displayName,
                        timestampMillis = stampTime,
                        latitude = if (hasLock) loc.latitude else null,
                        longitude = if (hasLock) loc.longitude else null,
                        altitudeMeters = if (hasLock) loc.altitudeMeters else null,
                        accuracyMeters = if (hasLock) loc.accuracyMeters else null,
                        azimuthDegrees = if (telemetrySnapshot.compass.isAvailable) {
                            telemetrySnapshot.compass.azimuthDegrees
                        } else null,
                        addressLine = if (hasLock) loc.addressLine else "",
                        projectName = configSnapshot.projectName,
                        caption = configSnapshot.caption,
                        inspectorName = configSnapshot.inspectorName,
                        phaseTag = configSnapshot.phaseTagName,
                        stampStyle = configSnapshot.style.name,
                        widthPx = saved.widthPx,
                        heightPx = saved.heightPx,
                        mediaType = "PHOTO",
                        durationSeconds = 0,
                        weatherTag = configSnapshot.weatherTagName,
                        phaseColorHex = configSnapshot.phaseTagColorHex,
                    )
                )
                _events.emit(CameraEvent.PhotoSaved(id, "Imported photo stamped & saved"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to stamp imported photo"))
            }
            _isCapturing.value = false
        }
    }

    fun updatePhotoMetadata(
        id: Long,
        projectName: String,
        caption: String,
        inspectorName: String,
        phaseTag: String,
        phaseColorHex: Long,
        weatherTag: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updatePhotoMetadata(
                    id = id,
                    projectName = projectName,
                    caption = caption,
                    inspectorName = inspectorName,
                    phaseTag = phaseTag,
                    phaseColorHex = phaseColorHex,
                    weatherTag = weatherTag,
                )
                _events.emit(CameraEvent.PhotoSaved(id, "Metadata updated"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to update metadata"))
            }
        }
    }

    fun exportReportCsv(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val count = repository.exportReportCsvToUri(uri)
                _events.emit(CameraEvent.PhotoSaved(0L, "Exported CSV report ($count items)"))
            }.onFailure { err ->
                _events.emit(CameraEvent.Error(err.message ?: "Failed to export CSV report"))
            }
        }
    }

    fun deletePhoto(photo: SitePhotoEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePhoto(photo)
            onDeleted()
        }
    }

    override fun onCleared() {
        stopSensors()
        stampRenderer.releaseOverlayCache()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val repository: SiteStampRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = context.applicationContext
            return SiteStampViewModel(
                appContext = app,
                repository = repository,
                locationTracker = LocationTracker(app),
                compassTracker = CompassTracker(app),
                stampRenderer = StampRenderer(app),
            ) as T
        }
    }
}
