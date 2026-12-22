package kg.tazaaba.app.data

import android.content.Context
import com.google.gson.Gson
import kg.tazaaba.app.network.AirResponse

// Кэш последних полученных данных. Если интернета нет,
// приложение показывает последние сохранённые данные с пометкой времени.
object CacheStorage {

    private const val PREFS = "air_cache"
    private val gson = Gson()

    fun save(context: Context, place: Place, response: AirResponse) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("data_${place.key}", gson.toJson(response))
            .putLong("time_${place.key}", System.currentTimeMillis())
            .apply()
    }

    // Возвращает пару (данные, время сохранения) или null, если кэша нет
    fun load(context: Context, place: Place): Pair<AirResponse, Long>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString("data_${place.key}", null) ?: return null
        val time = prefs.getLong("time_${place.key}", 0L)
        return try {
            Pair(gson.fromJson(json, AirResponse::class.java), time)
        } catch (e: Exception) {
            null // повреждённый кэш просто игнорируем
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
