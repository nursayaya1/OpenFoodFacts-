package kz.sukaloriya.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.sukaloriya.R
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.search.data.SearchResult
import kz.sukaloriya.ui.EmptyView
import kz.sukaloriya.ui.ErrorBanner
import kz.sukaloriya.ui.ErrorView
import kz.sukaloriya.ui.LoadingView
import java.time.LocalDate
import kotlin.math.roundToInt

/** Таңдалған өнім [date] күніне қосылады, [meal]: терезеде алдын ала таңдалатын тамақ уақыты. */
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    date: LocalDate,
    meal: Meal,
    onAdded: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<ProductEntity?>(null) }

    SearchContent(
        state = state,
        favorites = favorites,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onProductClick = { selected = it },
        onFavoriteClick = viewModel::toggleFavorite,
    )

    selected?.let { product ->
        AddProductDialog(
            product = product,
            initialMeal = meal,
            onDismiss = { selected = null },
            onAdd = { grams, chosenMeal ->
                viewModel.addToDiary(date, product, grams, chosenMeal)
                selected = null
                onAdded()
            },
        )
    }
}

@Composable
private fun SearchContent(
    state: SearchUiState,
    favorites: List<ProductEntity>,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onProductClick: (ProductEntity) -> Unit,
    onFavoriteClick: (ProductEntity) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onSearch()
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, stringResource(R.string.search_clear))
                    }
                }
            },
            isError = state.queryTooShort,
            supportingText = if (state.queryTooShort) {
                { Text(stringResource(R.string.search_short_query)) }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Button(
            onClick = submit,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Text(stringResource(R.string.food_search))
        }

        val result = state.result
        when {
            // Іздеу өрісі бос болса, таңдаулы өнімдер көрінеді.
            result != null && state.query.isNotBlank() ->
                SearchResults(state.searchedQuery, result, favorites, submit, onProductClick, onFavoriteClick)
            favorites.isNotEmpty() -> Favorites(favorites, onProductClick, onFavoriteClick)
            else -> EmptyView(stringResource(R.string.search_start))
        }
    }
}

@Composable
private fun Favorites(
    favorites: List<ProductEntity>,
    onProductClick: (ProductEntity) -> Unit,
    onFavoriteClick: (ProductEntity) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text(stringResource(R.string.favorites_title), style = MaterialTheme.typography.titleMedium) }
        items(favorites, key = { it.barcode }) { product ->
            ProductCard(
                product = product,
                isFavorite = true,
                onClick = { onProductClick(product) },
                onFavoriteClick = { onFavoriteClick(product) },
            )
        }
    }
}

@Composable
private fun SearchResults(
    query: String,
    result: SearchResult,
    favorites: List<ProductEntity>,
    onRetry: () -> Unit,
    onProductClick: (ProductEntity) -> Unit,
    onFavoriteClick: (ProductEntity) -> Unit,
) {
    val error = result.error?.let { stringResource(it.messageRes) }
    if (result.products.isEmpty()) {
        when {
            result.isLoading -> LoadingView()
            error != null -> ErrorView(error, onRetry)
            else -> EmptyView(stringResource(R.string.search_empty, query))
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            when {
                result.isLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                error != null -> ErrorBanner(error, onRetry)
            }
        }
        if (result.fromCache) {
            item {
                Text(
                    stringResource(R.string.search_from_cache),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(result.products, key = { it.barcode }) { product ->
            ProductCard(
                product = product,
                isFavorite = favorites.any { it.barcode == product.barcode },
                onClick = { onProductClick(product) },
                onFavoriteClick = { onFavoriteClick(product) },
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: ProductEntity,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (product.brand.isNotEmpty()) {
                    Text(
                        product.brand,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    stringResource(R.string.product_per_100, product.kcalPer100g.roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(
                        R.string.product_macros,
                        product.proteinPer100g,
                        product.fatPer100g,
                        product.carbsPer100g,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
