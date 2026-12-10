package com.example.bluetoothsensor.ui.measurement

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluetoothsensor.ui.graph.ElevationGraph
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementScreen(
    onFinished: (measurementId: Long) -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: MeasurementViewModel = viewModel(),
) {
    val samples by viewModel.samples.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(viewModel.currentCsv().toByteArray())
            }
        }
    }

    LaunchedEffect(Unit) { viewModel.start() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(title = { Text(if (isRecording) "Measuring" else "Measurement ended") })
        Spacer(modifier = Modifier.height(8.dp))

        val latest = samples.lastOrNull()
        if (latest != null) {
            Text("EWMA: ${"%.1f".format(latest.ewmaDeg)}°   Fused: ${"%.1f".format(latest.fusedDeg)}°")
        }
        Spacer(modifier = Modifier.height(8.dp))

        ElevationGraph(
            samples = samples,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    scope.launch {
                        val id = viewModel.stop()
                        onFinished(id)
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Stop and save")
            }
            OutlinedButton(
                onClick = { exportLauncher.launch("measurement.csv") },
                modifier = Modifier.weight(1f),
            ) {
                Text("Export CSV")
            }
        }
    }
}
