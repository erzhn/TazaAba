package kg.tazaaba.app.data

import android.content.Context

// Профиль здоровья пользователя — по нему ИИ делает персональный совет
data class HealthProfile(
    val isRunner: Boolean = false,      // занимается спортом на улице
    val hasAsthma: Boolean = false,     // астма или болезни лёгких
    val hasKids: Boolean = false,       // в семье маленькие дети
    val isElderly: Boolean = false      // пожилой возраст
) {
    // Описание профиля обычным текстом — передаётся в запрос к ИИ
    fun describe(): String {
        val items = mutableListOf<String>()
        if (isRunner) items.add("занимается бегом или спортом на улице")
        if (hasAsthma) items.add("есть астма или болезни лёгких")
        if (hasKids) items.add("в семье есть маленькие дети")
        if (isElderly) items.add("пожилой возраст")
        return if (items.isEmpty()) "особенностей не указано" else items.joinToString("; ")
    }
}

// Настройки пользователя в SharedPreferences: профиль, гостевой режим, последний ИИ-совет
object UserPrefs {

    private const val PREFS = "user_prefs"

    fun getProfile(context: Context): HealthProfile {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return HealthProfile(
            isRunner = p.getBoolean("runner", false),
            hasAsthma = p.getBoolean("asthma", false),
            hasKids = p.getBoolean("kids", false),
            isElderly = p.getBoolean("elderly", false)
        )
    }

    fun saveProfile(context: Context, profile: HealthProfile) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("runner", profile.isRunner)
            .putBoolean("asthma", profile.hasAsthma)
            .putBoolean("kids", profile.hasKids)
            .putBoolean("elderly", profile.isElderly)
            .apply()
    }

    // Гостевой режим: пользователь нажал «Продолжить без входа»
    fun isGuest(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("guest", false)

    fun setGuest(context: Context, guest: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("guest", guest).apply()
    }

    // Последний ИИ-совет сохраняем, чтобы показать его без интернета
    fun saveAiTip(context: Context, placeKey: String, tip: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("tip_text_$placeKey", tip)
            .putLong("tip_time_$placeKey", System.currentTimeMillis())
            .apply()
    }

    fun loadAiTip(context: Context, placeKey: String): Pair<String, Long>? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val text = p.getString("tip_text_$placeKey", null) ?: return null
        return Pair(text, p.getLong("tip_time_$placeKey", 0L))
    }
}
