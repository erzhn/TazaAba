package kg.tazaaba.app.util

import android.graphics.Color

// Уровень качества воздуха по шкале US AQI (индекс 0–500)
data class AqiLevel(
    val title: String,      // название уровня
    val advice: String,     // короткий совет
    val color: Int,         // цвет для круга и значков
    val textColor: Int      // цвет текста поверх этого цвета
)

// Перевод числа AQI в понятный уровень: цвет + совет.
// Границы взяты из официальной шкалы US EPA.
object AqiScale {

    fun levelFor(aqi: Int?): AqiLevel = when {
        aqi == null -> AqiLevel(
            "Нет данных", "Данные временно недоступны",
            Color.parseColor("#9AA5B1"), Color.WHITE
        )
        aqi <= 50 -> AqiLevel(
            "Хорошо", "Воздух чистый. Отличное время для прогулок и проветривания.",
            Color.parseColor("#2E9E5B"), Color.WHITE
        )
        aqi <= 100 -> AqiLevel(
            "Умеренно", "Приемлемо. Очень чувствительным людям лучше сократить долгие нагрузки на улице.",
            Color.parseColor("#F2C230"), Color.parseColor("#3A2E00")
        )
        aqi <= 150 -> AqiLevel(
            "Вредно для чувствительных",
            "Детям, пожилым и людям с астмой стоит ограничить время на улице.",
            Color.parseColor("#F07C00"), Color.WHITE
        )
        aqi <= 200 -> AqiLevel(
            "Вредно", "Сократите прогулки, не проветривайте. На улице — маска FFP2/KN95.",
            Color.parseColor("#D93025"), Color.WHITE
        )
        aqi <= 300 -> AqiLevel(
            "Очень вредно", "Оставайтесь дома, закройте окна, включите очиститель воздуха.",
            Color.parseColor("#8E44AD"), Color.WHITE
        )
        else -> AqiLevel(
            "Опасно", "Чрезвычайный уровень загрязнения. Не выходите на улицу без необходимости.",
            Color.parseColor("#7E0023"), Color.WHITE
        )
    }
}
