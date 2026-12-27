package kz.sukaloriya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import kz.sukaloriya.R
import kotlin.math.roundToInt

/** Мәтінді санға айналдырады. Сан болмаса немесе шектен шықса, null. */
fun numberInRange(text: String, range: IntRange): Int? =
    text.trim().toIntOrNull()?.takeIf { it in range }

/** Бөлшек сан: «62,5» те, «62.5» те жарайды. Ондық үлесіне дейін дөңгелектейді. */
fun decimalInRange(text: String, range: IntRange): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it >= range.first && it <= range.last }
        ?.let { (it * 10).roundToInt() / 10.0 }

@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    keyboardType: KeyboardType = KeyboardType.Number,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun GoalDialog(
    title: String,
    current: Int,
    range: IntRange,
    errorText: String,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(current.toString()) }
    val value = numberInRange(text, range)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            NumberField(
                value = text,
                onValueChange = { text = it },
                label = title,
                error = if (value == null) errorText else null,
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onSave) }, enabled = value != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Адамның белгішесі: аты бар болса бірінші әрпі, жоқ болса адам суреті. */
@Composable
fun Avatar(name: String, size: Dp) {
    val initial = name.trim().take(1).uppercase()
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (initial.isEmpty()) {
            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        } else {
            Text(
                initial,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
