package kz.sukaloriya.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.home.KCAL_GOAL_RANGE
import kz.sukaloriya.settings.UserProfile
import kz.sukaloriya.ui.AppColors
import kz.sukaloriya.ui.Avatar
import kz.sukaloriya.ui.GoalDialog
import kz.sukaloriya.ui.LineChart
import kz.sukaloriya.ui.LoadingView
import kz.sukaloriya.ui.NumberField
import kz.sukaloriya.ui.ProgressBar
import kz.sukaloriya.ui.decimalInRange
import kz.sukaloriya.water.WATER_GOAL_RANGE
import kz.sukaloriya.weight.WeightEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val WEIGHT_RANGE = 30..300
private val DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM")

private enum class ProfileDialog { WEIGHT, KCAL_GOAL, WATER_GOAL }

@Composable
fun ProfileScreen(viewModel: ProfileViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<ProfileDialog?>(null) }

    if (state.isLoading) {
        LoadingView()
        return
    }
    BackHandler(enabled = editing) { editing = false }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (editing) {
            ProfileForm(
                profile = state.profile,
                onCancel = { editing = false },
                onSave = {
                    viewModel.saveProfile(it)
                    editing = false
                },
            )
        } else {
            PersonCard(state.profile, onEdit = { editing = true })
            WeightCard(state.weights, onAdd = { dialog = ProfileDialog.WEIGHT })
            NormCard(state.norm, state.kcal.goal, onApply = viewModel::setCalorieGoal)
            GoalsCard(state, onChange = { dialog = it })
        }
    }

    val close = { dialog = null }
    when (dialog) {
        ProfileDialog.WEIGHT -> WeightDialog(
            current = state.weightKg,
            onDismiss = close,
            onSave = {
                viewModel.saveWeight(it)
                close()
            },
        )
        ProfileDialog.KCAL_GOAL -> GoalDialog(
            title = stringResource(R.string.home_kcal_goal),
            current = state.kcal.goal,
            range = KCAL_GOAL_RANGE,
            errorText = stringResource(R.string.home_kcal_goal_error),
            onDismiss = close,
            onSave = {
                viewModel.setCalorieGoal(it)
                close()
            },
        )
        ProfileDialog.WATER_GOAL -> GoalDialog(
            title = stringResource(R.string.water_goal),
            current = state.water.goal,
            range = WATER_GOAL_RANGE,
            errorText = stringResource(R.string.water_goal_error),
            onDismiss = close,
            onSave = {
                viewModel.setWaterGoal(it)
                close()
            },
        )
        null -> Unit
    }
}

@Composable
private fun PersonCard(profile: UserProfile, onEdit: () -> Unit) {
    Card(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(profile.name, size = 56.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    profile.name.ifEmpty { stringResource(R.string.profile_no_name) },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (profile.age != null && profile.heightCm != null) {
                    Text(stringResource(R.string.profile_body, profile.age, profile.heightCm))
                }
                HintText(stringResource(R.string.profile_local))
            }
            Icon(Icons.Default.Edit, stringResource(R.string.profile_edit))
        }
    }
}

@Composable
private fun WeightCard(weights: List<WeightEntry>, onAdd: () -> Unit) {
    ProfileCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.profile_weight), style = MaterialTheme.typography.titleMedium)
                weights.lastOrNull()?.let {
                    Text(
                        stringResource(R.string.profile_weight_value, it.kg),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            FilledTonalButton(onClick = onAdd) { Text(stringResource(R.string.profile_weight_add)) }
        }
        when (weights.size) {
            0 -> HintText(stringResource(R.string.profile_weight_empty))
            1 -> HintText(stringResource(R.string.profile_weight_one))
            else -> WeightChart(weights)
        }
    }
}

@Composable
private fun WeightChart(weights: List<WeightEntry>) {
    LineChart(
        points = weights.map { LocalDate.ofEpochDay(it.epochDay) to it.kg },
        color = MaterialTheme.colorScheme.primary,
    )
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        listOf(weights.first(), weights.last()).forEach {
            val date = LocalDate.ofEpochDay(it.epochDay).format(DAY_FORMAT)
            HintText("$date · ${stringResource(R.string.profile_weight_value, it.kg)}")
        }
    }
}

@Composable
private fun NormCard(norm: Int?, goal: Int, onApply: (Int) -> Unit) {
    ProfileCard {
        Text(stringResource(R.string.profile_norm), style = MaterialTheme.typography.titleMedium)
        if (norm == null) {
            HintText(stringResource(R.string.profile_norm_empty))
            return@ProfileCard
        }
        Text(
            stringResource(R.string.unit_kcal, norm),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        HintText(stringResource(R.string.profile_norm_hint))
        if (norm == goal) {
            Text(stringResource(R.string.profile_norm_applied), style = MaterialTheme.typography.labelLarge)
        } else {
            Button(onClick = { onApply(norm) }) { Text(stringResource(R.string.profile_norm_apply)) }
        }
    }
}

@Composable
private fun GoalsCard(state: ProfileUiState, onChange: (ProfileDialog) -> Unit) {
    ProfileCard {
        Text(stringResource(R.string.profile_goals), style = MaterialTheme.typography.titleMedium)
        GoalRow(
            text = stringResource(R.string.report_kcal_of, state.kcal.value, state.kcal.goal),
            fraction = state.kcal.fraction,
            color = MaterialTheme.colorScheme.primary,
            editText = stringResource(R.string.home_kcal_goal),
            onEdit = { onChange(ProfileDialog.KCAL_GOAL) },
        )
        GoalRow(
            text = stringResource(R.string.water_progress, state.water.value, state.water.goal),
            fraction = state.water.fraction,
            color = AppColors.Water,
            editText = stringResource(R.string.water_goal),
            onEdit = { onChange(ProfileDialog.WATER_GOAL) },
        )
    }
}

@Composable
private fun GoalRow(text: String, fraction: Float, color: Color, editText: String, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            ProgressBar(fraction, color, color.copy(alpha = 0.2f))
        }
        IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, editText) }
    }
}

@Composable
private fun WeightDialog(current: Double?, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var text by remember { mutableStateOf(current?.toString().orEmpty()) }
    val kg = decimalInRange(text, WEIGHT_RANGE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_weight)) },
        text = {
            NumberField(
                value = text,
                onValueChange = { text = it },
                label = stringResource(R.string.profile_weight_input),
                error = if (text.isNotEmpty() && kg == null) stringResource(R.string.profile_weight_error) else null,
                keyboardType = KeyboardType.Decimal,
            )
        },
        confirmButton = {
            TextButton(onClick = { kg?.let(onSave) }, enabled = kg != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun ProfileCard(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
