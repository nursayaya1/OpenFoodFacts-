package kz.sukaloriya.water

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.settings.Settings
import kz.sukaloriya.ui.GoalDialog
import kz.sukaloriya.ui.WaterGlass
import kz.sukaloriya.water.reminder.WaterNotifier
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val PORTIONS_ML = listOf(200, 250, 500)
private val INTERVALS_HOURS = listOf(1, 2, 3)
private val WATER_GOAL_RANGE = 500..6000
private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun WaterScreen(viewModel: WaterViewModel, showMessage: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showGoalDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    // Рұқсат сұралып жатқанда орындалуы керек әрекет.
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) pendingAction?.invoke() else showMessage(R.string.reminder_no_permission)
        pendingAction = null
    }
    val withPermission: (() -> Unit) -> Unit = { action ->
        if (WaterNotifier.hasPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    WaterContent(
        state = state,
        onAdd = viewModel::add,
        onReduce = viewModel::reduce,
        onGoalClick = { showGoalDialog = true },
        onReminderChange = { enabled, hours ->
            if (enabled) {
                withPermission { viewModel.setReminder(true, hours) }
            } else {
                viewModel.setReminder(false, hours)
            }
        },
        onTestReminder = { withPermission(viewModel::testReminder) },
    )

    if (showGoalDialog) {
        GoalDialog(
            title = stringResource(R.string.water_goal),
            current = state.settings.waterGoalMl,
            range = WATER_GOAL_RANGE,
            errorText = stringResource(R.string.water_goal_error),
            onDismiss = { showGoalDialog = false },
            onSave = {
                viewModel.setGoal(it)
                showGoalDialog = false
            },
        )
    }
}

@Composable
private fun WaterContent(
    state: WaterUiState,
    onAdd: (Int) -> Unit,
    onReduce: (Int) -> Unit,
    onGoalClick: () -> Unit,
    onReminderChange: (enabled: Boolean, intervalHours: Int) -> Unit,
    onTestReminder: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.water_percent, state.percent),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            stringResource(R.string.water_progress, state.totalMl, state.settings.waterGoalMl),
            style = MaterialTheme.typography.titleMedium,
        )
        WaterGlass(
            progress = state.progress,
            glassColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.width(170.dp),
        )
        PortionControls(hasWater = state.totalMl > 0, onAdd = onAdd, onReduce = onReduce)
        TextButton(onClick = onGoalClick) { Text(stringResource(R.string.action_change_goal)) }

        ReminderCard(state.settings, onReminderChange, onTestReminder)
        TodayEntries(state.entries)
    }
}

/** Алдымен мөлшер таңдалады, содан кейін «−» немесе «+» басылады. */
@Composable
private fun PortionControls(hasWater: Boolean, onAdd: (Int) -> Unit, onReduce: (Int) -> Unit) {
    var portion by rememberSaveable { mutableIntStateOf(PORTIONS_ML[1]) }

    Text(stringResource(R.string.water_portion), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PORTIONS_ML.forEach { ml ->
            FilterChip(
                selected = ml == portion,
                onClick = { portion = ml },
                label = { Text(stringResource(R.string.unit_ml, ml)) },
            )
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = { onReduce(portion) }, enabled = hasWater, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.water_reduce, portion))
        }
        Button(onClick = { onAdd(portion) }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.water_add, portion))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(
    settings: Settings,
    onChange: (enabled: Boolean, intervalHours: Int) -> Unit,
    onTest: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.reminder_hint), style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = settings.reminderEnabled,
                    onCheckedChange = { onChange(it, settings.reminderIntervalHours) },
                )
            }
            if (settings.reminderEnabled) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    INTERVALS_HOURS.forEach { hours ->
                        FilterChip(
                            selected = hours == settings.reminderIntervalHours,
                            onClick = { onChange(true, hours) },
                            label = { Text(stringResource(R.string.reminder_interval, hours)) },
                        )
                    }
                }
            }
            TextButton(onClick = onTest) { Text(stringResource(R.string.reminder_test)) }
        }
    }
}

@Composable
private fun TodayEntries(entries: List<WaterEntry>) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.water_today), style = MaterialTheme.typography.titleMedium)
        if (entries.isEmpty()) {
            Text(stringResource(R.string.water_empty), style = MaterialTheme.typography.bodyMedium)
        }
        entries.forEach { entry ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val time = Instant.ofEpochMilli(entry.createdAtMillis).atZone(ZoneId.systemDefault())
                Text(time.format(TIME_FORMAT))
                Text(stringResource(R.string.unit_ml, entry.amountMl))
            }
        }
    }
}
