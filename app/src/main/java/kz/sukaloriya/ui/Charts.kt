package kz.sukaloriya.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val MAX_BAR_HEIGHT = 96
private val DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM")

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

data class DayBar(val date: LocalDate, val value: Int)

/** Апталық бағандар. Күнді басса, [onSelect] шақырылады, таңдалған күн қанық түспен тұрады. */
@Composable
fun WeekBars(bars: List<DayBar>, goal: Int, selected: LocalDate, color: Color, onSelect: (LocalDate) -> Unit) {
    // Ең биік баған: мақсат пен ең көп күннің үлкені.
    val max = maxOf(goal, bars.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        bars.forEach { bar ->
            val isSelected = bar.date == selected
            val weight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .selectable(isSelected, role = Role.Tab, onClick = { onSelect(bar.date) })
                    .height(MAX_BAR_HEIGHT.dp + 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text("${bar.value}", style = MaterialTheme.typography.labelSmall, fontWeight = weight, maxLines = 1)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((MAX_BAR_HEIGHT * bar.value / max).coerceAtLeast(2).dp)
                        .background(
                            if (isSelected) color else color.copy(alpha = 0.45f),
                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                        ),
                )
                Text(
                    bar.date.format(DAY_FORMAT),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = weight,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Сызықтық график. Нүктелердің ара қашықтығы күндердің айырмасына сай. */
@Composable
fun LineChart(points: List<Pair<LocalDate, Double>>, color: Color, modifier: Modifier = Modifier) {
    val firstDay = points.first().first.toEpochDay()
    val days = (points.last().first.toEpochDay() - firstDay).coerceAtLeast(1)
    val min = points.minOf { it.second }
    val max = points.maxOf { it.second }
    // Салмақ сәл ғана өзгерсе, график тым секірмеуі үшін ауқымы кемінде 2 бірлік.
    val range = maxOf(max - min, 2.0)
    val bottom = (min + max - range) / 2

    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        val pad = 8.dp.toPx()
        val offsets = points.map { (date, value) ->
            Offset(
                x = pad + (size.width - 2 * pad) * (date.toEpochDay() - firstDay) / days,
                y = pad + (size.height - 2 * pad) * (1 - (value - bottom) / range).toFloat(),
            )
        }
        offsets.zipWithNext { from, to ->
            drawLine(color, from, to, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        offsets.forEach { drawCircle(color, radius = 5.dp.toPx(), center = it) }
    }
}
