package com.example.bluetoothsensor.recording

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.bluetoothsensor.R
import com.example.bluetoothsensor.data.MeasurementDao
import com.example.bluetoothsensor.data.MeasurementDatabase
import com.example.bluetoothsensor.data.MeasurementEntity
import com.example.bluetoothsensor.data.SampleEntity
import com.example.bluetoothsensor.sensor.SensorHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class RecordingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var sensorHandler: SensorHandler
    private var startedAt = 0L
    private var measurementId = -1L
    private val buffer = mutableListOf<SampleEntity>()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        startedAt = System.currentTimeMillis()
        sensorHandler = SensorHandler(this)
        scope.launch {
            val dao = MeasurementDatabase.get(this@RecordingService).measurementDao()
            measurementId = dao.insertMeasurement(
                MeasurementEntity(
                    startedAt = startedAt,
                    endedAt = startedAt,
                    source = SOURCE_BACKGROUND,
                ),
            )
            sensorHandler.start().collect { reading ->
                buffer.add(
                    SampleEntity(
                        measurementId = measurementId,
                        timestampMs = reading.timestampNs / 1_000_000,
                        ewmaDeg = reading.ewmaAngleDeg,
                        fusedDeg = reading.fusedAngleDeg,
                    ),
                )
                if (buffer.size >= FLUSH_THRESHOLD) flush(dao)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) stopSelf()
        return START_STICKY
    }

    override fun onDestroy() {
        sensorHandler.stop()
        runBlocking {
            val dao = MeasurementDatabase.get(this@RecordingService).measurementDao()
            flush(dao)
            if (measurementId >= 0) dao.updateEndTime(measurementId, System.currentTimeMillis())
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun flush(dao: MeasurementDao) {
        if (buffer.isEmpty()) return
        dao.insertSamples(buffer.toList())
        buffer.clear()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Background recording",
                NotificationManager.IMPORTANCE_LOW,
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle(getString(R.string.app_name))
        .setContentText("Arm elevation recording is running in the background")
        .setSmallIcon(android.R.drawable.ic_menu_compass)
        .setOngoing(true)
        .build()

    companion object {
        const val CHANNEL_ID = "recording"
        const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "com.example.bluetoothsensor.action.STOP"
        const val SOURCE_BACKGROUND = "BACKGROUND"
        private const val FLUSH_THRESHOLD = 200

        fun start(context: Context) {
            val intent = Intent(context, RecordingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, RecordingService::class.java).setAction(ACTION_STOP))
        }
    }
}
