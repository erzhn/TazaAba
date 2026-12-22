package kg.tazaaba.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// "Мои места" хранятся в SharedPreferences в виде JSON-строки.
// Поэтому список не пропадает после перезапуска приложения.
object PlacesStorage {

    private const val PREFS = "places_prefs"
    private const val KEY_PLACES = "places"
    private const val KEY_SELECTED = "selected_key"

    private val gson = Gson()

    // Места по умолчанию — города Кыргызстана, чтобы сразу было что сравнить
    private val defaultPlaces = listOf(
        Place("Бишкек", "Кыргызстан", 42.8746, 74.5698),
        Place("Ош", "Кыргызстан", 40.5283, 72.7985),
        Place("Каракол", "Иссык-Кульская область", 42.4907, 78.3936),
        Place("Чолпон-Ата", "Иссык-Кульская область", 42.6491, 77.0831)
    )

    fun getAll(context: Context): MutableList<Place> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_PLACES, null) ?: return defaultPlaces.toMutableList()
        val type = object : TypeToken<MutableList<Place>>() {}.type
        return gson.fromJson(json, type) ?: defaultPlaces.toMutableList()
    }

    private fun saveAll(context: Context, places: List<Place>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PLACES, gson.toJson(places)).apply()
    }

    // Добавить место. Возвращает false, если такое место уже есть
    fun add(context: Context, place: Place): Boolean {
        val places = getAll(context)
        if (places.any { it.key == place.key }) return false
        places.add(place)
        saveAll(context, places)
        return true
    }

    fun remove(context: Context, place: Place) {
        val places = getAll(context)
        places.removeAll { it.key == place.key }
        saveAll(context, places)
    }

    // Выбранное место (показывается на главном экране)
    fun getSelected(context: Context): Place {
        val places = getAll(context)
        val key = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED, null)
        return places.firstOrNull { it.key == key } ?: places.firstOrNull() ?: defaultPlaces[0]
    }

    fun setSelected(context: Context, place: Place) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SELECTED, place.key).apply()
    }
}
