package kg.tazaaba.app.ai

import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException

// Общие настройки ИИ.
// Ключ API в приложении НЕ хранится: запросы к Gemini идут через Firebase AI Logic,
// который знает ключ на своей стороне и пускает только наше приложение.
object AiConfig {

    // Модель Gemini, доступная на бесплатном тарифе Firebase (Spark)
    const val MODEL_NAME = "gemini-3.8-flash"

    // Понятное сообщение для пользователя вместо технического текста ошибки
    fun errorMessage(e: Exception): String = when (e) {
        is QuotaExceededException -> "Превышен лимит запросов к ИИ. Попробуйте через минуту."
        is ServerException -> "Сервер ИИ временно недоступен. Попробуйте позже."
        is FirebaseAIException -> "ИИ не смог ответить: ${e.message ?: "неизвестная ошибка"}"
        is java.io.IOException -> "Нет связи с сервером ИИ. Проверьте интернет."
        else -> "Ошибка ИИ: ${e.message ?: e.javaClass.simpleName}"
    }
}
