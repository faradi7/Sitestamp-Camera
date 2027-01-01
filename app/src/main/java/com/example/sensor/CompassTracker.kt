package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.model.CompassReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs

class CompassTracker(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationVectorSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _reading = MutableStateFlow(
        CompassReading(
            isAvailable = rotationVectorSensor != null ||
                (accelerometerSensor != null && magnetometerSensor != null)
        )
    )
    val reading: StateFlow<CompassReading> = _reading.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var smoothedAzimuth: Float? = null
    private var smoothedRoll = 0f
    private var smoothedPitch = 0f
    private var isStarted = false

    fun start() {
        if (isStarted) return
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(
                this,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_UI,
            )
            isStarted = true
        } else if (accelerometerSensor != null && magnetometerSensor != null) {
            sensorManager.registerListener(
                this,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_UI,
            )
            sensorManager.registerListener(
                this,
                magnetometerSensor,
                SensorManager.SENSOR_DELAY_UI,
            )
            isStarted = true
        } else {
            _reading.value = CompassReading(isAvailable = false)
        }
    }

    fun stop() {
        if (!isStarted) return
        sensorManager.unregisterListener(this)
        isStarted = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val gotMatrix = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                if (hasGeomagnetic) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else {
                    false
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasGeomagnetic = true
                if (hasGravity) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else {
                    false
                }
            }
            else -> false
        }

        if (!gotMatrix) return

        val screenRotation = displayManager
            ?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.rotation ?: Surface.ROTATION_0

        // Remap for upright camera holding (rear camera facing outward from screen)
        val (axisX, axisY) = when (screenRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Z to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Z
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Z to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Z
        }

        val matrixForOrientation = if (
            SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        ) {
            remappedMatrix
        } else {
            rotationMatrix
        }

        SensorManager.getOrientation(matrixForOrientation, orientationAngles)
        val rawAzimuth = ((orientationAngles[0] * (180.0 / PI)).toFloat() + 360f) % 360f
        val rawPitch = (orientationAngles[1] * (180.0 / PI)).toFloat()
        val rawRoll = (orientationAngles[2] * (180.0 / PI)).toFloat()

        // Shortest-arc low-pass smoothing for azimuth
        val alpha = 0.18f
        val prevAz = smoothedAzimuth
        val nextAz = if (prevAz == null) {
            rawAzimuth
        } else {
            var delta = rawAzimuth - prevAz
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            if (abs(delta) < 0.25f) prevAz else (prevAz + delta * alpha + 360f) % 360f
        }
        smoothedAzimuth = nextAz
        smoothedPitch += (rawPitch - smoothedPitch) * 0.2f
        smoothedRoll += (rawRoll - smoothedRoll) * 0.2f

        _reading.value = CompassReading(
            azimuthDegrees = nextAz,
            pitchDegrees = smoothedPitch,
            rollDegrees = smoothedRoll,
            isAvailable = true,
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
