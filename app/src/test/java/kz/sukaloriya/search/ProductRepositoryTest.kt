package kz.sukaloriya.search

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kz.sukaloriya.core.AppError
import kz.sukaloriya.fakes.FakeProductDao
import kz.sukaloriya.search.data.OpenFoodFactsApi
import kz.sukaloriya.search.data.ProductRepository
import kz.sukaloriya.search.data.normalizeQuery
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Нағыз Retrofit жалған серверге қосылады, сондықтан JSON оқу мен қателер шынайы тексеріледі. */
class ProductRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server.start()
        val api = OpenFoodFactsApi.create(server.url("/").toString(), timeoutSeconds = 1)
        repository = ProductRepository(api, FakeProductDao())
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `products are read from json and unusable ones are skipped`() = runBlocking {
        server.enqueue(MockResponse().setBody(MILK_JSON))

        val result = repository.search(" Milk ").last()

        assertEquals(listOf("Milk 2.5%", "Kefir"), result.products.map { it.name })
        assertEquals(52.0, result.products[0].kcalPer100g, 0.01)
        // Kefir-де тек кДж бар: 209.2 / 4.184 = 50 ккал
        assertEquals(50.0, result.products[1].kcalPer100g, 0.01)
        assertEquals("Farm", result.products[0].brand)
        assertFalse(result.fromCache)
        assertEquals("milk", server.takeRequest().requestUrl?.queryParameter("q"))
    }

    @Test
    fun `cached products are shown when internet is lost`() = runBlocking {
        server.enqueue(MockResponse().setBody(MILK_JSON))
        repository.search("milk").last()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val results = repository.search("milk").toList()

        assertTrue(results.first().isLoading)
        assertEquals(2, results.first().products.size)
        assertEquals(AppError.NO_INTERNET, results.last().error)
        assertEquals(2, results.last().products.size)
        assertTrue(results.last().fromCache)
    }

    @Test
    fun `favorite survives a new search and can be removed`() = runBlocking {
        server.enqueue(MockResponse().setBody(MILK_JSON))
        server.enqueue(MockResponse().setBody(MILK_JSON))
        val kefir = repository.search("milk").last().products[1]

        repository.setFavorite(kefir.barcode, favorite = true)
        repository.search("milk").last()
        assertEquals(listOf("Kefir"), repository.favorites.first().map { it.name })

        repository.setFavorite(kefir.barcode, favorite = false)
        assertTrue(repository.favorites.first().isEmpty())
    }

    @Test
    fun `slow server gives timeout error`() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertEquals(AppError.TIMEOUT, repository.search("milk").last().error)
    }

    @Test
    fun `http errors are mapped`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429))
        assertEquals(AppError.TOO_MANY_REQUESTS, repository.search("milk").last().error)
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AppError.SERVER, repository.search("milk").last().error)
    }

    @Test
    fun `html instead of json gives bad response error`() = runBlocking {
        server.enqueue(MockResponse().setBody("<html>Sorry</html>"))
        assertEquals(AppError.BAD_RESPONSE, repository.search("milk").last().error)
    }

    @Test
    fun `empty answer is not an error`() = runBlocking {
        server.enqueue(MockResponse().setBody("{}"))
        val result = repository.search("qwerty").last()
        assertTrue(result.products.isEmpty())
        assertNull(result.error)
    }

    @Test
    fun `special symbols are removed from query`() {
        assertEquals("milk 2.5", normalizeQuery("  Milk: (2.5%) "))
        assertEquals("", normalizeQuery("?!"))
    }

    private companion object {
        val MILK_JSON = """
            {"count": 4, "hits": [
              {"code": "1", "product_name": "Milk 2.5%", "brands": ["xx:Farm"],
               "nutriments": {"energy-kcal_100g": 52, "proteins_100g": 2.9, "fat_100g": 2.5}},
              {"code": "2", "product_name": "Kefir", "nutriments": {"energy-kj_100g": 209.2}},
              {"code": "3", "product_name": "", "nutriments": {"energy-kcal_100g": 10}},
              {"code": "4", "product_name": "No calories", "nutriments": {}}
            ]}
        """.trimIndent()
    }
}
