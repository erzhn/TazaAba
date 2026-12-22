package kg.tazaaba.app

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck

// Запускается раньше всех экранов.
// Здесь включается App Check: Firebase отвечает на ИИ-запросы, только если приложение
// подтвердило, что это именно оно. Провайдер проверки зависит от типа сборки:
// src/debug — отладочный токен, src/release — Play Integrity.
class TazaAbaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Должно выполниться до первого обращения к другим сервисам Firebase
        Firebase.appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
    }
}
