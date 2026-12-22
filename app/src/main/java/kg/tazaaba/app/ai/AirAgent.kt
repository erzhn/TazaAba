package kg.tazaaba.app.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kg.tazaaba.app.data.AirRepository
import kg.tazaaba.app.data.PlacesStorage
import kg.tazaaba.app.data.UiState
import kg.tazaaba.app.data.UserPrefs
import kg.tazaaba.app.util.AqiScale
import kg.tazaaba.app.util.ForecastHelper
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// УРОВЕНЬ 3: ИИ-агент с вызовом функций (function calling).
//
// Отличие от AiAdvisor: здесь мы НЕ передаём данные заранее.
// Мы описываем модели 3 «инструмента» (функции нашего приложения),
// и модель САМА решает, какие из них вызвать, чтобы ответить на вопрос.
//
// Цикл работы:
//   1) отправляем вопрос пользователя;
//   2) модель отвечает «вызови getCurrentAir(city = "Каракол")»;
//   3) приложение выполняет функцию (реальный запрос к Open-Meteo);
//   4) результат (JSON) отправляем обратно модели;
//   5) повторяем, пока модель не даст обычный текстовый ответ.
class AirAgent(private val context: Context) {

    // ---------- Описание инструментов для модели ----------

    private val getCurrentAir = FunctionDeclaration(
        name = "getCurrentAir",
        description = "Получить текущее качество воздуха (US AQI, PM2.5, PM10) в указанном городе или месте.",
        parameters = mapOf(
            "city" to Schema.string("Название города или места, например «Бишкек» или «Каракол».")
        )
    )

    private val getForecast = FunctionDeclaration(
        name = "getForecast",
        description = "Получить почасовой прогноз качества воздуха (US AQI и PM2.5) на ближайшие часы.",
        parameters = mapOf(
            "city" to Schema.string("Название города или места."),
            "hours" to Schema.integer("Сколько часов вперёд нужно, от 1 до 48.")
        ),
        optionalParameters = listOf("hours")
    )

    private val findBestTime = FunctionDeclaration(
        name = "findBestTime",
        description = "Найти лучшее 2-часовое окно в ближайшие 24 часа (с 06:00 до 22:00) для прогулки " +
            "или спорта на улице — время с самым чистым воздухом.",
        parameters = mapOf(
            "city" to Schema.string("Название города или места.")
        )
    )

    // ---------- Модель и чат ----------

    // История сообщений, поэтому агент помнит предыдущие вопросы
    private var history: List<Content> = emptyList()

