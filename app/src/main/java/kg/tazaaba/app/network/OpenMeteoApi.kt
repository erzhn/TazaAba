package kg.tazaaba.app.network

import retrofit2.http.GET
import retrofit2.http.Query

// Retrofit-интерфейсы: описываем запрос, а код запроса Retrofit генерирует сам.
// suspend — функция вызывается из корутины и не блокирует главный поток.

// GET https://air-quality-api.open-meteo.com/v1/air-quality?latitude=42.87&longitude=74.59&current=...
interface AirQualityApi {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "us_aqi,pm2_5,pm10,nitrogen_dioxide,ozone",
        @Query("hourly") hourly: String = "us_aqi,pm2_5,pm10",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 2
    ): AirResponse
}

// GET https://geocoding-api.open-meteo.com/v1/search?name=Каракол&count=10&language=ru
interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "ru",
        @Query("format") format: String = "json"
    ): GeoResponse
}
