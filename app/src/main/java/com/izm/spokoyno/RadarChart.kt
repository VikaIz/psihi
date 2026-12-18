package com.izm.spokoyno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

data class RadarAxis(val label: String, val value: Float, val maxValue: Float)

@Composable
fun RadarChart(
    axes: List<RadarAxis>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    if (axes.isEmpty()) return
    val textMeasurer = rememberTextMeasurer()

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(32.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = minOf(size.width, size.height) / 2 * 0.7f
            val n = axes.size
            val angleStep = (2 * Math.PI / n).toFloat()

            // Сетка (3 уровня)
            for (level in 1..3) {
                val r = radius * level / 3f
                val path = Path()
                for (i in 0 until n) {
                    val angle = -Math.PI.toFloat() / 2 + i * angleStep
                    val x = center.x + r * cos(angle)
                    val y = center.y + r * sin(angle)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color = Color.Gray.copy(alpha = 0.3f), style = Stroke(width = 2f))
            }

            // Оси
            for (i in 0 until n) {
                val angle = -Math.PI.toFloat() / 2 + i * angleStep
                val x = center.x + radius * cos(angle)
                val y = center.y + radius * sin(angle)
                drawLine(Color.Gray.copy(alpha = 0.5f), center, Offset(x, y), strokeWidth = 2f)
            }

            // Данные
            val dataPath = Path()
            axes.forEachIndexed { i, axis ->
                val ratio = (axis.value / axis.maxValue).coerceIn(0f, 1f)
                val angle = -Math.PI.toFloat() / 2 + i * angleStep
                val x = center.x + radius * ratio * cos(angle)
                val y = center.y + radius * ratio * sin(angle)
                if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
            }
            dataPath.close()
            drawPath(dataPath, color = color.copy(alpha = 0.4f))
            drawPath(dataPath, color = color, style = Stroke(width = 4f))

            // Подписи
            axes.forEachIndexed { i, axis ->
                val angle = -Math.PI.toFloat() / 2 + i * angleStep
                val labelRadius = radius * 1.2f
                val x = center.x + labelRadius * cos(angle)
                val y = center.y + labelRadius * sin(angle)
                val textLayout = textMeasurer.measure(
                    text = axis.label,
                    style = TextStyle(fontSize = 11.sp, color = Color.DarkGray)
                )
                drawText(
                    textLayout,
                    topLeft = Offset(x - textLayout.size.width / 2, y - textLayout.size.height / 2)
                )
            }
        }
    }
}