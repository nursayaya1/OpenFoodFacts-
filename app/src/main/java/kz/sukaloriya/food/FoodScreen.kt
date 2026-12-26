package kz.sukaloriya.food

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.sukaloriya.R
import kz.sukaloriya.core.AppViewModelFactory
import kz.sukaloriya.diary.DiaryScreen
import kz.sukaloriya.diary.DiaryViewModel
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.search.SearchScreen
import kz.sukaloriya.search.SearchViewModel
import java.time.LocalTime

private enum class Section(@StringRes val titleRes: Int) {
    DIARY(R.string.food_diary),
    SEARCH(R.string.food_search),
}

/**
 * Food бөлімі: күнделік (2-студент) пен өнім іздеуді (1-студент) біріктіреді.
 * Іздеуден табылған өнім күнделікте ашық тұрған күнге қосылады.
 */
@Composable
fun FoodScreen(
    mealToAdd: Meal?,
    onMealOpened: () -> Unit,
    showMessage: (Int) -> Unit,
    diaryViewModel: DiaryViewModel = viewModel(factory = AppViewModelFactory),
    searchViewModel: SearchViewModel = viewModel(factory = AppViewModelFactory),
) {
    var section by rememberSaveable { mutableStateOf(Section.DIARY) }
    var selectedMeal by rememberSaveable { mutableStateOf(Meal.forHour(LocalTime.now().hour)) }
    val diary by diaryViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(mealToAdd) {
        if (mealToAdd != null) {
            diaryViewModel.showToday()
            selectedMeal = mealToAdd
            section = Section.SEARCH
            onMealOpened()
        }
    }

    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        ) {
            Section.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = section == item,
                    onClick = { section = item },
                    shape = SegmentedButtonDefaults.itemShape(index, Section.entries.size),
                ) { Text(stringResource(item.titleRes)) }
            }
        }
        when (section) {
            Section.DIARY -> DiaryScreen(
                viewModel = diaryViewModel,
                onAddClick = { meal ->
                    selectedMeal = meal
                    section = Section.SEARCH
                },
            )
            Section.SEARCH -> SearchScreen(
                viewModel = searchViewModel,
                date = diary.date,
                meal = selectedMeal,
                onAdded = {
                    section = Section.DIARY
                    showMessage(R.string.add_done)
                },
            )
        }
    }
}
