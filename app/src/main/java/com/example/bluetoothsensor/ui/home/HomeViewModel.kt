package com.example.bluetoothsensor.ui.home

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bluetoothsensor.sensor.BluetoothSensorHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SensorSource { INTERNAL, BLUETOOTH }

data class HomeUiState(
    val source: SensorSource = SensorSource.INTERNAL,
    val isScanning: Boolean = false,
    val devices: List<BluetoothDevice> = emptyList(),
    val selectedDeviceAddress: String? = null,
    val backgroundRecording: Boolean = false,
    val statusMessage: String? = null,
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val bluetoothHandler = BluetoothSensorHandler(application)
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun selectSource(source: SensorSource) {
        _uiState.update { it.copy(source = source, selectedDeviceAddress = null) }
    }

    fun startScan() {
        _uiState.update { it.copy(isScanning = true, devices = emptyList(), statusMessage = null) }
        viewModelScope.launch {
            try {
                bluetoothHandler.startScan().collect { device ->
                    _uiState.update { state ->
                        if (state.devices.none { it.address == device.address }) {
                            state.copy(devices = state.devices + device)
                        } else {
                            state
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(statusMessage = e.message) }
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    fun selectDevice(device: BluetoothDevice) {
        _uiState.update { it.copy(selectedDeviceAddress = device.address, statusMessage = null) }
    }

    fun setBackgroundRecording(running: Boolean) {
        _uiState.update { it.copy(backgroundRecording = running) }
    }
}
