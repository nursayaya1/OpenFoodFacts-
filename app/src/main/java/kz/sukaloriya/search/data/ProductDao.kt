package kz.sukaloriya.search.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Интернеттен алынған өнімнің телефондағы көшірмесі (кэш). */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val name: String,
    // SQLite кириллицада үлкен-кіші әріпті ажыратпай іздей алмайды, сондықтан бөлек баған.
    val nameLower: String,
    val brand: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
)

/** Қай сұраныс қай өнімді тапқаны. Осы арқылы бұрынғы іздеу интернетсіз қайталанады. */
@Entity(tableName = "search_hits", primaryKeys = ["query", "barcode"])
data class SearchHit(
    val query: String,
    val barcode: String,
    val position: Int,
)

/** Таңдаулы өнім. Бөлек кесте: іздеу products-ты жаңартса да, белгі жоғалмайды. */
@Entity(tableName = "favorites")
data class FavoriteProduct(
    @PrimaryKey val barcode: String,
    val addedAtMillis: Long,
)

@Dao
interface ProductDao {

    @Query(
        """
        SELECT products.* FROM products
        JOIN search_hits ON search_hits.barcode = products.barcode
        WHERE search_hits.query = :query
        ORDER BY search_hits.position
        """,
    )
    suspend fun findByQuery(query: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE instr(nameLower, :text) > 0 ORDER BY name LIMIT 30")
    suspend fun findByName(text: String): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHits(hits: List<SearchHit>)

    @Query("DELETE FROM search_hits WHERE `query` = :query")
    suspend fun deleteHits(query: String)

    @Query(
        """
        SELECT products.* FROM products
        JOIN favorites ON favorites.barcode = products.barcode
        ORDER BY favorites.addedAtMillis DESC
        """,
    )
    fun observeFavorites(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteProduct)

    @Query("DELETE FROM favorites WHERE barcode = :barcode")
    suspend fun deleteFavorite(barcode: String)

    /** Транзакция: бәрі бірге сақталады немесе ештеңе өзгермейді. */
    @Transaction
    suspend fun saveSearch(query: String, products: List<ProductEntity>) {
        insertProducts(products)
        deleteHits(query)
        insertHits(products.mapIndexed { index, product -> SearchHit(query, product.barcode, index) })
    }
}
