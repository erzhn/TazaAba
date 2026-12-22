package kg.tazaaba.app.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

// Проверка: есть ли у устройства подключение к интернету.
// Требует разрешения ACCESS_NETWORK_STATE в AndroidManifest.xml
object NetworkHelper {
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
