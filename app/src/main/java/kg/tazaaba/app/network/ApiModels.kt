package kg.tazaaba.app.network

import com.google.gson.annotations.SerializedName

// Классы-модели повторяют структуру JSON, который присылает Open-Meteo.
// Gson по аннотации @SerializedName сопоставляет поле JSON с полем класса.
// Все поля nullable: сервер может не прислать какое-то значение.

// ---------- Air Quality API ----------
// Пример ответа:
// { "current": { "time": "2026-12-11T17:00", "us_aqi": 86, "pm2_5": 4.0, ... },
//   "hourly":  { "time": ["2026-12-11T00:00", ...], "us_aqi": [80, 82, ...], ... } }

data class AirResponse(
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?,
    @SerializedName("timezone") val timezone: String?,
    @SerializedName("current") val current: CurrentAir?,
    @SerializedName("hourly") val hourly: HourlyAir?
)

data class CurrentAir(
    @SerializedName("time") val time: String?,
    @SerializedName("us_aqi") val usAqi: Int?,
    @SerializedName("pm2_5") val pm25: Double?,
    @SerializedName("pm10") val pm10: Double?,
    @SerializedName("nitrogen_dioxide") val no2: Double?,
    @SerializedName("ozone") val ozone: Double?
)

data class HourlyAir(
    @SerializedName("time") val time: List<String>?,
    @SerializedName("us_aqi") val usAqi: List<Int?>?,
    @SerializedName("pm2_5") val pm25: List<Double?>?,
    @SerializedName("pm10") val pm10: List<Double?>?
)

// ---------- Geocoding API ----------
// Пример ответа: { "results": [ { "name": "Бишкек", "latitude": 42.87, "longitude": 74.59,
//                                "country": "Киргизия", "admin1": "Бишкек" } ] }
// Если ничего не найдено, поля "results" в ответе нет вообще.

data class GeoResponse(
    @SerializedName("results") val results: List<GeoPlace>?
)

data class GeoPlace(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?,
    @SerializedName("country") val country: String?,
    @SerializedName("admin1") val region: String?
)
