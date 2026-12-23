package com.muz.wiridtasbih.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Tahap ketepatan kalibrasi sensor magnetometer telefon.
 */
enum class CalibrationLevel(val label: String) {
    HIGH("Tepat"),
    MEDIUM("Sederhana"),
    LOW("Rendah — Perlu Kalibrasi"),
    UNRELIABLE("Tidak Stabil — Kalibrasi Diperlukan")
}

/**
 * Bacaan sensor kompas masa nyata daripada Sensor Fusion + pemantauan medan magnet (uT).
 */
data class CompassSensorReading(
    val magneticAzimuthDeg: Float = 0f,
    val magneticFieldMicroTesla: Float = 0f,
    val magneticFieldStatus: MagneticFieldStatus = MagneticFieldStatus.NORMAL,
    val calibrationLevel: CalibrationLevel = CalibrationLevel.MEDIUM,
    val tiltDegrees: Float = 0f,
    val hasCompassSensor: Boolean = true,
    val usingRotationVector: Boolean = false,
    val hasValidHeading: Boolean = false
) {
    val needsCalibration: Boolean
        get() = calibrationLevel == CalibrationLevel.LOW ||
            calibrationLevel == CalibrationLevel.UNRELIABLE ||
            magneticFieldStatus == MagneticFieldStatus.INTERFERENCE
}

/**
 * Enjin sensor kompas kiblat berketepatan tinggi:
 * - Mengutamakan Sensor Fusion (TYPE_ROTATION_VECTOR: accelerometer + gyroscope + magnetometer)
 * - Sandaran automatik kepada TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD jika tiada gyroscope
 * - Penapis low-pass membulat (circular low-pass filter) bagi bacaan licin tanpa melompat di 0°/360°
 * - Pemantauan langsung ketepatan kalibrasi dan kekuatan medan magnet dalam microtesla (uT)
 */
