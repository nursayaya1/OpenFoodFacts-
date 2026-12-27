package kz.sukaloriya.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.ui.AppColors
import kz.sukaloriya.ui.CalorieArc
import kz.sukaloriya.ui.GoalDialog
import kz.sukaloriya.ui.LoadingView
import kz.sukaloriya.ui.ProgressBar
import kotlin.math.abs

val KCAL_GOAL_RANGE = 800..6000

@Composable
fun HomeScreen(viewModel: HomeViewModel, onAddFood: (Meal) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showGoalDialog by remember { mutableStateOf(false) }

    if (state.isLoading) {
        LoadingView()
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CaloriesCard(state, onGoalClick = { showGoalDialog = true })
        WaterCard(state.water, onAdd = viewModel::addWater, onReduce = viewModel::reduceWater)
        Text(stringResource(R.string.home_meals), style = MaterialTheme.typography.titleMedium)
        MealGrid(state.mealKcal, onAddFood)
    }

    if (showGoalDialog) {
        GoalDialog(
            title = stringResource(R.string.home_kcal_goal),
            current = state.kcal.goal,
            range = KCAL_GOAL_RANGE,
            errorText = stringResource(R.string.home_kcal_goal_error),
            onDismiss = { showGoalDialog = false },
            onSave = {
                viewModel.setCalorieGoal(it)
                showGoalDialog = false
            },
        )
    }
}

@Composable
private fun CaloriesCard(state: HomeUiState, onGoalClick: () -> Unit) {
    val track = Color.White.copy(alpha = 0.25f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.verticalGradient(listOf(AppColors.HeroStart, AppColors.HeroEnd)))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGoalClick) {
                Text(stringResource(R.string.action_change_goal), color = Color.White)
            }
        }
        CalorieArc(state.kcal.fraction, Color.White, track, Modifier.height(150.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${abs(state.kcal.left)}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    stringResource(if (state.kcal.left >= 0) R.string.home_left else R.string.home_over),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            LabeledKcal(stringResource(R.string.home_eaten), state.kcal.value)
            LabeledKcal(stringResource(R.string.home_goal), state.kcal.goal)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroBox(stringResource(R.string.macro_protein), state.protein, AppColors.Protein, Modifier.weight(1f))
            MacroBox(stringResource(R.string.macro_fat), state.fat, AppColors.Fat, Modifier.weight(1f))
            MacroBox(stringResource(R.string.macro_carbs), state.carbs, AppColors.Carbs, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LabeledKcal(label: String, kcal: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
        Text(
            stringResource(R.string.unit_kcal, kcal),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
    }
}

@Composable
private fun MacroBox(label: String, progress: Progress, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White.copy(alpha = 0.12f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        ProgressBar(progress.fraction, color, Color.White.copy(alpha = 0.25f))
        Text(
            stringResource(R.string.macro_of, progress.value, progress.goal),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun WaterCard(water: Progress, onAdd: () -> Unit, onReduce: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.home_water), style = MaterialTheme.typography.titleMedium)
                ProgressBar(water.fraction, AppColors.Water, AppColors.Water.copy(alpha = 0.2f))
                Text(
                    stringResource(R.string.water_progress, water.value, water.goal),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    if (water.left > 0) {
                        stringResource(R.string.home_water_left, water.left)
                    } else {
                        stringResource(R.string.home_water_done)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedIconButton(onClick = onReduce, enabled = water.value > 0) {
                Icon(
                    painterResource(R.drawable.ic_minus),
                    stringResource(R.string.water_reduce, HomeViewModel.GLASS_ML),
                )
            }
            FilledIconButton(onClick = onAdd) {
                Icon(Icons.Default.Add, stringResource(R.string.water_add, HomeViewModel.GLASS_ML))
            }
        }
    }
}

@Composable
private fun MealGrid(mealKcal: Map<Meal, Int>, onAddFood: (Meal) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Meal.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { meal ->
                    MealCard(meal, mealKcal[meal] ?: 0, { onAddFood(meal) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MealCard(meal: Meal, kcal: Int, onAdd: () -> Unit, modifier: Modifier) {
    val title = stringResource(meal.titleRes)
    Card(modifier) {
        Column(Modifier.padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 8.dp)) {
            Text("${meal.emoji} $title", style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.unit_kcal, kcal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(onClick = onAdd) {
                    Icon(Icons.Default.Add, stringResource(R.string.meal_add, title))
                }
            }
        }
    }
}
