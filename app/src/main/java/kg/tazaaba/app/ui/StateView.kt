package kg.tazaaba.app.ui

import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import kg.tazaaba.app.R

// Помощник для блока состояний (layout/view_state.xml), который есть на каждом экране:
// загрузка, пустой результат, ошибка, «нужно войти».
class StateView(private val root: View) {

    private val progress: ProgressBar = root.findViewById(R.id.stateProgress)
    private val icon: TextView = root.findViewById(R.id.stateIcon)
    private val text: TextView = root.findViewById(R.id.stateText)
    private val button: MaterialButton = root.findViewById(R.id.stateButton)

    // Состояние загрузки
    fun showLoading(message: String = "Загрузка данных…") {
        root.visibility = View.VISIBLE
        progress.visibility = View.VISIBLE
        icon.visibility = View.GONE
        text.text = message
        button.visibility = View.GONE
    }

    // Сообщение (ошибка / пусто / нужен вход) с необязательной кнопкой
    fun showMessage(emoji: String, message: String, buttonText: String? = null, onClick: (() -> Unit)? = null) {
        root.visibility = View.VISIBLE
        progress.visibility = View.GONE
        icon.visibility = View.VISIBLE
        icon.text = emoji
        text.text = message
        if (buttonText != null && onClick != null) {
            button.visibility = View.VISIBLE
            button.text = buttonText
            button.setOnClickListener { onClick() }
        } else {
            button.visibility = View.GONE
        }
    }

    fun hide() {
        root.visibility = View.GONE
    }
}
