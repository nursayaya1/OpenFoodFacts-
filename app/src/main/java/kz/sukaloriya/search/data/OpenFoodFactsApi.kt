package kz.sukaloriya.search.data

import com.google.gson.annotations.SerializedName
import kz.sukaloriya.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * OpenFoodFacts-тың мәтінмен іздеуге арналған сервері (Search-a-licious).
 * Ескі /cgi/search.pl тіркелмеген сұранысқа 503 қайтарады, сондықтан қолданылмайды.
 * Серверге артық жүк түспеуі үшін іздеу әр әріп сайын емес, батырма басылғанда ғана шақырылады.
 */
interface OpenFoodFactsApi {

    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("langs") languages: String = "kk,ru,en",
        @Query("page_size") pageSize: Int = 30,
        @Query("fields") fields: String = "code,product_name,product_name_kk,product_name_ru,brands,nutriments",
    ): SearchResponse

    companion object {
        private const val BASE_URL = "https://search.openfoodfacts.org/"

        // OpenFoodFacts қолданба атын сұрайды: AppName/Version (байланыс).
        private const val USER_AGENT = "SuKaloriya/${BuildConfig.VERSION_NAME} (student project)"

        fun create(baseUrl: String = BASE_URL, timeoutSeconds: Long = 20): OpenFoodFactsApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    chain.proceed(
                        chain.request().newBuilder().header("User-Agent", USER_AGENT).build(),
                    )
                }
                .build()
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenFoodFactsApi::class.java)
        }
    }
}

// API кез келген өрісті бос қайтара алады, сондықтан бәрі nullable.
data class SearchResponse(@SerializedName("hits") val products: List<ProductDto>?)

data class ProductDto(
    val code: String?,
    @SerializedName("product_name") val name: String?,
    @SerializedName("product_name_kk") val nameKk: String?,
    @SerializedName("product_name_ru") val nameRu: String?,
    val brands: List<String>?,
    val nutriments: NutrimentsDto?,
)

data class NutrimentsDto(
    @SerializedName("energy-kcal_100g") val kcal: Double?,
    @SerializedName("energy-kj_100g") val kilojoules: Double?,
    @SerializedName("proteins_100g") val protein: Double?,
    @SerializedName("fat_100g") val fat: Double?,
    @SerializedName("carbohydrates_100g") val carbs: Double?,
)

private const val KJ_IN_KCAL = 4.184

/** Атауы, коды немесе калориясы жоқ өнім пайдасыз, ол үшін null қайтарылады. */
fun ProductDto.toEntity(): ProductEntity? {
    val barcode = code?.takeIf { it.isNotBlank() } ?: return null
    // Кейбір өнімнің атауы тек бір тілде толтырылған.
    val title = listOf(name, nameKk, nameRu).firstOrNull { !it.isNullOrBlank() }?.trim() ?: return null
    val nutrition = nutriments ?: return null
    val energy = nutrition.kcal ?: nutrition.kilojoules?.div(KJ_IN_KCAL) ?: return null
    return ProductEntity(
        barcode = barcode,
        name = title,
        nameLower = title.lowercase(),
        // Бренд "xx:Adal" түрінде келеді: алдындағы тіл коды алынады.
        brand = brands.orEmpty().joinToString { it.substringAfter(':') },
        kcalPer100g = energy,
        proteinPer100g = nutrition.protein ?: 0.0,
        fatPer100g = nutrition.fat ?: 0.0,
        carbsPer100g = nutrition.carbs ?: 0.0,
    )
}

/** Сервер Lucene синтаксисін қолданады, сондықтан ":" немесе "(" сияқты таңбалар қате бермеуі керек. */
fun normalizeQuery(raw: String): String =
    raw.lowercase()
        .map { if (it.isLetterOrDigit() || it == '.') it else ' ' }
        .joinToString("")
        .trim()
        .replace(Regex("\\s+"), " ")
