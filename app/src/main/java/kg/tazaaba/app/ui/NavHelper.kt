package kg.tazaaba.app.ui

import android.app.Activity
import android.content.Intent
import com.google.android.material.bottomnavigation.BottomNavigationView
import kg.tazaaba.app.R

// Нижняя навигация, общая для четырёх основных экранов.
// Каждый пункт меню открывает свою Activity.
object NavHelper {

    fun setup(activity: Activity, nav: BottomNavigationView, currentItemId: Int) {
        nav.selectedItemId = currentItemId
        nav.setOnItemSelectedListener { item ->
            if (item.itemId == currentItemId) return@setOnItemSelectedListener true
            val target = when (item.itemId) {
                R.id.nav_home -> MainActivity::class.java
                R.id.nav_forecast -> ForecastActivity::class.java
                R.id.nav_places -> PlacesActivity::class.java
                R.id.nav_agent -> AgentActivity::class.java
                else -> return@setOnItemSelectedListener false
            }
            // REORDER_TO_FRONT: если экран уже открыт, он поднимается наверх, а не создаётся заново
            val intent = Intent(activity, target)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            activity.startActivity(intent)
            false // выделение переключит сам открывшийся экран
        }
    }
}
