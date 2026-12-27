package kz.sukaloriya.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.search.data.ProductRepository
import kz.sukaloriya.search.data.SearchResult
import kz.sukaloriya.search.data.normalizeQuery
import java.time.LocalDate

data class SearchUiState(
    val query: String = "",
    val queryTooShort: Boolean = false,
    /** Нәтижесі экранда тұрған сұраныс. */
    val searchedQuery: String = "",
    /** null: әлі іздеу болмаған. */
    val result: SearchResult? = null,
)

class SearchViewModel(
    private val products: ProductRepository,
    private val diary: DiaryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    val favorites: StateFlow<List<ProductEntity>> = products.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query, queryTooShort = false) }
    }

    fun search() {
        val query = _state.value.query.trim()
        if (normalizeQuery(query).length < MIN_QUERY) {
            _state.update { it.copy(queryTooShort = true) }
            return
        }
        // Ескі іздеу жаңа нәтиженің үстінен жазбауы үшін тоқтатылады.
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            products.search(query).collect { result ->
                _state.update { it.copy(searchedQuery = query, result = result) }
            }
        }
    }

    /** Таңдаулыда болса алып тастайды, болмаса қосады. */
    fun toggleFavorite(product: ProductEntity) {
        val isFavorite = favorites.value.any { it.barcode == product.barcode }
        viewModelScope.launch { products.setFavorite(product.barcode, !isFavorite) }
    }

    fun addToDiary(date: LocalDate, product: ProductEntity, grams: Int, meal: Meal) {
        viewModelScope.launch {
            diary.addProduct(date, meal, product, grams)
        }
    }

    private companion object {
        const val MIN_QUERY = 2
    }
}
