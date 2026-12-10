package com.example.bluetoothsensor.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class SensorHandler(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val handler = Handler(Looper.getMainLooper())
    private val calculator = ElevationCalculator()
    private val readings = MutableSharedFlow<ElevationReading>(extraBufferCapacity = 128)

    private var latestLinear: FloatArray? = null
    private var latestGyro: FloatArray? = null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_LINEAR_ACCELERATION -> latestLinear = event.values.clone()
                Sensor.TYPE_GYROSCOPE -> latestGyro = event.values.clone()
            }
            val linear = latestLinear
            val gyro = latestGyro
            if (linear != null && gyro != null) {
                readings.tryEmit(
                    calculator.onSample(
                        ax = linear[0].toDouble(),
                        ay = linear[1].toDouble(),
                        az = linear[2].toDouble(),
                        wz = gyro[2].toDouble(),
                        timestampNs = event.timestamp,
                    ),
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start(): Flow<ElevationReading> {
        calculator.reset()
        latestLinear = null
        latestGyro = null
        val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (linear != null) {
            sensorManager.registerListener(listener, linear, SensorManager.SENSOR_DELAY_GAME, handler)
        }
        if (gyro != null) {
            sensorManager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME, handler)
        }
        return readings
    }

    fun stop() {
        sensorManager.unregisterListener(listener)
    }
}
