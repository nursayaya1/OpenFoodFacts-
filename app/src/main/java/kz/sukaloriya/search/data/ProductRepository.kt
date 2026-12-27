package kz.sukaloriya.search.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kz.sukaloriya.core.AppError
import kz.sukaloriya.core.toAppError

data class SearchResult(
    val products: List<ProductEntity>,
    val fromCache: Boolean,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

/** Offline-first: алдымен Room-дағы кэш, содан кейін интернеттегі жаңа дерек. */
class ProductRepository(
    private val api: OpenFoodFactsApi,
    private val dao: ProductDao,
) {
    val favorites: Flow<List<ProductEntity>> = dao.observeFavorites()

    suspend fun setFavorite(barcode: String, favorite: Boolean) {
        if (favorite) {
            dao.insertFavorite(FavoriteProduct(barcode, System.currentTimeMillis()))
        } else {
            dao.deleteFavorite(barcode)
        }
    }

    fun search(rawQuery: String): Flow<SearchResult> = flow {
        val query = normalizeQuery(rawQuery)

        val cached = dao.findByQuery(query).ifEmpty { dao.findByName(query) }
        emit(SearchResult(cached, fromCache = true, isLoading = true))

        val result = try {
            val fresh = api.search(query).products.orEmpty()
                .mapNotNull { it.toEntity() }
                .distinctBy { it.barcode }
            dao.saveSearch(query, fresh)
            SearchResult(fresh, fromCache = false)
        } catch (e: Exception) {
            // Желі қатесі болмаса (мысалы, CancellationException), әрі қарай лақтырамыз.
            val error = e.toAppError() ?: throw e
            SearchResult(cached, fromCache = true, error = error)
        }
        emit(result)
    }
}
