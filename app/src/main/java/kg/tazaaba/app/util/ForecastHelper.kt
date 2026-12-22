package kg.tazaaba.app.util

import kg.tazaaba.app.network.AirResponse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Один час прогноза
data class HourItem(
    val time: String,     // "14:00"
    val day: String,      // "сегодня" / "завтра"
    val aqi: Int?,
    val pm25: Double?
)

// Лучшее окно для прогулки
data class BestWindow(
    val from: HourItem,
    val to: HourItem,
    val averageAqi: Int
) {
    // Окно заканчивается в конце второго часа: часы 10:00 и 11:00 — это окно 10:00–12:00
    val endTime: String
        get() = "%02d:00".format(Locale.US, (to.time.take(2).toInt() + 1) % 24)
}

object ForecastHelper {

    // Ближайшие часы прогноза, начиная с текущего.
    // Время в API имеет вид "2026-12-11T17:00" — его можно сравнивать как строку.
    // «Сейчас» берётся с часов телефона, а не из ответа API: ответ может лежать в кэше
    // со вчерашнего дня. Если все часы прогноза уже прошли, список будет пустым.
    fun upcomingHours(
        air: AirResponse,
        count: Int = 24,
        nowMillis: Long = System.currentTimeMillis()
    ): List<HourItem> {
        val hourly = air.hourly ?: return emptyList()
        val times = hourly.time ?: return emptyList()
        val now = localTime(nowMillis, air.timezone)
        val today = now.take(10) // "2026-12-11"

        val result = mutableListOf<HourItem>()
        for (i in times.indices) {
            val t = times[i]
            if (t.take(13) < now.take(13)) continue // пропускаем прошедшие часы
            result.add(
                HourItem(
                    time = t.substring(11, 16),
                    day = if (t.take(10) == today) "сегодня" else "завтра",
                    aqi = hourly.usAqi?.getOrNull(i),
                    pm25 = hourly.pm25?.getOrNull(i)
                )
            )
            if (result.size == count) break
        }
        return result
    }

    // Время в часовом поясе места, в том же виде, что и в ответе API
    private fun localTime(millis: Long, timezone: String?): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        if (timezone != null) format.timeZone = TimeZone.getTimeZone(timezone)
        return format.format(Date(millis))
    }

    // Ищем 2 часа подряд с минимальным средним AQI, но только днём (с 06:00 до 22:00),
    // чтобы не советовать гулять ночью
    fun bestWindow(hours: List<HourItem>): BestWindow? {
        var best: BestWindow? = null
        for (i in 0 until hours.size - 1) {
            val a = hours[i]
            val b = hours[i + 1]
            val hour = a.time.take(2).toInt()
            if (hour < 6 || hour > 20) continue // окно из двух часов должно закончиться до 22:00
            val aqiA = a.aqi ?: continue
            val aqiB = b.aqi ?: continue
            val avg = (aqiA + aqiB) / 2
            if (best == null || avg < best.averageAqi) {
                best = BestWindow(a, b, avg)
            }
        }
        return best
    }

    // Текст «обновлено 14:05» / «11.12 в 14:05»
    fun formatSavedTime(millis: Long): String {
        val now = System.currentTimeMillis()
        val sameDay = SimpleDateFormat("yyyyMMdd", Locale.US).let {
            it.format(Date(now)) == it.format(Date(millis))
        }
        val pattern = if (sameDay) "HH:mm" else "dd.MM 'в' HH:mm"
        return SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(Date(millis))
    }
}
