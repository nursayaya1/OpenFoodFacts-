package kz.sukaloriya.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kz.sukaloriya.R
import kz.sukaloriya.diary.data.DiaryEntry
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.ui.NumberField
import kz.sukaloriya.ui.numberInRange
import java.time.LocalTime

val GRAMS_RANGE = 1..5000

// Таза майдың өзі 100 граммда шамамен 900 ккал, одан көп болмайды.
private val KCAL_RANGE = 0..900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealPicker(selected: Meal, onSelect: (Meal) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Meal.entries.forEach { meal ->
            FilterChip(
                selected = meal == selected,
                onClick = { onSelect(meal) },
                label = { Text(stringResource(meal.titleRes)) },
            )
        }
    }
}

@Composable
fun ManualEntryDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grams: Int, kcalPer100g: Int, meal: Meal) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("100") }
    var kcalText by remember { mutableStateOf("") }
    var meal by remember { mutableStateOf(Meal.forHour(LocalTime.now().hour)) }
    // Қате хабары бірінші рет «Қосу» басылғаннан кейін ғана көрінеді.
    var submitted by remember { mutableStateOf(false) }

    val grams = numberInRange(gramsText, GRAMS_RANGE)
    val kcal = numberInRange(kcalText, KCAL_RANGE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diary_add_manual)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val nameError = submitted && name.isBlank()
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.diary_name)) },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(stringResource(R.string.diary_name_error)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = stringResource(R.string.diary_kcal_100),
                    error = if (submitted && kcal == null) stringResource(R.string.diary_kcal_error) else null,
                )
                NumberField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = stringResource(R.string.add_grams),
                    error = if (submitted && grams == null) stringResource(R.string.add_grams_error) else null,
                )
                MealPicker(meal, onSelect = { meal = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    submitted = true
                    if (name.isNotBlank() && grams != null && kcal != null) onAdd(name, grams, kcal, meal)
                },
            ) { Text(stringResource(R.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Жазбаның граммын немесе тамақ уақытын өзгерту. */
@Composable
fun EditEntryDialog(entry: DiaryEntry, onDismiss: () -> Unit, onSave: (grams: Int, meal: Meal) -> Unit) {
    var gramsText by remember { mutableStateOf(entry.grams.toString()) }
    var meal by remember { mutableStateOf(entry.meal) }
    val grams = numberInRange(gramsText, GRAMS_RANGE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diary_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(entry.name, style = MaterialTheme.typography.titleMedium)
                NumberField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = stringResource(R.string.add_grams),
                    error = if (grams == null) stringResource(R.string.add_grams_error) else null,
                )
                MealPicker(meal, onSelect = { meal = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { grams?.let { onSave(it, meal) } }, enabled = grams != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