    // Системная инструкция задаётся только при создании модели. Поэтому перед каждым
    // вопросом создаём модель заново и передаём ей прежнюю историю: так агент видит
    // свежие профиль здоровья, места и время
    private fun startChat(): Chat = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
        modelName = AiConfig.MODEL_NAME,
        tools = listOf(Tool.functionDeclarations(listOf(getCurrentAir, getForecast, findBestTime))),
        systemInstruction = content { text(buildSystemPrompt()) }
    ).startChat(history)

    private fun buildSystemPrompt(): String {
        val profile = UserPrefs.getProfile(context)
        val places = PlacesStorage.getAll(context).joinToString(", ") { it.name }
        val now = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru")).format(Date())
        return """
            Ты — ИИ-агент приложения «Таза Аба» о качестве воздуха в Кыргызстане.
            Отвечай по-русски, кратко (до 5 предложений), без markdown-разметки.
            Для ЛЮБЫХ данных о воздухе обязательно вызывай функции, никогда не выдумывай цифры.
            Если нужно сравнить несколько мест — вызови функцию для каждого места.
            Шкала US AQI: 0–50 хорошо, 51–100 умеренно, 101–150 вредно для чувствительных,
            151–200 вредно, 201–300 очень вредно, 300+ опасно.
            Данные — прогнозная модель CAMS (через Open-Meteo), а не городские датчики.
            Не ставь диагнозов и не назначай лекарства.
            Текущие дата и время: $now.
            Сохранённые места пользователя: $places.
            Профиль пользователя: ${profile.describe()}.
            Если город в вопросе не назван, используй «${PlacesStorage.getSelected(context).name}».
        """.trimIndent()
    }

    // ---------- Главный метод: вопрос -> ответ ----------

    // onToolCall вызывается каждый раз, когда модель решила вызвать функцию,
    // чтобы показать это в чате («🔧 getCurrentAir(Каракол)»)
    suspend fun ask(question: String, onToolCall: (String) -> Unit): String {
        val chat = startChat()
        var response = chat.sendMessage(question)

        var steps = 0
        // Пока модель просит вызвать функции — выполняем их (не более 5 раундов, защита от зацикливания)
        while (response.functionCalls.isNotEmpty() && steps < 5) {
            val results = response.functionCalls.map { call ->
                onToolCall(describeCall(call))
                FunctionResponsePart(call.name, executeTool(call))
            }
            // Отправляем результаты всех функций обратно модели одним сообщением
            response = chat.sendMessage(content("user") {
                results.forEach { part(it) }
            })
            steps++
        }

        // Незаконченный вызов функции в историю не берём: следующий запрос с ним не пройдёт
        if (response.functionCalls.isEmpty()) history = chat.history.toList()

        return response.text?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "Не удалось получить ответ. Попробуйте переформулировать вопрос."
    }

    private fun describeCall(call: FunctionCallPart): String {
        val args = call.args.values.joinToString(", ") { it.jsonPrimitive.content }
        return "${call.name}($args)"
    }

    // ---------- Выполнение инструментов (обычный Kotlin-код приложения) ----------

    private suspend fun executeTool(call: FunctionCallPart): JsonObject {
        val city = call.args["city"]?.jsonPrimitive?.content
            ?: return error("Не указан город")

        val place = AirRepository.findPlace(context, city)
            ?: return error("Место «$city» не найдено")

        val state = AirRepository.loadAir(context, place)
        if (state !is UiState.Success) {
            val message = when (state) {
                is UiState.Error -> state.message
                is UiState.Empty -> state.message
                else -> "Нет данных"
            }
            return error(message)
        }
        val air = state.data

        return when (call.name) {
            "getCurrentAir" -> {
                val c = air.current
                buildJsonObject {
                    put("place", place.name)
                    put("region", place.region)
                    put("time", c?.time)
                    put("us_aqi", c?.usAqi)
                    put("level", AqiScale.levelFor(c?.usAqi).title)
                    put("pm2_5", c?.pm25)
                    put("pm10", c?.pm10)
                    put("from_cache", state.fromCache)
                }
            }
            "getForecast" -> {
                val count = (call.args["hours"]?.jsonPrimitive?.intOrNull ?: 12).coerceIn(1, 48)
                val hours = ForecastHelper.upcomingHours(air, count)
                if (hours.isEmpty()) return error("Нет актуального прогноза для этого места")
                buildJsonObject {
                    put("place", place.name)
                    putJsonArray("hours") {
                        hours.forEach { h ->
                            addJsonObject {
                                put("time", "${h.day} ${h.time}")
                                put("us_aqi", h.aqi)
                                put("pm2_5", h.pm25)
                            }
                        }
                    }
                }
            }
            "findBestTime" -> {
                val best = ForecastHelper.bestWindow(ForecastHelper.upcomingHours(air, 24))
                    ?: return error("Недостаточно данных прогноза")
                buildJsonObject {
                    put("place", place.name)
                    put("from", "${best.from.day} ${best.from.time}")
                    put("to", "${best.to.day} ${best.endTime}")
                    put("average_us_aqi", best.averageAqi)
                    put("level", AqiScale.levelFor(best.averageAqi).title)
                }
            }
            else -> error("Неизвестная функция ${call.name}")
        }
    }

    private fun error(message: String): JsonObject = buildJsonObject { put("error", message) }
}
