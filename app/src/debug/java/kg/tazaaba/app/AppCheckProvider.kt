package kg.tazaaba.app

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

// Отладочная сборка: при первом ИИ-запросе на устройстве создаётся секретный токен
// и печатается в Logcat. Его нужно один раз зарегистрировать в консоли Firebase.
fun appCheckProviderFactory(): AppCheckProviderFactory =
    DebugAppCheckProviderFactory.getInstance()
