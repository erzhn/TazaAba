package kg.tazaaba.app.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kg.tazaaba.app.R
import kg.tazaaba.app.ai.AiAdvisor
import kg.tazaaba.app.ai.AiConfig
import kg.tazaaba.app.data.AirRepository
import kg.tazaaba.app.data.Place
import kg.tazaaba.app.data.PlacesStorage
import kg.tazaaba.app.data.UiState
import kg.tazaaba.app.data.UserPrefs
import kg.tazaaba.app.network.AirResponse
import kg.tazaaba.app.util.AqiScale
import kg.tazaaba.app.util.ForecastHelper
import kg.tazaaba.app.util.NetworkHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Главный экран: текущий индекс AQI выбранного места, загрязнители и ИИ-совет на день
class MainActivity : AppCompatActivity() {

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var stateView: StateView
    private lateinit var textPlace: TextView
    private lateinit var textOffline: TextView
    private lateinit var textAqi: TextView
    private lateinit var textLevel: TextView
    private lateinit var textAdvice: TextView
    private lateinit var textUpdated: TextView
    private lateinit var textAiTip: TextView
    private lateinit var textAiMeta: TextView
    private lateinit var progressAi: ProgressBar
    private lateinit var buttonAiTip: MaterialButton

    private var loadedPlace: Place? = null   // для какого места сейчас показаны данные
    private var loadedAir: AirResponse? = null
    private var loadedAt = 0L
    private var loadJob: Job? = null         // текущая загрузка данных о воздухе

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insets.enable(this)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        Insets.applyTop(toolbar)
        toolbar.setOnMenuItemClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            true
        }

        swipeRefresh = findViewById(R.id.swipeRefresh)
        stateView = StateView(findViewById(R.id.stateView))
        textPlace = findViewById(R.id.textPlace)
        textOffline = findViewById(R.id.textOffline)
        textAqi = findViewById(R.id.textAqi)
        textLevel = findViewById(R.id.textLevel)
        textAdvice = findViewById(R.id.textAdvice)
        textUpdated = findViewById(R.id.textUpdated)
        textAiTip = findViewById(R.id.textAiTip)
        textAiMeta = findViewById(R.id.textAiMeta)
        progressAi = findViewById(R.id.progressAi)
        buttonAiTip = findViewById(R.id.buttonAiTip)

        swipeRefresh.setColorSchemeResources(R.color.primary)
        swipeRefresh.setOnRefreshListener { loadData() }
        textPlace.setOnClickListener { showPlacePicker() }
        buttonAiTip.setOnClickListener { onAiButton() }

        NavHelper.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_home)
    }

    override fun onResume() {
        super.onResume()
        findViewById<BottomNavigationView>(R.id.bottomNav).menu.findItem(R.id.nav_home).isChecked = true
        // Загружаем заново, если сменилось место или данные старше 10 минут
        val place = PlacesStorage.getSelected(this)
        val stale = System.currentTimeMillis() - loadedAt > 10 * 60 * 1000
        // Если загрузка ещё идёт, она могла начаться для другого места — начинаем заново
        if (place.key != loadedPlace?.key || stale || loadJob?.isActive == true) loadData()
        else showAiBlock()
    }

    // ---------- Загрузка данных ----------

    private fun loadData() {
        val place = PlacesStorage.getSelected(this)
        textPlace.text = place.name
        // Полноэкранный индикатор — только при первой загрузке, иначе крутится SwipeRefresh
        if (loadedAir == null || place.key != loadedPlace?.key) {
            swipeRefresh.visibility = View.GONE
            stateView.showLoading()
        }

        // lifecycleScope: корутина автоматически отменится, если экран закроют.
        // Прошлую загрузку отменяем сами, чтобы поздний ответ не показался под другим названием
        loadJob?.cancel()
        loadJob = lifecycleScope.launch {
            val state = AirRepository.loadAir(this@MainActivity, place)
            swipeRefresh.isRefreshing = false
            when (state) {
                is UiState.Success -> {
                    stateView.hide()
                    swipeRefresh.visibility = View.VISIBLE
                    loadedPlace = place
                    loadedAir = state.data
                    loadedAt = System.currentTimeMillis()
                    showAir(state)
                }
                is UiState.Empty -> showFullMessage("🌫️", state.message)
                is UiState.Error -> showFullMessage("📡", state.message)
                UiState.Loading -> Unit
            }
        }
    }

    private fun showFullMessage(emoji: String, message: String) {
        swipeRefresh.visibility = View.GONE
        loadedPlace = null
        loadedAir = null
        stateView.showMessage(emoji, message, "Повторить") { loadData() }
    }

    private fun showAir(state: UiState.Success<AirResponse>) {
        val current = state.data.current
        val level = AqiScale.levelFor(current?.usAqi)

        // Круг с индексом: цвет зависит от уровня загрязнения
        textAqi.text = current?.usAqi?.toString() ?: "—"
        (textAqi.background.mutate() as GradientDrawable).setColor(level.color)
        textAqi.setTextColor(level.textColor)
        textLevel.text = level.title
        textAdvice.text = level.advice

        setPollutant(R.id.cardPm25, "PM2.5", current?.pm25)
        setPollutant(R.id.cardPm10, "PM10", current?.pm10)
        setPollutant(R.id.cardNo2, "NO₂", current?.no2)
        setPollutant(R.id.cardO3, "O₃", current?.ozone)

        // Офлайн-режим: показываем, от какого времени данные
        if (state.fromCache) {
            textOffline.visibility = View.VISIBLE
            textOffline.text = "⚠ Нет связи с сервером. Показаны сохранённые данные от " +
                ForecastHelper.formatSavedTime(state.savedAt)
        } else {
            textOffline.visibility = View.GONE
        }
        textUpdated.text = "Данные модели на ${current?.time?.replace("T", " ") ?: "—"}" +
            " · загружено ${ForecastHelper.formatSavedTime(state.savedAt)}"

        showAiBlock()
    }

    private fun setPollutant(cardId: Int, name: String, value: Double?) {
        val card = findViewById<View>(cardId)
        card.findViewById<TextView>(R.id.textName).text = name
        card.findViewById<TextView>(R.id.textValue).text =
            value?.let { "%.0f".format(it) } ?: "—"
    }

    // ---------- Выбор места ----------

    private fun showPlacePicker() {
        val places = PlacesStorage.getAll(this)
        if (places.isEmpty()) {
            Toast.makeText(this, "Добавьте место на вкладке «Места»", Toast.LENGTH_SHORT).show()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Выберите место")
            .setItems(places.map { it.name }.toTypedArray()) { _, index ->
                PlacesStorage.setSelected(this, places[index])
                loadData()
            }
            .show()
    }

    // ---------- ИИ-совет (уровень 1) ----------

    private fun isLoggedIn() = FirebaseAuth.getInstance().currentUser != null

    // Показываем последний сохранённый совет или приглашение войти
    private fun showAiBlock() {
        progressAi.visibility = View.GONE
        buttonAiTip.isEnabled = true
        if (!isLoggedIn()) {
            // Ограничение доступа: ИИ только для зарегистрированных пользователей
            textAiTip.text = "🔒 Персональный ИИ-совет доступен после входа в аккаунт."
            textAiMeta.visibility = View.GONE
            buttonAiTip.text = "Войти"
            return
        }
        val place = loadedPlace ?: return
        val saved = UserPrefs.loadAiTip(this, place.key)
        if (saved != null) {
            textAiTip.text = saved.first
            textAiMeta.visibility = View.VISIBLE
            textAiMeta.text = "Совет от ${ForecastHelper.formatSavedTime(saved.second)}. " +
                getString(R.string.ai_disclaimer)
            buttonAiTip.text = "Обновить совет"
        } else {
            textAiTip.text = "Нажмите кнопку — ИИ учтёт прогноз на ближайшие часы и ваш профиль здоровья."
            textAiMeta.visibility = View.GONE
            buttonAiTip.text = "Получить ИИ-совет"
        }
    }

    private fun onAiButton() {
        if (!isLoggedIn()) {
            UserPrefs.setGuest(this, false)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        val place = loadedPlace ?: return
        val air = loadedAir ?: return
        if (!NetworkHelper.isOnline(this)) {
            Toast.makeText(this, "ИИ-совет недоступен без интернета", Toast.LENGTH_LONG).show()
            return
        }

        progressAi.visibility = View.VISIBLE
        buttonAiTip.isEnabled = false
        lifecycleScope.launch {
            try {
                val tip = AiAdvisor.getTip(place, air, UserPrefs.getProfile(this@MainActivity))
                UserPrefs.saveAiTip(this@MainActivity, place.key, tip)
                showAiBlock()
            } catch (e: CancellationException) {
                throw e // экран закрыли — корутину отменяем, это не ошибка
            } catch (e: Exception) {
                progressAi.visibility = View.GONE
                buttonAiTip.isEnabled = true
                textAiTip.text = "⚠ " + AiConfig.errorMessage(e)
            }
        }
    }
}
