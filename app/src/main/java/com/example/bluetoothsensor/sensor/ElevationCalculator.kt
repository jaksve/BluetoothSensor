package com.example.bluetoothsensor.sensor

import kotlin.math.acos
import kotlin.math.sqrt

data class ElevationReading(
    val timestampNs: Long,
    val ewmaAngleDeg: Double,
    val fusedAngleDeg: Double,
)

class ElevationCalculator(private val alpha: Double = 0.98) {

    private var ewmaAngle = 0.0
    private var ewmaStarted = false
    private var gyroAngle = 0.0
    private var lastGyroNs = -1L

    fun reset() {
        ewmaAngle = 0.0
        ewmaStarted = false
        gyroAngle = 0.0
        lastGyroNs = -1L
    }

    fun onSample(
        ax: Double,
        ay: Double,
        az: Double,
        wz: Double,
        timestampNs: Long,
    ): ElevationReading {
        val rawLinear = linearAccelerationAngle(ax, ay, az)

        if (!ewmaStarted) {
            ewmaAngle = rawLinear
            ewmaStarted = true
        } else {
            ewmaAngle = alpha * rawLinear + (1.0 - alpha) * ewmaAngle
        }

        integrateGyroscope(wz, timestampNs)

        val fused = alpha * rawLinear + (1.0 - alpha) * gyroAngle
        return ElevationReading(timestampNs, ewmaAngle, fused)
    }

    private fun linearAccelerationAngle(ax: Double, ay: Double, az: Double): Double {
        val magnitude = sqrt(ax * ax + ay * ay + az * az)
        if (magnitude < 1e-6) return ewmaAngle
        val cos = (az / magnitude).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cos))
    }

    private fun integrateGyroscope(wz: Double, timestampNs: Long) {
        if (lastGyroNs >= 0L) {
            val dtSeconds = (timestampNs - lastGyroNs) / 1_000_000_000.0
            gyroAngle += Math.toDegrees(wz * dtSeconds)
        }
        lastGyroNs = timestampNs
    }
}
