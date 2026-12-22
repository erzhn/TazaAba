// Корневой build-файл: только объявляем плагины, подключаются они в app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
    // Новая версия Kotlin нужна для свежих библиотек Firebase
    // (AGP 9 по умолчанию встраивает Kotlin 2.2, а Firebase BoM 35 собран Kotlin 2.4)
    alias(libs.plugins.kotlin.android) apply false
}
