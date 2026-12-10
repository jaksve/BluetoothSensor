package com.example.bluetoothsensor.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluetoothsensor.recording.RecordingService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartMeasurement: (source: String, deviceAddress: String) -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.startScan() }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(title = { Text("Arm elevation monitor") })
        Spacer(modifier = Modifier.height(16.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.source == SensorSource.INTERNAL,
                onClick = { viewModel.selectSource(SensorSource.INTERNAL) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            ) { Text("Internal sensor") }
            SegmentedButton(
                selected = state.source == SensorSource.BLUETOOTH,
                onClick = { viewModel.selectSource(SensorSource.BLUETOOTH) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            ) { Text("Bluetooth (Polar)") }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.source == SensorSource.BLUETOOTH) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { permissionLauncher.launch(permissions) }) {
                    Text(if (state.isScanning) "Scanning..." else "Scan for devices")
                }
            }
            if (state.isScanning) {
                Spacer(modifier = Modifier.height(8.dp))
                CircularProgressIndicator()
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.devices) { device ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { viewModel.selectDevice(device) },
                    ) {
                        Text(
                            text = (device.name ?: "Unknown device") + " (${device.address})",
                            modifier = Modifier.padding(12.dp),
                            style = if (state.selectedDeviceAddress == device.address) {
                                MaterialTheme.typography.bodyLarge
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                        )
                    }
                }
            }
            if (state.selectedDeviceAddress != null) {
                Text("Selected: ${state.selectedDeviceAddress}")
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        state.statusMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                onStartMeasurement(
                    state.source.name,
                    state.selectedDeviceAddress ?: "",
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.source != SensorSource.BLUETOOTH || state.selectedDeviceAddress != null,
        ) {
            Text("Start measurement")
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                if (state.backgroundRecording) {
                    RecordingService.stop(context)
                } else {
                    RecordingService.start(context)
                }
                viewModel.setBackgroundRecording(!state.backgroundRecording)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.backgroundRecording) "Stop background recording" else "Start background recording")
        }
        if (state.backgroundRecording) {
            Text(
                "Recording continues in the background while the notification is shown.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
            Text("Saved measurements")
        }
    }
}
