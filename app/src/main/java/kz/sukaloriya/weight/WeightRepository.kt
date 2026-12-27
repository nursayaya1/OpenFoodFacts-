package kz.sukaloriya.weight

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Күніне бір ғана жазба: сол күні қайта өлшенсе, мәні жаңарады. */
@Entity(tableName = "weight")
data class WeightEntry(
    @PrimaryKey val epochDay: Long,
    val kg: Double,
)

@Dao
interface WeightDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entry: WeightEntry)

    /** Соңғы [limit] жазба, ескісінен жаңасына қарай. */
    @Query("SELECT * FROM (SELECT * FROM weight ORDER BY epochDay DESC LIMIT :limit) ORDER BY epochDay")
    fun observeLast(limit: Int): Flow<List<WeightEntry>>
}

class WeightRepository(private val dao: WeightDao) {

    val history: Flow<List<WeightEntry>> = dao.observeLast(HISTORY_SIZE)

    suspend fun save(date: LocalDate, kg: Double) = dao.save(WeightEntry(date.toEpochDay(), kg))

    private companion object {
        const val HISTORY_SIZE = 30
    }
}
