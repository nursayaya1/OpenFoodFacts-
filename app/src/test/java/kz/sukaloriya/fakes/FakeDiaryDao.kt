package kz.sukaloriya.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.sukaloriya.diary.data.DayNutrition
import kz.sukaloriya.diary.data.DiaryDao
import kz.sukaloriya.diary.data.DiaryEntry

class FakeDiaryDao : DiaryDao {
    val entries = MutableStateFlow(emptyList<DiaryEntry>())

    override suspend fun update(entry: DiaryEntry) =
        entries.update { list -> list.map { if (it.id == entry.id) entry else it } }

    override suspend fun insert(entry: DiaryEntry) =
        entries.update { it + entry.copy(id = it.size + 1L) }

    override suspend fun delete(id: Long) = entries.update { list -> list.filter { it.id != id } }

    override fun observeDay(epochDay: Long): Flow<List<DiaryEntry>> =
        entries.map { list -> list.filter { it.epochDay == epochDay } }

    override fun observeNutrition(from: Long, to: Long): Flow<List<DayNutrition>> = entries.map { list ->
        list.filter { it.epochDay in from..to }
            .groupBy { it.epochDay }
            .map { (day, items) ->
                DayNutrition(
                    epochDay = day,
                    kcal = items.sumOf { it.kcal },
                    protein = items.sumOf { it.protein },
                    fat = items.sumOf { it.fat },
                    carbs = items.sumOf { it.carbs },
                    kcalWithoutMacros = items.filter { it.protein + it.fat + it.carbs == 0.0 }.sumOf { it.kcal },
                )
            }
    }
}
