package kg.tazaaba.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import kg.tazaaba.app.R
import kg.tazaaba.app.data.UserPrefs
import kg.tazaaba.app.util.NetworkHelper
import kotlinx.coroutines.launch

// Экран ИИ-агента (уровень 3): чат, в котором Gemini сам вызывает функции приложения
class AgentActivity : AppCompatActivity() {

    private lateinit var stateView: StateView
    private lateinit var chatArea: LinearLayout
    private lateinit var recycler: RecyclerView
    private lateinit var editMessage: EditText
    private lateinit var buttonSend: FloatingActionButton
    private lateinit var bottomNav: BottomNavigationView

    private val adapter = ChatAdapter()
    private val viewModel: AgentViewModel by viewModels() // переписка переживает поворот экрана

    private val suggestions = listOf(
        "Где сейчас чище: в Бишкеке или в Чолпон-Ате?",
        "Когда сегодня лучше выйти на пробежку?",
        "Можно ли сейчас проветрить квартиру?",
        "Каким будет воздух вечером?"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insets.enable(this)
        setContentView(R.layout.activity_agent)
        Insets.applyTop(findViewById<MaterialToolbar>(R.id.toolbar))

        stateView = StateView(findViewById(R.id.stateView))
        chatArea = findViewById(R.id.chatArea)
        recycler = findViewById(R.id.recyclerChat)
        editMessage = findViewById(R.id.editMessage)
        buttonSend = findViewById(R.id.buttonSend)
        bottomNav = findViewById(R.id.bottomNav)

        // Когда открыта клавиатура — прячем нижнее меню, чтобы поле ввода было над клавиатурой
        Insets.applyBottomWithKeyboard(findViewById(R.id.agentRoot)) { keyboardVisible ->
            bottomNav.visibility = if (keyboardVisible) View.GONE else View.VISIBLE
        }

        recycler.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        recycler.adapter = adapter

        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        suggestions.forEach { text ->
            val chip = Chip(this)
            chip.text = text
            chip.setOnClickListener { send(text) }
            chipGroup.addView(chip)
        }

        buttonSend.setOnClickListener { send(editMessage.text.toString()) }

        // Перерисовываем чат при каждом изменении состояния, пока экран виден
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { showChat(it) }
            }
        }

        NavHelper.setup(this, bottomNav, R.id.nav_agent)
    }

    override fun onResume() {
        super.onResume()
        bottomNav.menu.findItem(R.id.nav_agent).isChecked = true
        // Ограничение доступа: агент доступен только авторизованным пользователям
        if (FirebaseAuth.getInstance().currentUser == null) {
            chatArea.visibility = View.GONE
            stateView.showMessage(
                "🔒", "ИИ-агент доступен только после входа в аккаунт.\n" +
                    "Это защищает бесплатный лимит запросов к ИИ.", "Войти или зарегистрироваться"
            ) {
                UserPrefs.setGuest(this, false)
                startActivity(
                    Intent(this, LoginActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            }
        } else {
            stateView.hide()
            chatArea.visibility = View.VISIBLE
        }
    }

    private fun send(rawText: String) {
        val question = rawText.trim()
        if (question.isEmpty() || viewModel.state.value.isBusy) return

        // Проверка сети до запроса
        if (!NetworkHelper.isOnline(this)) {
            viewModel.showError("📡 ИИ-агент недоступен без интернета. Проверьте подключение.")
            return
        }

        editMessage.setText("")
        viewModel.ask(question)
    }

    private fun showChat(state: ChatState) {
        buttonSend.isEnabled = !state.isBusy
        buttonSend.alpha = if (state.isBusy) 0.5f else 1f
        // Если сообщения не изменились, не трогаем список: прокрутка останется на месте
        if (adapter.items == state.messages) return
        adapter.submit(state.messages)
        scrollDown()
    }

    private fun scrollDown() {
        recycler.post { recycler.scrollToPosition(adapter.itemCount - 1) }
    }
}
