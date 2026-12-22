package kg.tazaaba.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kg.tazaaba.app.R
import kg.tazaaba.app.data.AirRepository
import kg.tazaaba.app.data.Place
import kg.tazaaba.app.data.PlacesStorage
import kg.tazaaba.app.data.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

// «Мои места»: поиск города (Geocoding API), добавление, удаление,
// сравнение индекса AQI по всем местам и сортировка «сначала чище»
class PlacesActivity : AppCompatActivity() {

    private lateinit var editSearch: TextInputEditText
    private lateinit var progressSearch: ProgressBar
    private lateinit var textSearchMessage: TextView
    private lateinit var cardSearch: MaterialCardView
    private lateinit var switchSort: MaterialSwitch
    private lateinit var textNoPlaces: TextView

    private lateinit var searchAdapter: SearchAdapter
    private lateinit var placeAdapter: PlaceAdapter

    private var rows = listOf<PlaceRow>()
    private var placesJob: Job? = null
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insets.enable(this)
        setContentView(R.layout.activity_places)
        Insets.applyTop(findViewById<MaterialToolbar>(R.id.toolbar))

        editSearch = findViewById(R.id.editSearch)
        progressSearch = findViewById(R.id.progressSearch)
        textSearchMessage = findViewById(R.id.textSearchMessage)
        cardSearch = findViewById(R.id.cardSearch)
        switchSort = findViewById(R.id.switchSort)
        textNoPlaces = findViewById(R.id.textNoPlaces)

        // Поиск: по кнопке-лупе или по кнопке «Найти» на клавиатуре
        findViewById<TextInputLayout>(R.id.layoutSearch).setEndIconOnClickListener { search() }
        editSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { search(); true } else false
        }

        searchAdapter = SearchAdapter { place -> addPlace(place) }
        findViewById<RecyclerView>(R.id.recyclerSearch).apply {
            layoutManager = LinearLayoutManager(this@PlacesActivity)
            adapter = searchAdapter
        }

        placeAdapter = PlaceAdapter(
            onClick = { place ->
                PlacesStorage.setSelected(this, place)
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                )
            },
            onDelete = { place -> confirmDelete(place) }
        )
        findViewById<RecyclerView>(R.id.recyclerPlaces).apply {
            layoutManager = LinearLayoutManager(this@PlacesActivity)
            adapter = placeAdapter
        }

        switchSort.setOnCheckedChangeListener { _, _ -> showRows() }

        NavHelper.setup(this, findViewById(R.id.bottomNav), R.id.nav_places)
    }

    override fun onResume() {
        super.onResume()
        findViewById<BottomNavigationView>(R.id.bottomNav).menu.findItem(R.id.nav_places).isChecked = true
        loadPlaces()
    }

    // ---------- Поиск ----------

    private fun search() {
        val query = editSearch.text.toString().trim()
        if (query.length < 2) {
            editSearch.error = "Введите минимум 2 буквы"
            return
        }
        hideKeyboard()
        cardSearch.visibility = View.GONE
        textSearchMessage.visibility = View.GONE
        progressSearch.visibility = View.VISIBLE

        searchJob?.cancel() // ответ на прошлый запрос не должен заменить новый
        searchJob = lifecycleScope.launch {
            val state = AirRepository.searchPlaces(this@PlacesActivity, query)
            progressSearch.visibility = View.GONE
            when (state) {
                is UiState.Success -> {
                    searchAdapter.submit(state.data)
                    cardSearch.visibility = View.VISIBLE
                }
                is UiState.Empty -> showSearchMessage("🔍 " + state.message)
                is UiState.Error -> showSearchMessage("📡 " + state.message)
                UiState.Loading -> Unit
            }
        }
    }

    private fun showSearchMessage(text: String) {
        textSearchMessage.text = text
        textSearchMessage.visibility = View.VISIBLE
    }

    private fun addPlace(place: Place) {
        if (PlacesStorage.add(this, place)) {
            Toast.makeText(this, "«${place.name}» добавлен", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "«${place.name}» уже в списке", Toast.LENGTH_SHORT).show()
        }
        cardSearch.visibility = View.GONE
        editSearch.setText("")
        loadPlaces()
    }

    // ---------- Список мест ----------

    private fun confirmDelete(place: Place) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Удалить место?")
            .setMessage("«${place.name}» будет удалён из списка.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить") { _, _ ->
                PlacesStorage.remove(this, place)
                loadPlaces()
            }
            .show()
    }

    // Загружаем AQI для всех мест ПАРАЛЛЕЛЬНО (async), а не по очереди
    private fun loadPlaces() {
        val places = PlacesStorage.getAll(this)
        textNoPlaces.visibility = if (places.isEmpty()) View.VISIBLE else View.GONE
        rows = places.map { PlaceRow(it, null) }
        showRows()

        // Старая загрузка могла идти по прежнему списку (например, до удаления места)
        placesJob?.cancel()
        placesJob = lifecycleScope.launch {
            rows = places.map { place ->
                async {
                    when (val state = AirRepository.loadAir(this@PlacesActivity, place)) {
                        is UiState.Success -> PlaceRow(place, state.data.current?.usAqi ?: -1, state.fromCache)
                        else -> PlaceRow(place, -1)
                    }
                }
            }.awaitAll()
            showRows()
        }
    }

    // Сортировка: если включён переключатель — от самого чистого воздуха к самому грязному
    private fun showRows() {
        val list = if (switchSort.isChecked) {
            rows.sortedBy { if (it.aqi == null || it.aqi < 0) Int.MAX_VALUE else it.aqi }
        } else rows
        placeAdapter.submit(list)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(editSearch.windowToken, 0)
    }
}
