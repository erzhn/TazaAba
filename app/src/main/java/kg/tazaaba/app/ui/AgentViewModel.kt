package kg.tazaaba.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kg.tazaaba.app.ai.AiConfig
import kg.tazaaba.app.ai.AirAgent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Что сейчас показывать на экране чата
data class ChatState(val messages: List<ChatMessage>, val isBusy: Boolean = false)

// ViewModel живёт дольше Activity: при повороте экрана Activity создаётся заново,
// а переписка, история агента и уже отправленный вопрос остаются здесь.
class AgentViewModel(application: Application) : AndroidViewModel(application) {

    private val agent by lazy { AirAgent(getApplication()) } // создаётся при первом вопросе

    private val greeting = ChatMessage(
        ChatType.AGENT,
        "Салам! Я ИИ-агент «Таза Аба». Спросите меня про воздух в любом городе — " +
            "я сам получу свежие данные и отвечу. Вызовы функций будут видны в чате 🔧"
    )

    private val mutableState = MutableStateFlow(ChatState(listOf(greeting)))
    val state = mutableState.asStateFlow()

    fun showError(text: String) {
        mutableState.update { it.copy(messages = it.messages + ChatMessage(ChatType.ERROR, text)) }
    }

    fun ask(question: String) {
        if (state.value.isBusy) return
        mutableState.update {
            ChatState(
                it.messages + ChatMessage(ChatType.USER, question) + ChatMessage(ChatType.AGENT, "Думаю…"),
                isBusy = true
            )
        }

        // viewModelScope: запрос отменится, только когда экран закроют насовсем
        viewModelScope.launch {
            val reply = try {
                val answer = agent.ask(question) { toolCall -> showToolCall(toolCall) }
                ChatMessage(ChatType.AGENT, answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ChatMessage(ChatType.ERROR, "⚠ " + AiConfig.errorMessage(e))
            }
            // Ответ встаёт на место строки «Думаю…»
            mutableState.update { ChatState(it.messages.dropLast(1) + reply) }
        }
    }

    // Показываем каждый вызов функции перед строкой «Думаю…»
    private fun showToolCall(toolCall: String) {
        mutableState.update {
            val line = ChatMessage(ChatType.TOOL, "🔧 $toolCall")
            it.copy(messages = it.messages.dropLast(1) + line + it.messages.last())
        }
    }
}
