package kz.sukaloriya.diary.data

import androidx.annotation.StringRes
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kz.sukaloriya.R

enum class Meal(@StringRes val titleRes: Int, val emoji: String) {
    BREAKFAST(R.string.meal_breakfast, "🍳"),
    LUNCH(R.string.meal_lunch, "🍲"),
    DINNER(R.string.meal_dinner, "🥗"),
    SNACK(R.string.meal_snack, "🍎");

    companion object {
        /** Қазіргі сағатқа қарай тамақ уақытын ұсынады. */
        fun forHour(hour: Int): Meal = when (hour) {
            in 5..10 -> BREAKFAST
            in 11..15 -> LUNCH
            in 18..22 -> DINNER
            else -> SNACK
        }
    }
}

/**
 * Күнделік жазбасы. Калория дайын күйінде сақталады:
 * кэштегі өнім кейін өзгерсе де, ескі күндер өзгермейді.
 */
@Entity(tableName = "diary", indices = [Index("epochDay")])
data class DiaryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val meal: Meal,
    val name: String,
    val grams: Int,
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
)

data class DayCalories(val epochDay: Long, val kcal: Double)

@Dao
interface DiaryDao {

    @Insert
    suspend fun insert(entry: DiaryEntry)

    @Update
    suspend fun update(entry: DiaryEntry)

    @Query("DELETE FROM diary WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM diary WHERE epochDay = :epochDay ORDER BY id")
    fun observeDay(epochDay: Long): Flow<List<DiaryEntry>>

    @Query(
        """
        SELECT epochDay, SUM(kcal) AS kcal FROM diary
        WHERE epochDay BETWEEN :from AND :to
        GROUP BY epochDay
        """,
    )
    fun observeCalories(from: Long, to: Long): Flow<List<DayCalories>>
}
