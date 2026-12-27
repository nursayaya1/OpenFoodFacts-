package kz.sukaloriya.water

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "water", indices = [Index("epochDay")])
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val amountMl: Int,
    val createdAtMillis: Long,
)

data class DayWater(val epochDay: Long, val amountMl: Int)

@Dao
interface WaterDao {
    @Insert
    suspend fun insert(entry: WaterEntry)

    @Update
    suspend fun update(entry: WaterEntry)

    @Query("DELETE FROM water WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM water WHERE epochDay = :epochDay ORDER BY id DESC")
    fun observeDay(epochDay: Long): Flow<List<WaterEntry>>

    @Query("SELECT * FROM water WHERE epochDay = :epochDay ORDER BY id DESC")
    suspend fun getDay(epochDay: Long): List<WaterEntry>

    /** Соңғы жазбалардан бастап [amountMl] алып тастайды. Нәтиже нөлден төмен түспейді. */
    @Transaction
    suspend fun reduce(epochDay: Long, amountMl: Int) {
        var left = amountMl
        for (entry in getDay(epochDay)) {
            if (left <= 0) break
            if (entry.amountMl <= left) {
                delete(entry.id)
            } else {
                update(entry.copy(amountMl = entry.amountMl - left))
            }
            left -= entry.amountMl
        }
    }

    @Query(
        """
        SELECT epochDay, SUM(amountMl) AS amountMl FROM water
        WHERE epochDay BETWEEN :from AND :to
        GROUP BY epochDay
        """,
    )
    fun observeTotals(from: Long, to: Long): Flow<List<DayWater>>

    /** Жазба болмаса, SUM null қайтарады, COALESCE оны 0 етеді. */
    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water WHERE epochDay = :epochDay")
    suspend fun totalForDay(epochDay: Long): Int
}

class WaterRepository(private val dao: WaterDao) {

    fun observeDay(date: LocalDate): Flow<List<WaterEntry>> = dao.observeDay(date.toEpochDay())

    /** [lastDay]-мен аяқталатын 7 күннің суы. Жазбасы жоқ күн 0 болып қайтады. */
    fun observeWeek(lastDay: LocalDate): Flow<Map<LocalDate, Int>> {
        val days = (6L downTo 0L).map { lastDay.minusDays(it) }
        return dao.observeTotals(days.first().toEpochDay(), days.last().toEpochDay()).map { totals ->
            val byDay = totals.associate { it.epochDay to it.amountMl }
            days.associateWith { byDay[it.toEpochDay()] ?: 0 }
        }
    }

    suspend fun totalForDay(date: LocalDate): Int = dao.totalForDay(date.toEpochDay())

    suspend fun add(date: LocalDate, amountMl: Int) {
        dao.insert(
            WaterEntry(
                epochDay = date.toEpochDay(),
                amountMl = amountMl,
                createdAtMillis = Instant.now().toEpochMilli(),
            ),
        )
    }

    suspend fun reduce(date: LocalDate, amountMl: Int) = dao.reduce(date.toEpochDay(), amountMl)
}
