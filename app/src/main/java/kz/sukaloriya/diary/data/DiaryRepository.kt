package kz.sukaloriya.diary.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kz.sukaloriya.search.data.ProductEntity
import java.time.LocalDate

/** 100 граммдағы мәнді берілген граммға есептейді. */
fun Double.forGrams(grams: Int): Double = this * grams / 100

class DiaryRepository(private val dao: DiaryDao) {

    fun observeDay(date: LocalDate): Flow<List<DiaryEntry>> = dao.observeDay(date.toEpochDay())

    /** [lastDay]-мен аяқталатын 7 күн. Жазбасы жоқ күн 0 болып қайтады. */
    fun observeWeek(lastDay: LocalDate): Flow<List<Pair<LocalDate, Double>>> {
        val days = (6L downTo 0L).map { lastDay.minusDays(it) }
        return dao.observeCalories(days.first().toEpochDay(), days.last().toEpochDay()).map { totals ->
            val byDay = totals.associate { it.epochDay to it.kcal }
            days.map { it to (byDay[it.toEpochDay()] ?: 0.0) }
        }
    }

    suspend fun addProduct(date: LocalDate, meal: Meal, product: ProductEntity, grams: Int) {
        dao.insert(
            DiaryEntry(
                epochDay = date.toEpochDay(),
                meal = meal,
                name = product.name,
                grams = grams,
                kcal = product.kcalPer100g.forGrams(grams),
                protein = product.proteinPer100g.forGrams(grams),
                fat = product.fatPer100g.forGrams(grams),
                carbs = product.carbsPer100g.forGrams(grams),
            ),
        )
    }

    /** API-де жоқ тамақ (мысалы, үй тағамы): тек калориясы белгілі. */
    suspend fun addManual(date: LocalDate, meal: Meal, name: String, grams: Int, kcalPer100g: Int) {
        dao.insert(
            DiaryEntry(
                epochDay = date.toEpochDay(),
                meal = meal,
                name = name.trim(),
                grams = grams,
                kcal = kcalPer100g.toDouble().forGrams(grams),
                protein = 0.0,
                fat = 0.0,
                carbs = 0.0,
            ),
        )
    }

    /** Грамм өзгерсе, калория мен БЖУ да сол қатынаста өзгереді. */
    suspend fun update(entry: DiaryEntry, grams: Int, meal: Meal) {
        val ratio = grams.toDouble() / entry.grams
        dao.update(
            entry.copy(
                meal = meal,
                grams = grams,
                kcal = entry.kcal * ratio,
                protein = entry.protein * ratio,
                fat = entry.fat * ratio,
                carbs = entry.carbs * ratio,
            ),
        )
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
