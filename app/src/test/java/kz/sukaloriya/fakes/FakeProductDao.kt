package kz.sukaloriya.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.sukaloriya.search.data.FavoriteProduct
import kz.sukaloriya.search.data.ProductDao
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.search.data.SearchHit

fun product(barcode: String = "1", name: String = "Milk", kcal: Double = 60.0) = ProductEntity(
    barcode = barcode,
    name = name,
    nameLower = name.lowercase(),
    brand = "",
    kcalPer100g = kcal,
    proteinPer100g = 3.0,
    fatPer100g = 3.2,
    carbsPer100g = 4.7,
)

class FakeProductDao : ProductDao {
    private val products = mutableMapOf<String, ProductEntity>()
    private val hits = mutableListOf<SearchHit>()
    private val favorites = MutableStateFlow(emptyList<FavoriteProduct>())

    override suspend fun findByQuery(query: String) =
        hits.filter { it.query == query }.sortedBy { it.position }.map { products.getValue(it.barcode) }

    override suspend fun findByName(text: String) = products.values.filter { text in it.nameLower }

    override suspend fun insertProducts(products: List<ProductEntity>) {
        products.forEach { this.products[it.barcode] = it }
    }

    override suspend fun insertHits(hits: List<SearchHit>) {
        this.hits += hits
    }

    override fun observeFavorites(): Flow<List<ProductEntity>> =
        favorites.map { list -> list.reversed().mapNotNull { products[it.barcode] } }

    override suspend fun insertFavorite(favorite: FavoriteProduct) = favorites.update { it + favorite }

    override suspend fun deleteFavorite(barcode: String) =
        favorites.update { list -> list.filter { it.barcode != barcode } }

    override suspend fun deleteHits(query: String) {
        hits.removeAll { it.query == query }
    }
}
