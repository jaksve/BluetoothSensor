package com.example.bluetoothsensor.ui.measurement

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.bluetoothsensor.data.MeasurementDatabase
import com.example.bluetoothsensor.data.MeasurementEntity
import com.example.bluetoothsensor.data.Sample
import com.example.bluetoothsensor.data.SampleEntity
import com.example.bluetoothsensor.export.CsvExporter
import com.example.bluetoothsensor.sensor.BluetoothSensorHandler
import com.example.bluetoothsensor.sensor.ElevationReading
import com.example.bluetoothsensor.sensor.SensorHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MeasurementViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val source: String = savedStateHandle["source"] ?: "INTERNAL"
    private val deviceAddress: String = savedStateHandle["deviceAddress"] ?: ""

    private var sensorHandler: SensorHandler? = null
    private var bluetoothHandler: BluetoothSensorHandler? = null

    private val _samples = MutableStateFlow<List<Sample>>(emptyList())
    val samples: StateFlow<List<Sample>> = _samples.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private var startedAt = 0L

    fun start() {
        if (_isRecording.value) return
        startedAt = System.currentTimeMillis()
        _isRecording.value = true
        val app = getApplication<Application>()
        if (source == "BLUETOOTH" && deviceAddress.isNotEmpty()) {
            val handler = BluetoothSensorHandler(app)
            bluetoothHandler = handler
            val device = handler.deviceByAddress(deviceAddress)
            if (device == null) {
                _isRecording.value = false
                return
            }
            viewModelScope.launch {
                handler.connect(device).collect { emit(it) }
            }
        } else {
            val handler = SensorHandler(app)
            sensorHandler = handler
            viewModelScope.launch {
                handler.start().collect { emit(it) }
            }
        }
    }

    private fun emit(reading: ElevationReading) {
        val sample = Sample(
            timestampMs = reading.timestampNs / 1_000_000,
            ewmaDeg = reading.ewmaAngleDeg,
            fusedDeg = reading.fusedAngleDeg,
        )
        _samples.update { it + sample }
    }

    suspend fun stop(): Long {
        _isRecording.value = false
        sensorHandler?.stop()
        bluetoothHandler?.disconnect()
        val dao = MeasurementDatabase.get(getApplication()).measurementDao()
        val id = dao.insertMeasurement(
            MeasurementEntity(
                startedAt = startedAt,
                endedAt = System.currentTimeMillis(),
                source = source,
            ),
        )
        dao.insertSamples(
            _samples.value.map {
                SampleEntity(
                    measurementId = id,
                    timestampMs = it.timestampMs,
                    ewmaDeg = it.ewmaDeg,
                    fusedDeg = it.fusedDeg,
                )
            },
        )
        return id
    }

    fun currentCsv(): String = CsvExporter.toCsv(_samples.value)
}
