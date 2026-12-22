package kg.tazaaba.app.data

// Все возможные состояния экрана при загрузке данных.
// sealed class = закрытый список вариантов: компилятор заставит обработать каждый в when.
sealed class UiState<out T> {

    // Идёт загрузка — показываем индикатор
    object Loading : UiState<Nothing>()

    // Данные получены. fromCache = true, если интернета нет и показаны сохранённые данные
    data class Success<T>(
        val data: T,
        val fromCache: Boolean = false,
        val savedAt: Long = System.currentTimeMillis()
    ) : UiState<T>()

    // Запрос прошёл успешно, но данных нет (например, город не найден)
    data class Empty(val message: String) : UiState<Nothing>()

    // Ошибка: нет интернета, сервер недоступен и т. п.
    data class Error(val message: String) : UiState<Nothing>()
}
