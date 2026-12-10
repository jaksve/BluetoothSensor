package com.example.bluetoothsensor.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onOpenMeasurement: (id: Long) -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: HistoryViewModel = viewModel(),
) {
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(title = { Text("Saved measurements") })
        Spacer(modifier = Modifier.height(16.dp))
        if (measurements.isEmpty()) {
            Text("No measurements saved yet.")
        }
        LazyColumn {
            items(measurements) { measurement ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onOpenMeasurement(measurement.id) },
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Started: ${dateFormat.format(Date(measurement.startedAt))}")
                        Text("Source: ${measurement.source}")
                        Text("Samples: ${measurement.samples.size}")
                        val maxEwma = measurement.samples.maxOfOrNull { it.ewmaDeg }
                        if (maxEwma != null) {
                            Text("Max elevation (EWMA): ${"%.1f".format(maxEwma)}°")
                        }
                    }
                }
            }
        }
    }
}
