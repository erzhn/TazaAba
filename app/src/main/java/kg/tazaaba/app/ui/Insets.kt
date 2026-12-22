package kg.tazaaba.app.ui

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

// С Android 15 приложение рисуется «от края до края» (edge-to-edge):
// под статус-баром и под навигационной панелью. Эти функции добавляют отступы,
// чтобы содержимое не залезало под системные панели и клавиатуру.
object Insets {

    // Включаем edge-to-edge одинаково на всех версиях Android.
    // dark(...) — белые значки в статус-баре (он поверх бирюзовой панели)
    fun enable(activity: ComponentActivity) {
        activity.enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    }

    // Верхняя панель (Toolbar) получает отступ сверху на высоту статус-бара
    fun applyTop(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top)
            insets
        }
    }

    // Весь экран: отступ снизу на высоту клавиатуры (если она открыта) или навигационной панели
    // includeNavBar = true — для экранов без нижнего меню (иначе отступ даёт само меню)
    fun applyBottomWithKeyboard(
        view: View,
        includeNavBar: Boolean = false,
        onKeyboard: ((Boolean) -> Unit)? = null
    ) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            onKeyboard?.invoke(keyboardVisible)
            val navBar = if (includeNavBar) bars.bottom else 0
            v.updatePadding(bottom = if (keyboardVisible) ime.bottom else navBar)
            insets
        }
    }

    // Экран без нижнего меню: отступы сверху и снизу (с учётом клавиатуры)
    fun applyAll(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.updatePadding(top = bars.top, bottom = maxOf(bars.bottom, ime.bottom))
            insets
        }
    }
}
