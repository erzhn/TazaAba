package kg.tazaaba.app.ui

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import kg.tazaaba.app.R
import kg.tazaaba.app.data.Place
import kg.tazaaba.app.util.AqiScale
import kg.tazaaba.app.util.HourItem

// Адаптеры RecyclerView: превращают список данных в строки на экране.

// ---------- Прогноз по часам ----------
class HourAdapter : RecyclerView.Adapter<HourAdapter.Holder>() {

    private val items = mutableListOf<HourItem>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<HourItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val time: TextView = view.findViewById(R.id.textTime)
        val day: TextView = view.findViewById(R.id.textDay)
        val bar: LinearProgressIndicator = view.findViewById(R.id.barAqi)
        val aqi: TextView = view.findViewById(R.id.textAqi)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_hour, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        val level = AqiScale.levelFor(item.aqi)
        holder.time.text = item.time
        holder.day.text = item.day
        holder.bar.progress = (item.aqi ?: 0).coerceAtMost(200)
        holder.bar.setIndicatorColor(level.color)
        holder.aqi.text = item.aqi?.toString() ?: "—"
        holder.aqi.setTextColor(level.textColor)
        (holder.aqi.background.mutate() as GradientDrawable).setColor(level.color)
    }
}

// ---------- Сохранённые места с индексом AQI ----------
// aqi == null — значение ещё загружается; -1 — не удалось загрузить
data class PlaceRow(val place: Place, val aqi: Int?, val fromCache: Boolean = false)

class PlaceAdapter(
    private val onClick: (Place) -> Unit,
    private val onDelete: (Place) -> Unit
) : RecyclerView.Adapter<PlaceAdapter.Holder>() {

    private val items = mutableListOf<PlaceRow>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<PlaceRow>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val aqi: TextView = view.findViewById(R.id.textAqi)
        val name: TextView = view.findViewById(R.id.textName)
        val region: TextView = view.findViewById(R.id.textRegion)
        val level: TextView = view.findViewById(R.id.textLevel)
        val delete: ImageButton = view.findViewById(R.id.buttonDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_place, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = items[position]
        holder.name.text = row.place.name
        holder.region.text = row.place.region
        val bg = holder.aqi.background.mutate() as GradientDrawable
        holder.aqi.setTextColor(android.graphics.Color.WHITE)
        when (row.aqi) {
            null -> {
                holder.aqi.text = "…"
                holder.level.text = "Загрузка…"
                bg.setColor(AqiScale.levelFor(null).color)
            }
            -1 -> {
                holder.aqi.text = "?"
                holder.level.text = "Нет данных"
                bg.setColor(AqiScale.levelFor(null).color)
            }
            else -> {
                val level = AqiScale.levelFor(row.aqi)
                holder.aqi.text = row.aqi.toString()
                holder.aqi.setTextColor(level.textColor)
                holder.level.text = level.title + if (row.fromCache) " · сохранено" else ""
                bg.setColor(level.color)
            }
        }
        holder.itemView.setOnClickListener { onClick(row.place) }
        holder.delete.setOnClickListener { onDelete(row.place) }
    }
}

// ---------- Результаты поиска города ----------
class SearchAdapter(private val onClick: (Place) -> Unit) :
    RecyclerView.Adapter<SearchAdapter.Holder>() {

    private val items = mutableListOf<Place>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Place>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.textName)
        val region: TextView = view.findViewById(R.id.textRegion)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_search_result, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val place = items[position]
        holder.name.text = place.name
        holder.region.text = place.region
        holder.itemView.setOnClickListener { onClick(place) }
    }
}

// ---------- Сообщения чата с ИИ-агентом ----------
enum class ChatType { USER, AGENT, TOOL, ERROR }

data class ChatMessage(val type: ChatType, val text: String)

class ChatAdapter : RecyclerView.Adapter<ChatAdapter.Holder>() {

    var items = listOf<ChatMessage>()
        private set

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<ChatMessage>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val row: LinearLayout = view.findViewById(R.id.row)
        val text: TextView = view.findViewById(R.id.textMessage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_chat, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val msg = items[position]
        val ctx = holder.itemView.context
        holder.text.text = msg.text
        holder.text.textSize = if (msg.type == ChatType.TOOL) 13f else 15f
        // Внешний вид зависит от того, кто «говорит»
        when (msg.type) {
            ChatType.USER -> {
                holder.row.gravity = Gravity.END
                holder.text.setBackgroundResource(R.drawable.bg_bubble_user)
                holder.text.setTextColor(ContextCompat.getColor(ctx, R.color.white))
            }
            ChatType.AGENT -> {
                holder.row.gravity = Gravity.START
                holder.text.setBackgroundResource(R.drawable.bg_bubble_agent)
                holder.text.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            }
            ChatType.TOOL -> {
                holder.row.gravity = Gravity.START
                holder.text.setBackgroundResource(R.drawable.bg_bubble_tool)
                holder.text.setTextColor(ContextCompat.getColor(ctx, R.color.primary_dark))
            }
            ChatType.ERROR -> {
                holder.row.gravity = Gravity.START
                holder.text.setBackgroundResource(R.drawable.bg_offline)
                holder.text.setTextColor(ContextCompat.getColor(ctx, R.color.offline_text))
            }
        }
    }
}
