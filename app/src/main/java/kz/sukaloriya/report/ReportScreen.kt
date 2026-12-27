package kz.sukaloriya.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.home.MacroGoals
import kz.sukaloriya.home.Progress
import kz.sukaloriya.ui.AppColors
import kz.sukaloriya.ui.DayBar
import kz.sukaloriya.ui.LoadingView
import kz.sukaloriya.ui.ProgressBar
import kz.sukaloriya.ui.WeekBars
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val FULL_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Composable
fun ReportScreen(viewModel: ReportViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selected = state.selected
    if (selected == null) {
        LoadingView()
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ReportCard(stringResource(R.string.report_kcal)) {
            WeekBars(
                bars = state.days.map { DayBar(it.date, it.food.kcal.roundToInt()) },
                goal = state.kcalGoal,
                selected = selected.date,
                color = MaterialTheme.colorScheme.primary,
                onSelect = viewModel::select,
            )
            Text(
                stringResource(R.string.report_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DayCard(selected, state.kcalGoal, state.waterGoalMl)
        ReportCard(stringResource(R.string.report_water)) {
            WeekBars(
                bars = state.days.map { DayBar(it.date, it.waterMl) },
                goal = state.waterGoalMl,
                selected = selected.date,
                color = AppColors.Water,
                onSelect = viewModel::select,
            )
        }
    }
}

/** Таңдалған күннің ішіндегісі: калория, ақуыз, май, көмірсу және су. */
@Composable
private fun DayCard(day: ReportDay, kcalGoal: Int, waterGoalMl: Int) {
    val food = day.food
    ReportCard(day.date.format(FULL_DATE)) {
        Text(
            stringResource(R.string.report_kcal_of, food.kcal.roundToInt(), kcalGoal),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        MacroRow(R.string.macro_protein, Progress(food.protein.roundToInt(), MacroGoals.protein(kcalGoal)), AppColors.Protein)
        MacroRow(R.string.macro_fat, Progress(food.fat.roundToInt(), MacroGoals.fat(kcalGoal)), AppColors.Fat)
        MacroRow(R.string.macro_carbs, Progress(food.carbs.roundToInt(), MacroGoals.carbs(kcalGoal)), AppColors.Carbs)
        val unknown = food.kcalWithoutMacros.roundToInt()
        if (unknown > 0) {
            Text(
                stringResource(R.string.report_unknown_macros, unknown),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val water = Progress(day.waterMl, waterGoalMl)
        LabeledBar(
            label = stringResource(R.string.home_water),
            value = stringResource(R.string.water_progress, water.value, water.goal),
            fraction = water.fraction,
            color = AppColors.Water,
        )
    }
}

@Composable
private fun MacroRow(labelRes: Int, progress: Progress, color: Color) = LabeledBar(
    label = stringResource(labelRes),
    value = stringResource(R.string.macro_of, progress.value, progress.goal),
    fraction = progress.fraction,
    color = color,
)

@Composable
private fun LabeledBar(label: String, value: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
        ProgressBar(fraction, color, color.copy(alpha = 0.2f))
    }
}

@Composable
private fun ReportCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
