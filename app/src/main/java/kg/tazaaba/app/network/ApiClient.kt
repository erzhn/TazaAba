package kg.tazaaba.app.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Единая точка создания сетевых клиентов (object = один экземпляр на всё приложение).
object ApiClient {

    private const val AIR_BASE_URL = "https://air-quality-api.open-meteo.com/"
    private const val GEO_BASE_URL = "https://geocoding-api.open-meteo.com/"

    // OkHttp — HTTP-клиент. Таймауты нужны, чтобы при плохой сети
    // пользователь не ждал бесконечно, а увидел сообщение об ошибке.
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC // в Logcat видно каждый запрос и код ответа
        })
        .build()

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create()) // JSON -> Kotlin-объекты
        .build()

    val airApi: AirQualityApi = retrofit(AIR_BASE_URL).create(AirQualityApi::class.java)
    val geoApi: GeocodingApi = retrofit(GEO_BASE_URL).create(GeocodingApi::class.java)
}
