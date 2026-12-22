package kg.tazaaba.app.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kg.tazaaba.app.data.HealthProfile
import kg.tazaaba.app.data.Place
import kg.tazaaba.app.network.AirResponse
import kg.tazaaba.app.util.AqiScale
import kg.tazaaba.app.util.ForecastHelper

// УРОВЕНЬ 1: «ИИ-совет на день».
// Мы сами собираем все данные (текущий воздух, прогноз, профиль) в текст
// и отправляем модели ОДИН запрос. Модель возвращает готовый совет.
object AiAdvisor {

    // Модель создаётся один раз. systemInstruction — «роль» и правила для ИИ
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = AiConfig.MODEL_NAME,
            systemInstruction = content {
                text(
                    "Ты — помощник приложения «Таза Аба» о качестве воздуха в Кыргызстане. " +
                        "Пиши по-русски, дружелюбно, 3–4 коротких предложения без markdown. " +
                        "Опирайся только на переданные данные, указывай конкретные часы. " +
                        "Не ставь диагнозов и не назначай лекарства."
                )
            }
        )
    }

    suspend fun getTip(place: Place, air: AirResponse, profile: HealthProfile): String {
        val current = air.current
        val level = AqiScale.levelFor(current?.usAqi)
        val hours = ForecastHelper.upcomingHours(air, 16)
        val best = ForecastHelper.bestWindow(hours)

        // Прогноз в компактном виде: "15:00 — AQI 86; 16:00 — AQI 90; ..."
        val forecastText = hours.joinToString("; ") { "${it.time} (${it.day}) — AQI ${it.aqi ?: "?"}" }
            .ifEmpty { "нет актуальных данных" }

        val prompt = """
            Место: ${place.name}.
            Сейчас (${current?.time?.takeLast(5)}): US AQI = ${current?.usAqi}, уровень «${level.title}»,
            PM2.5 = ${current?.pm25} мкг/м³, PM10 = ${current?.pm10} мкг/м³.
            Прогноз AQI по часам: $forecastText.
            Лучшее окно для прогулки по расчёту приложения: ${best?.let { "${it.from.time}–${it.endTime}, средний AQI ${it.averageAqi}" } ?: "не определено"}.
            Профиль пользователя: ${profile.describe()}.
            Дай персональный совет на сегодня: можно ли гулять/заниматься спортом, когда лучше проветрить квартиру, нужна ли маска.
        """.trimIndent()

        val response = model.generateContent(prompt)
        return response.text?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "ИИ не смог сформировать совет. Попробуйте ещё раз."
    }
}
