package kz.sukaloriya.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import kz.sukaloriya.diary.GRAMS_RANGE
import kz.sukaloriya.diary.MealPicker
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.diary.data.forGrams
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.ui.NumberField
import kz.sukaloriya.ui.numberInRange
import kotlin.math.roundToInt

@Composable
fun AddProductDialog(
    product: ProductEntity,
    initialMeal: Meal,
    onDismiss: () -> Unit,
    onAdd: (grams: Int, meal: Meal) -> Unit,
) {
    var gramsText by remember { mutableStateOf("100") }
    var meal by remember { mutableStateOf(initialMeal) }
    val grams = numberInRange(gramsText, GRAMS_RANGE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(product.name, style = MaterialTheme.typography.titleMedium)
                NumberField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = stringResource(R.string.add_grams),
                    error = if (grams == null) stringResource(R.string.add_grams_error) else null,
                )
                MealPicker(meal, onSelect = { meal = it })
                if (grams != null) {
                    Text(
                        stringResource(R.string.unit_kcal, product.kcalPer100g.forGrams(grams).roundToInt()),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(
                            R.string.product_macros,
                            product.proteinPer100g.forGrams(grams),
                            product.fatPer100g.forGrams(grams),
                            product.carbsPer100g.forGrams(grams),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { grams?.let { onAdd(it, meal) } }, enabled = grams != null) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