class QiblaSensorEngine(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationVectorSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magnetometerSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val accelerometerSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val hasHardwareCompass: Boolean =
        rotationVectorSensor != null || (magnetometerSensor != null && accelerometerSensor != null)

    private val _reading = MutableStateFlow(
        CompassSensorReading(
            hasCompassSensor = hasHardwareCompass,
            usingRotationVector = rotationVectorSensor != null
        )
    )
    val reading: StateFlow<CompassSensorReading> = _reading.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var smoothedAzimuth: Float = 0f
    private var hasSmoothedInit = false
    private var isRunning = false
    private var lastEmitMillis = 0L

    fun start() {
        if (isRunning || !hasHardwareCompass) return
        isRunning = true
        hasSmoothedInit = false

        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
            // Magnetometer turut didaftarkan bagi membaca medan magnet sebenar (uT) & status kalibrasi
            if (magnetometerSensor != null) {
                sensorManager.registerListener(this, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            if (accelerometerSensor != null) {
                sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
            }
            if (magnetometerSensor != null) {
                sensorManager.registerListener(this, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false
        sensorManager.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor == null) return
        val relevant = sensor.type == Sensor.TYPE_MAGNETIC_FIELD ||
            (magnetometerSensor == null && sensor.type == Sensor.TYPE_ROTATION_VECTOR)
        if (!relevant) return

        val level = mapAccuracy(accuracy)
        _reading.update { it.copy(calibrationLevel = level) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val mx = event.values[0]
                val my = event.values[1]
                val mz = event.values[2]
                val magnitudeUt = sqrt(mx * mx + my * my + mz * mz)
                val status = QiblaCalculator.evaluateMagneticField(magnitudeUt)
                val calLevel = mapAccuracy(event.accuracy)

                // Simpan untuk laluan sandaran (jika tiada rotation vector)
                geomagnetic[0] = LOW_PASS_FALLBACK * geomagnetic[0] + (1f - LOW_PASS_FALLBACK) * mx
                geomagnetic[1] = LOW_PASS_FALLBACK * geomagnetic[1] + (1f - LOW_PASS_FALLBACK) * my
                geomagnetic[2] = LOW_PASS_FALLBACK * geomagnetic[2] + (1f - LOW_PASS_FALLBACK) * mz
                hasGeomagnetic = true

                if (rotationVectorSensor == null && hasGravity) {
                    computeFallbackOrientation(magnitudeUt, status, calLevel)
                } else {
                    _reading.update {
                        it.copy(
                            magneticFieldMicroTesla = magnitudeUt,
                            magneticFieldStatus = status,
                            calibrationLevel = calLevel
                        )
                    }
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (rotationVectorSensor == null) {
                    gravity[0] = LOW_PASS_FALLBACK * gravity[0] + (1f - LOW_PASS_FALLBACK) * event.values[0]
                    gravity[1] = LOW_PASS_FALLBACK * gravity[1] + (1f - LOW_PASS_FALLBACK) * event.values[1]
                    gravity[2] = LOW_PASS_FALLBACK * gravity[2] + (1f - LOW_PASS_FALLBACK) * event.values[2]
                    hasGravity = true
                    if (hasGeomagnetic) {
                        val cur = _reading.value
                        computeFallbackOrientation(
                            cur.magneticFieldMicroTesla,
                            cur.magneticFieldStatus,
                            cur.calibrationLevel
                        )
                    }
                }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val (azimuthDeg, tiltDeg) = extractHeadingAndTilt(rotationMatrix)
                val filteredAzimuth = applyCircularLowPass(azimuthDeg)
                emitOrientationIfReady(
                    azimuthDeg = filteredAzimuth,
                    tiltDeg = tiltDeg,
                    calibrationFromEvent = if (magnetometerSensor == null) mapAccuracy(event.accuracy) else null
                )
            }
        }
    }

    private fun computeFallbackOrientation(
        magnitudeUt: Float,
        fieldStatus: MagneticFieldStatus,
        calLevel: CalibrationLevel
    ) {
        val success = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        if (!success) return
        val (azimuthDeg, tiltDeg) = extractHeadingAndTilt(rotationMatrix)
        val filteredAzimuth = applyCircularLowPass(azimuthDeg)
        val now = System.currentTimeMillis()
        if (now - lastEmitMillis < MIN_EMIT_INTERVAL_MS && _reading.value.hasValidHeading) return
        lastEmitMillis = now

        _reading.update {
            it.copy(
                magneticAzimuthDeg = filteredAzimuth,
                magneticFieldMicroTesla = magnitudeUt,
                magneticFieldStatus = fieldStatus,
                calibrationLevel = calLevel,
                tiltDegrees = tiltDeg,
                hasValidHeading = true
            )
        }
    }

    private fun extractHeadingAndTilt(matrix: FloatArray): Pair<Float, Float> {
        // Semak kecondongan asal (pitch & roll)
        SensorManager.getOrientation(matrix, orientationAngles)
        val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
        val tiltDeg = maxOf(abs(pitchDeg), abs(rollDeg))

        // Jika telefon dipegang hampir tegak (>55°), remap paksi supaya heading kekal stabil
        val azimuthRad = if (abs(pitchDeg) > 55f) {
            SensorManager.remapCoordinateSystem(
                matrix,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                remappedMatrix
            )
            SensorManager.getOrientation(remappedMatrix, orientationAngles)
            orientationAngles[0]
        } else {
            orientationAngles[0]
        }

        val rawDeg = QiblaCalculator.normalizeDegrees(Math.toDegrees(azimuthRad.toDouble()).toFloat())
        return rawDeg to tiltDeg
    }

    private fun applyCircularLowPass(newAzimuth: Float): Float {
        if (!hasSmoothedInit) {
            smoothedAzimuth = newAzimuth
            hasSmoothedInit = true
            return smoothedAzimuth
        }
        val delta = QiblaCalculator.shortestAngleDelta(smoothedAzimuth, newAzimuth)
        smoothedAzimuth = QiblaCalculator.normalizeDegrees(smoothedAzimuth + delta * CIRCULAR_ALPHA)
        return smoothedAzimuth
    }

    private fun emitOrientationIfReady(
        azimuthDeg: Float,
        tiltDeg: Float,
        calibrationFromEvent: CalibrationLevel?
    ) {
        val now = System.currentTimeMillis()
        if (now - lastEmitMillis < MIN_EMIT_INTERVAL_MS && _reading.value.hasValidHeading) return
        lastEmitMillis = now

        _reading.update { cur ->
            cur.copy(
                magneticAzimuthDeg = azimuthDeg,
                tiltDegrees = tiltDeg,
                calibrationLevel = calibrationFromEvent ?: cur.calibrationLevel,
                hasValidHeading = true
            )
        }
    }

    private fun mapAccuracy(accuracy: Int): CalibrationLevel = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CalibrationLevel.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CalibrationLevel.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CalibrationLevel.LOW
        else -> CalibrationLevel.UNRELIABLE
    }

    companion object {
        private const val CIRCULAR_ALPHA = 0.18f
        private const val LOW_PASS_FALLBACK = 0.80f
        private const val MIN_EMIT_INTERVAL_MS = 32L
    }
}
