package kg.tazaaba.app.data

import android.content.Context
import com.google.gson.JsonParseException
import kg.tazaaba.app.network.AirResponse
import kg.tazaaba.app.network.ApiClient
import kg.tazaaba.app.util.NetworkHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

// Репозиторий — единственное место, где приложение получает данные.
// Экраны не знают, откуда пришли данные (сеть или кэш): они получают готовый UiState.
object AirRepository {

    // Загрузка качества воздуха для места
    suspend fun loadAir(context: Context, place: Place): UiState<AirResponse> =
        // Dispatchers.IO — фоновый поток для сети и диска (главный поток не блокируется)
        withContext(Dispatchers.IO) {
            // 1. Нет интернета — сразу пробуем кэш
            if (!NetworkHelper.isOnline(context)) {
                return@withContext fromCacheOrError(
                    context, place, "Нет подключения к интернету"
                )
            }
            try {
                // 2. Запрос к API
                val response = ApiClient.airApi.getAirQuality(place.latitude, place.longitude)

                // 3. Пустой результат: сервер ответил, но данных нет
                if (response.current?.usAqi == null && response.hourly?.time.isNullOrEmpty()) {
                    return@withContext UiState.Empty("Для этого места нет данных о качестве воздуха")
                }

                // 4. Успех — сохраняем в кэш и отдаём на экран
                CacheStorage.save(context, place, response)
                UiState.Success(response)
            } catch (e: HttpException) {
                // Сервер ответил кодом ошибки (4xx, 5xx)
                val text = if (e.code() >= 500) "Сервер временно недоступен (код ${e.code()})"
                else "Ошибка запроса к серверу (код ${e.code()})"
                fromCacheOrError(context, place, text)
            } catch (e: IOException) {
                // Нет соединения, таймаут, DNS не найден
                fromCacheOrError(context, place, "Не удалось связаться с сервером. Проверьте интернет")
            } catch (e: JsonParseException) {
                // Сервер прислал JSON неожиданного формата
                fromCacheOrError(context, place, "Сервер вернул некорректные данные")
            }
        }

    // Если есть кэш — показываем его с пометкой, иначе — ошибку
    private fun fromCacheOrError(context: Context, place: Place, error: String): UiState<AirResponse> {
        val cached = CacheStorage.load(context, place)
        return if (cached != null) {
            UiState.Success(cached.first, fromCache = true, savedAt = cached.second)
        } else {
            UiState.Error("$error.\nСохранённых данных для «${place.name}» пока нет.")
        }
    }

    // Поиск города через Geocoding API (второй внешний API)
    suspend fun searchPlaces(context: Context, query: String): UiState<List<Place>> =
        withContext(Dispatchers.IO) {
            if (!NetworkHelper.isOnline(context)) {
                return@withContext UiState.Error("Поиск недоступен: нет подключения к интернету")
            }
            try {
                val response = ApiClient.geoApi.search(query)
                val places = response.results.orEmpty()
                    .filter { it.name != null && it.latitude != null && it.longitude != null }
                    .map {
                        Place(
                            name = it.name!!,
                            region = listOfNotNull(it.region, it.country).distinct().joinToString(", "),
                            latitude = it.latitude!!,
                            longitude = it.longitude!!
                        )
                    }
                if (places.isEmpty()) UiState.Empty("По запросу «$query» ничего не найдено")
                else UiState.Success(places)
            } catch (e: HttpException) {
                UiState.Error("Ошибка сервера поиска (код ${e.code()})")
            } catch (e: IOException) {
                UiState.Error("Не удалось связаться с сервером. Проверьте интернет")
            } catch (e: JsonParseException) {
                UiState.Error("Сервер вернул некорректные данные")
            }
        }

    // Найти место по названию: сначала среди сохранённых, потом через поиск (для ИИ-агента)
    suspend fun findPlace(context: Context, name: String): Place? {
        val saved = PlacesStorage.getAll(context)
            .firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        if (saved != null) return saved
        val result = searchPlaces(context, name)
        return if (result is UiState.Success) result.data.firstOrNull() else null
    }
}
