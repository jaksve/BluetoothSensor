package com.example.bluetoothsensor.ui.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.bluetoothsensor.data.Sample

@Composable
fun ElevationGraph(
    samples: List<Sample>,
    modifier: Modifier = Modifier,
) {
    val ewmaColor = MaterialTheme.colorScheme.primary
    val fusedColor = MaterialTheme.colorScheme.onPrimary//secondary
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.weight(1f)) {
            val width = size.width
            val height = size.height
            val pad = 40f
            drawLine(axisColor, Offset(pad, pad), Offset(pad, height - pad), strokeWidth = 1f)
            drawLine(axisColor, Offset(pad, height - pad), Offset(width - pad, height - pad), strokeWidth = 1f)
            if (samples.size < 2) return@Canvas

            val minT = samples.first().timestampMs.toFloat()
            val maxT = samples.last().timestampMs.toFloat().coerceAtLeast(minT + 1f)
            fun xOf(t: Float) = pad + (t - minT) / (maxT - minT) * (width - 2 * pad)
            fun yOf(deg: Float) = (height - pad) - (deg.coerceIn(0f, 90f) / 90f) * (height - 2 * pad)

            fun drawSeries(value: (Sample) -> Double, color: Color) {
                val path = Path()
                samples.forEachIndexed { index, sample ->
                    val x = xOf(sample.timestampMs.toFloat())
                    val y = yOf(value(sample).toFloat())
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(width = 4f))
            }

            drawSeries({ it.ewmaDeg }, ewmaColor)
            drawSeries({ it.fusedDeg }, fusedColor)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            LegendDot(ewmaColor)
            Text("EWMA (linear acceleration)", style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.width(16.dp))
            LegendDot(fusedColor)
            Text("Fused (accel + gyro)", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun LegendDot(color: Color) {
    Canvas(modifier = Modifier.width(12.dp).height(12.dp)) {
        drawCircle(color)
    }
    Spacer(modifier = Modifier.width(4.dp))
}
