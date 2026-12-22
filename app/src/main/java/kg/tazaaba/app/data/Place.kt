package kg.tazaaba.app.data

// Место, для которого показываем качество воздуха
data class Place(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
) {
    // Уникальный ключ места — по координатам (используется для кэша)
    val key: String get() = "%.3f_%.3f".format(java.util.Locale.US, latitude, longitude)
}
