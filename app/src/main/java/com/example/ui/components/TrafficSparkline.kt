package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun TrafficSparkline(
    samples: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        if (samples.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padY = 4.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val stepX = w / (samples.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { idx, value ->
            val clamped = value.coerceIn(0.02f, 1f)
            val x = idx * stepX
            val y = h - padY - (clamped * usableH)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (idx - 1) * stepX
                val prevClamped = samples[idx - 1].coerceIn(0.02f, 1f)
                val prevY = h - padY - (prevClamped * usableH)
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = h,
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        val lastVal = samples.last().coerceIn(0.02f, 1f)
        drawCircle(
            color = lineColor,
            radius = 3.dp.toPx(),
            center = Offset(w, h - padY - (lastVal * usableH)),
        )
    }
}
