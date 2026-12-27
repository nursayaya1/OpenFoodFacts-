package kz.sukaloriya.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kz.sukaloriya.R
import kz.sukaloriya.settings.Activity
import kz.sukaloriya.settings.Sex
import kz.sukaloriya.settings.UserProfile
import kz.sukaloriya.ui.NumberField
import kz.sukaloriya.ui.numberInRange

// Миффлин–Сан Жеор формуласы ересектерге арналған.
private val AGE_RANGE = 18..100
private val HEIGHT_RANGE = 120..230
private const val MAX_NAME = 40

/** Жасы мен бойын бос қалдыруға болады, бірақ онда норма есептелмейді. */
@Composable
fun ProfileForm(profile: UserProfile, onCancel: () -> Unit, onSave: (UserProfile) -> Unit) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var sex by rememberSaveable { mutableStateOf(profile.sex) }
    var ageText by rememberSaveable { mutableStateOf(profile.age?.toString().orEmpty()) }
    var heightText by rememberSaveable { mutableStateOf(profile.heightCm?.toString().orEmpty()) }
    var activity by rememberSaveable { mutableStateOf(profile.activity) }

    val age = numberInRange(ageText, AGE_RANGE)
    val height = numberInRange(heightText, HEIGHT_RANGE)
    val ageWrong = ageText.isNotBlank() && age == null
    val heightWrong = heightText.isNotBlank() && height == null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME) },
            label = { Text(stringResource(R.string.profile_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ChipGroup(R.string.profile_sex, Sex.entries, { it.titleRes }, sex) { sex = it }
        NumberField(
            value = ageText,
            onValueChange = { ageText = it },
            label = stringResource(R.string.profile_age),
            error = if (ageWrong) stringResource(R.string.profile_age_error) else null,
        )
        NumberField(
            value = heightText,
            onValueChange = { heightText = it },
            label = stringResource(R.string.profile_height),
            error = if (heightWrong) stringResource(R.string.profile_height_error) else null,
        )
        ChipGroup(R.string.profile_activity, Activity.entries, { it.titleRes }, activity) { activity = it }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_cancel))
            }
            Button(
                onClick = { onSave(UserProfile(name.trim(), sex, age, height, activity)) },
                enabled = !ageWrong && !heightWrong,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.action_save)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroup(titleRes: Int, options: List<T>, label: (T) -> Int, selected: T?, onSelect: (T) -> Unit) {
    Column {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(stringResource(label(option))) },
                )
            }
        }
    }
}
