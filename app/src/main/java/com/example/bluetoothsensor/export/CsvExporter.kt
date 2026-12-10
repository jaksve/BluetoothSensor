package com.example.bluetoothsensor.export

import com.example.bluetoothsensor.data.Measurement
import com.example.bluetoothsensor.data.Sample

object CsvExporter {

    private const val HEADER = "timestamp_ms,ewma_elevation_deg,fused_elevation_deg"

    fun toCsv(measurement: Measurement): String = buildString {
        appendLine(HEADER)
        measurement.samples.forEach { sample ->
            appendLine("${sample.timestampMs},${sample.ewmaDeg},${sample.fusedDeg}")
        }
    }

    fun toCsv(samples: List<Sample>): String = buildString {
        appendLine(HEADER)
        samples.forEach { sample ->
            appendLine("${sample.timestampMs},${sample.ewmaDeg},${sample.fusedDeg}")
        }
    }
}
