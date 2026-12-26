package kz.sukaloriya.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.sukaloriya.diary.data.DayCalories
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

    override fun observeCalories(from: Long, to: Long): Flow<List<DayCalories>> = entries.map { list ->
        list.filter { it.epochDay in from..to }
            .groupBy { it.epochDay }
            .map { (day, items) -> DayCalories(day, items.sumOf { it.kcal }) }
    }
}
