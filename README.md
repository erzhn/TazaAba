# Таза Аба — качество воздуха в Кыргызстане с ИИ-агентом

Android-приложение (Kotlin, XML) для СРС.

- Данные о воздухе: Open-Meteo Air Quality API (модель CAMS). Поиск городов: Open-Meteo Geocoding API. Ни тому, ни другому не нужен ключ.
- Вход: Firebase Authentication (email и пароль) и гостевой режим.
- ИИ: Gemini через Firebase AI Logic.
  - Уровень 1: ИИ-совет на день.
  - Уровень 3: ИИ-агент с вызовом функций.

## Руководства

- [Руководство пользователя](docs/user-guide.md)
- [Руководство разработчика](docs/developer-guide.md)

## Запуск

1. Папка проекта должна лежать в пути **без русских букв**, например `D:\study\TazaAba`. Сборщик Android не работает с кириллицей в пути.
2. Откройте проект в Android Studio через File → Open и дождитесь синхронизации Gradle.
3. Нажмите Run.

## Firebase

Проект Firebase уже подключён: `app/google-services.json` относится к проекту `tazaaba`. Включены вход Email/Password и AI Logic (Gemini Developer API, бесплатный тариф Spark).

**App Check** подключён в приложении (`TazaAbaApp.kt`). С 21 января 2027 года Firebase требует его для AI Logic без возможности отключить.

- Отладочная сборка (`app-debug.apk`) использует отладочный токен. Его нужно зарегистрировать **на каждом устройстве** отдельно:
  1. Запустите приложение и задайте вопрос ИИ.
  2. В Logcat найдите строку `Enter this debug secret into the allow list` (фильтр `DebugAppCheckProvider`).
  3. Firebase Console → App Check → Apps → меню приложения `kg.tazaaba.app` → Manage debug tokens → добавьте токен.
  Токен не коммитьте и никому не передавайте. После переустановки или очистки данных он меняется.
- Релизная сборка использует Play Integrity: нужно зарегистрировать SHA-256 подписи в App Check и связать проект в Google Play Console.

Чтобы подключить другой проект Firebase:

1. Создайте проект на https://console.firebase.google.com и добавьте Android-приложение с именем пакета `kg.tazaaba.app`.
2. Замените `app/google-services.json` скачанным файлом.
3. Включите Authentication → Sign-in method → **Email/Password**.
4. Включите AI Logic → **Gemini Developer API**.
5. Выполните Sync Project with Gradle Files и пересоберите APK.

Если модель ИИ не найдена (ошибка 404), поменяйте `MODEL_NAME` в `app/src/main/java/kg/tazaaba/app/ai/AiConfig.kt`.

## Сборка APK

Выполните Build → Build App Bundle(s) / APK(s) → Build APK(s). Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

## Структура

```
app/src/main/java/kg/tazaaba/app/
  network/  Retrofit-интерфейсы, модели JSON, ApiClient
  data/     UiState, AirRepository, хранилища (SharedPreferences)
  util/     шкала AQI, прогноз и лучшее окно, проверка сети
  ai/       AiAdvisor (уровень 1), AirAgent (уровень 3), AiConfig
  ui/       6 экранов (Activity), адаптеры, навигация
```
