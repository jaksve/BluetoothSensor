package com.example.bluetoothsensor.ui.history

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluetoothsensor.export.CsvExporter
import com.example.bluetoothsensor.ui.graph.ElevationGraph
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementDetailScreen(
    onNavigateUp: () -> Unit,
    viewModel: MeasurementDetailViewModel = viewModel(),
) {
    val measurement by viewModel.measurement.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val data = measurement ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(CsvExporter.toCsv(data).toByteArray())
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(title = { Text("Measurement details") })
        Spacer(modifier = Modifier.height(8.dp))
        measurement?.let { m ->
            Text("Started: ${dateFormat.format(Date(m.startedAt))}")
            Text("Ended: ${dateFormat.format(Date(m.endedAt))}")
            Text("Source: ${m.source}")
            Spacer(modifier = Modifier.height(8.dp))
            ElevationGraph(
                samples = m.samples,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = { exportLauncher.launch("measurement_${m.id}.csv") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export CSV")
            }
        }
    }
}
