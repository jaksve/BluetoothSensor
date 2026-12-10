package com.example.bluetoothsensor.sensor

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@SuppressLint("MissingPermission")
class BluetoothSensorHandler(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter
    private val calculator = ElevationCalculator()

    private var gatt: BluetoothGatt? = null

    fun deviceByAddress(address: String): BluetoothDevice? = adapter?.getRemoteDevice(address)

    fun startScan(): Flow<BluetoothDevice> = callbackFlow {
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null) {
            close(IllegalStateException("Bluetooth is not available on this device"))
            return@callbackFlow
        }
        val seen = mutableSetOf<String>()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                if (seen.add(device.address)) trySend(device)
            }

            override fun onScanFailed(errorCode: Int) {
                close(IllegalStateException("BLE scan failed with error $errorCode"))
            }
        }
        scanner.startScan(callback)
        awaitClose { scanner.stopScan(callback) }
    }

    fun connect(device: BluetoothDevice): Flow<ElevationReading> = callbackFlow {
        calculator.reset()
        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> gatt.discoverServices()
                    BluetoothProfile.STATE_DISCONNECTED -> close()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                val characteristic = gatt
                    .getService(POLAR_SERVICE_UUID)
                    ?.getCharacteristic(DATA_CHARACTERISTIC_UUID)
                if (characteristic != null) {
                    gatt.setCharacteristicNotification(characteristic, true)
                } else {
                    close(IllegalStateException("Polar data characteristic not found"))
                }
            }

            @Suppress("DEPRECATION")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
            ) {
                handleValue(characteristic.value)
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
            ) {
                handleValue(value)
            }

            private fun handleValue(value: ByteArray) {
                val reading = parse(value) ?: return
                trySend(reading)
            }
        }
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        awaitClose {
            gatt?.disconnect()
            gatt?.close()
            gatt = null
        }
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
    }

    private fun parse(data: ByteArray): ElevationReading? {
        if (data.size < 12) return null
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val ax = buffer.float.toDouble()
        val ay = buffer.float.toDouble()
        val az = buffer.float.toDouble()
        val wz = if (data.size >= 24) {
            buffer.position(12)
            buffer.float.toDouble()
        } else {
            0.0
        }
        return calculator.onSample(ax, ay, az, wz, System.nanoTime())
    }

    companion object {
        val POLAR_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val DATA_CHARACTERISTIC_UUID: UUID = UUID.fromString("00002a39-0000-1000-8000-00805f9b34fb")
    }
}
