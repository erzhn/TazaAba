# Руководство разработчика

## Что используется

- Kotlin, разметка XML, по одной Activity на экран.
- `minSdk` 24, `targetSdk` 36, `compileSdk` 37.
- Gradle 9.4.1, Android Gradle Plugin 9.2.1, Kotlin 2.4.21, JDK 21.
- Retrofit, Gson, OkHttp, корутины.
- Firebase Authentication, AI Logic (Gemini) и App Check.

Версии библиотек записаны в `gradle/libs.versions.toml`.

## Запуск

1. Склонируйте репозиторий в папку **без русских букв** в пути:

   ```
   git clone https://github.com/erzhn/TazaAba.git
   ```

2. Откройте папку в Android Studio (File → Open) и дождитесь синхронизации Gradle.
3. Выберите телефон или эмулятор и нажмите Run.

Ключи для Open-Meteo не нужны. Файл `local.properties` с путём к Android SDK Android Studio создаёт сама.

## Сборка из консоли

```
.\gradlew.bat assembleDebug
```

Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

## Структура

```
app/src/main/java/kg/tazaaba/app/
  TazaAbaApp.kt   подключает App Check при запуске
  ui/             экраны, адаптеры, AgentViewModel
  data/           AirRepository, UiState, хранилища
  network/        описание запросов и классы ответов
  util/           шкала AQI, прогноз, проверка сети
  ai/             AiAdvisor, AirAgent, AiConfig
app/src/debug/    App Check для отладочной сборки
app/src/release/  App Check для релизной сборки
```

| Экран | Класс |
|---|---|
| Вход и регистрация (запускается первым) | `LoginActivity` |
| Главный | `MainActivity` |
| Прогноз | `ForecastActivity` |
| Места | `PlacesActivity` |
| ИИ-агент | `AgentActivity` |
| Профиль | `ProfileActivity` |

Переходы через нижнее меню настроены в `NavHelper`.

## Как идут данные

1. Экран вызывает `AirRepository.loadAir()`.
2. Если есть интернет, `ApiClient` делает запрос, а ответ сохраняется в `CacheStorage`.
3. Если интернета нет или сервер не ответил, берётся кэш.
4. Экран получает `UiState`: `Success`, `Empty` или `Error`. Загрузку он показывает сам, пока идёт запрос.

Запросы выполняются в `Dispatchers.IO`. Новая загрузка на экране отменяет предыдущую, чтобы старый ответ не заменил новый.

## Внешние API

| Что | Адрес |
|---|---|
| Качество воздуха | `https://air-quality-api.open-meteo.com/v1/air-quality` |
| Поиск мест | `https://geocoding-api.open-meteo.com/v1/search` |

Параметры запросов описаны в `network/OpenMeteoApi.kt`. Таймауты: 10 секунд на соединение, 15 на чтение.

## Что хранится на телефоне

Всё лежит в SharedPreferences.

| Файл настроек | Класс | Что внутри |
|---|---|---|
| `places_prefs` | `PlacesStorage` | список мест и выбранное место |
| `air_cache` | `CacheStorage` | последний ответ API для каждого места |
| `user_prefs` | `UserPrefs` | профиль здоровья, гостевой режим, ИИ-советы |

Ключ места строится из координат с тремя знаками после точки.

## ИИ

- `AiAdvisor` собирает данные в один запрос и получает совет.
- `AirAgent` даёт модели три функции: `getCurrentAir`, `getForecast`, `findBestTime`. Модель сама выбирает, что вызвать, не больше 5 раундов на вопрос.
- `AgentViewModel` хранит переписку.
- Модель задаётся в `AiConfig.MODEL_NAME`.

Чтобы добавить агенту новую функцию:

1. Опишите её через `FunctionDeclaration` в `AirAgent`.
2. Добавьте в список `tools` в `startChat()`.
3. Добавьте ветку с этим именем в `executeTool()`.

## Firebase

Проект Firebase уже подключён файлом `app/google-services.json`.

Чтобы подключить свой:

1. Создайте проект на <https://console.firebase.google.com> и добавьте Android-приложение `kg.tazaaba.app`.
2. Замените `app/google-services.json`.
3. Включите Authentication → Email/Password.
4. Включите AI Logic → Gemini Developer API.

## App Check

С 21 января 2027 года Firebase требует App Check для AI Logic.

**Отладочная сборка** использует отладочный токен. У каждого устройства он свой.

1. Запустите приложение и задайте вопрос ИИ.
2. В Logcat найдите по фильтру `DebugAppCheckProvider` строку `Enter this debug secret into the allow list`.
3. В консоли Firebase откройте App Check → Apps → меню приложения → Manage debug tokens и добавьте токен.

Токен не коммитьте и никому не отправляйте. После переустановки приложения он меняется.

**Релизная сборка** использует Play Integrity. В консоли она пока не настроена, ключ подписи для релиза в проекте тоже не настроен.

## Проверка

Автоматических тестов в проекте нет. После изменений пройдите вручную:

- вход, регистрация и гостевой режим;
- смена места, поиск, удаление и сортировка;
- прогноз и лучшее время;
- режим полёта с кэшем и без него;
- ИИ-совет и вопрос агенту, поворот экрана в чате.

Запросы и коды ответов видны в Logcat (OkHttp).

## Частые проблемы при сборке

| Ошибка | Что сделать |
|---|---|
| Сообщение о non-ASCII path | Перенесите проект в папку без русских букв |
| `Unable to establish loopback connection` | Бывает, если имя пользователя Windows написано русскими буквами. Задайте `TEMP` и `TMP` на папку без русских букв и переменную `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=<эта папка>` |
| ИИ отвечает ошибкой 404 | Замените `MODEL_NAME` на актуальную модель из документации Firebase AI Logic |
| ИИ отвечает ошибкой App Check | Зарегистрируйте токен устройства |
