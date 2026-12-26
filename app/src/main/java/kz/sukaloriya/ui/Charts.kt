package kz.sukaloriya.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/** Жарты шеңбер көрсеткіш. [progress]: 0..1, ішіне [content] салынады. */
@Composable
fun CalorieArc(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val animated by animateFloatAsState(progress, label = "arc")
    Box(modifier.aspectRatio(1.8f), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 14.dp.toPx()
            val stroke = Stroke(width, cap = StrokeCap.Round)
            val radius = minOf(size.width / 2, size.height) - width
            val topLeft = Offset(size.width / 2 - radius, size.height - radius - width / 2)
            val arcSize = Size(radius * 2, radius * 2)
            // 180°: сол жақ шет, 180° бұрылыс: оң жақ шетке дейін.
            drawArc(trackColor, 180f, 180f, useCenter = false, topLeft, arcSize, style = stroke)
            if (animated > 0f) {
                drawArc(color, 180f, 180f * animated, useCenter = false, topLeft, arcSize, style = stroke)
            }
        }
        content()
    }
}

@Composable
fun ProgressBar(progress: Float, color: Color, trackColor: Color, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.fillMaxWidth().height(8.dp),
        color = color,
        trackColor = trackColor,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Су стақаны. Су деңгейі [progress] бойынша көтеріледі. */
@Composable
fun WaterGlass(progress: Float, glassColor: Color, modifier: Modifier = Modifier) {
    val level by animateFloatAsState(progress, label = "water")
    Canvas(modifier.aspectRatio(0.85f)) {
        val inset = size.width * 0.16f
        val glass = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - inset, size.height)
            lineTo(inset, size.height)
            close()
        }
        drawPath(glass, glassColor)
        if (level > 0f) {
            val top = size.height * (1 - level)
            val wave = if (level < 1f) 10.dp.toPx() else 0f
            val water = Path().apply {
                moveTo(0f, top)
                cubicTo(size.width * 0.3f, top - wave * 2, size.width * 0.6f, top + wave * 2, size.width, top)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            // Су стақанның сыртына шықпайды.
            clipPath(glass) { drawPath(water, AppColors.Water) }
        }
    }
}
