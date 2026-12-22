package kg.tazaaba.app.ui

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import kg.tazaaba.app.R
import kg.tazaaba.app.data.AirRepository
import kg.tazaaba.app.data.PlacesStorage
import kg.tazaaba.app.data.UiState
import kg.tazaaba.app.network.AirResponse
import kg.tazaaba.app.util.AqiScale
import kg.tazaaba.app.util.ForecastHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Прогноз качества воздуха на 24 часа и «лучшее время для прогулки»
class ForecastActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var stateView: StateView
    private lateinit var textOffline: TextView
    private val adapter = HourAdapter()
    private var loadJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insets.enable(this)
        setContentView(R.layout.activity_forecast)

        toolbar = findViewById(R.id.toolbar)
        Insets.applyTop(toolbar)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        stateView = StateView(findViewById(R.id.stateView))
        textOffline = findViewById(R.id.textOffline)

        val recycler = findViewById<RecyclerView>(R.id.recyclerHours)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        swipeRefresh.setColorSchemeResources(R.color.primary)
        swipeRefresh.setOnRefreshListener { loadData() }

        NavHelper.setup(this, findViewById(R.id.bottomNav), R.id.nav_forecast)
    }

    override fun onResume() {
        super.onResume()
        findViewById<BottomNavigationView>(R.id.bottomNav).menu.findItem(R.id.nav_forecast).isChecked = true
        loadData() // место могли сменить на другом экране
    }

    private fun loadData() {
        val place = PlacesStorage.getSelected(this)
        toolbar.subtitle = place.name
        if (!swipeRefresh.isRefreshing) {
            swipeRefresh.visibility = View.GONE
            stateView.showLoading("Загружаем прогноз…")
        }
        loadJob?.cancel() // место могли сменить, пока шла прошлая загрузка
        loadJob = lifecycleScope.launch {
            val state = AirRepository.loadAir(this@ForecastActivity, place)
            swipeRefresh.isRefreshing = false
            when (state) {
                is UiState.Success -> showForecast(state)
                is UiState.Empty -> showMessage("🌫️", state.message)
                is UiState.Error -> showMessage("📡", state.message)
                UiState.Loading -> Unit
            }
        }
    }

    private fun showMessage(emoji: String, message: String) {
        swipeRefresh.visibility = View.GONE
        stateView.showMessage(emoji, message, "Повторить") { loadData() }
    }

    private fun showForecast(state: UiState.Success<AirResponse>) {
        val hours = ForecastHelper.upcomingHours(state.data, 24)
        if (hours.isEmpty()) {
            val message = if (state.fromCache) {
                "Сохранённый прогноз устарел. Подключитесь к интернету"
            } else {
                "Прогноз для этого места пока недоступен"
            }
            showMessage("🌫️", message)
            return
        }
        stateView.hide()
        swipeRefresh.visibility = View.VISIBLE
        adapter.submit(hours)

        textOffline.visibility = if (state.fromCache) View.VISIBLE else View.GONE
        textOffline.text = "⚠ Нет связи с сервером. Прогноз сохранён " +
            ForecastHelper.formatSavedTime(state.savedAt)

        // Карточка «лучшее время»
        val best = ForecastHelper.bestWindow(hours)
        val card = findViewById<MaterialCardView>(R.id.cardBest)
        if (best == null) {
            card.visibility = View.GONE
            return
        }
        card.visibility = View.VISIBLE
        val level = AqiScale.levelFor(best.averageAqi)
        val badge = findViewById<TextView>(R.id.textBestAqi)
        badge.text = best.averageAqi.toString()
        badge.setTextColor(level.textColor)
        (badge.background.mutate() as GradientDrawable).setColor(level.color)
        findViewById<TextView>(R.id.textBestTime).text = "${best.from.time} – ${best.endTime}"
        findViewById<TextView>(R.id.textBestNote).text = "${best.from.day.replaceFirstChar { it.uppercase() }}, уровень «${level.title}»"
    }
}
