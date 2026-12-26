package kz.sukaloriya.fakes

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

    override suspend fun findByQuery(query: String) =
        hits.filter { it.query == query }.sortedBy { it.position }.map { products.getValue(it.barcode) }

    override suspend fun findByName(text: String) = products.values.filter { text in it.nameLower }

    override suspend fun insertProducts(products: List<ProductEntity>) {
        products.forEach { this.products[it.barcode] = it }
    }

    override suspend fun insertHits(hits: List<SearchHit>) {
        this.hits += hits
    }

    override suspend fun deleteHits(query: String) {
        hits.removeAll { it.query == query }
    }
}
