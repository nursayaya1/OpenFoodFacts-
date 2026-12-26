package kz.sukaloriya.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.diary.data.DiaryEntry
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.ui.LoadingView
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Composable
fun DiaryScreen(viewModel: DiaryViewModel, onAddClick: (Meal) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showManualDialog by remember { mutableStateOf(false) }
    var editedEntry by remember { mutableStateOf<DiaryEntry?>(null) }

    Column(Modifier.fillMaxSize()) {
        DateRow(state.date, viewModel::previousDay, viewModel::nextDay)
        if (state.isLoading) {
            LoadingView()
        } else {
            DiaryList(
                state = state,
                onAddClick = onAddClick,
                onManualClick = { showManualDialog = true },
                onEntryClick = { editedEntry = it },
                onDelete = viewModel::delete,
            )
        }
    }

    if (showManualDialog) {
        ManualEntryDialog(
            onDismiss = { showManualDialog = false },
            onAdd = { name, grams, kcal, meal ->
                viewModel.addManual(name, grams, kcal, meal)
                showManualDialog = false
            },
        )
    }
    editedEntry?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editedEntry = null },
            onSave = { grams, meal ->
                viewModel.update(entry, grams, meal)
                editedEntry = null
            },
        )
    }
}

@Composable
private fun DateRow(date: LocalDate, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.diary_prev_day))
        }
        Text(
            date.format(DATE_FORMAT),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.diary_next_day))
        }
    }
}

@Composable
private fun DiaryList(
    state: DiaryUiState,
    onAddClick: (Meal) -> Unit,
    onManualClick: () -> Unit,
    onEntryClick: (DiaryEntry) -> Unit,
    onDelete: (DiaryEntry) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.diary_total), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.unit_kcal, state.totalKcal.roundToInt()),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedButton(onClick = onManualClick) { Text(stringResource(R.string.diary_add_manual)) }
            }
        }
        items(Meal.entries) { meal ->
            MealCard(meal, state.entriesOf(meal), { onAddClick(meal) }, onEntryClick, onDelete)
        }
    }
}

@Composable
private fun MealCard(
    meal: Meal,
    entries: List<DiaryEntry>,
    onAddClick: () -> Unit,
    onEntryClick: (DiaryEntry) -> Unit,
    onDelete: (DiaryEntry) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(meal.emoji, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f)) {
                Text(stringResource(meal.titleRes), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (entries.isEmpty()) {
                        stringResource(R.string.diary_meal_empty)
                    } else {
                        stringResource(R.string.unit_kcal, entries.sumOf { it.kcal }.roundToInt())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalIconButton(onClick = onAddClick) {
                Icon(
                    Icons.Default.Add,
                    stringResource(R.string.meal_add, stringResource(meal.titleRes)),
                )
            }
        }
        entries.forEach { entry -> EntryRow(entry, onEntryClick, onDelete) }
    }
}

/** Жазбаны басса, өзгерту терезесі ашылады. */
@Composable
private fun EntryRow(entry: DiaryEntry, onClick: (DiaryEntry) -> Unit, onDelete: (DiaryEntry) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.diary_edit)) { onClick(entry) }
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.diary_entry, entry.grams, entry.kcal.roundToInt()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { onDelete(entry) }) {
            Icon(
                Icons.Default.Delete,
                stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
