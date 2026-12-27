package kz.sukaloriya.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.sukaloriya.weight.WeightDao
import kz.sukaloriya.weight.WeightEntry

class FakeWeightDao : WeightDao {
    private val entries = MutableStateFlow(emptyMap<Long, WeightEntry>())

    override suspend fun save(entry: WeightEntry) = entries.update { it + (entry.epochDay to entry) }

    override fun observeLast(limit: Int): Flow<List<WeightEntry>> =
        entries.map { map -> map.values.sortedBy { it.epochDay }.takeLast(limit) }
}
