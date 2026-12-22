plugins {
    alias(libs.plugins.android.application)
    // Плагин читает файл google-services.json и подключает проект Firebase
    alias(libs.plugins.google.services)
}

android {
    namespace = "kg.tazaaba.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "kg.tazaaba.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // Базовые библиотеки Android (как в лабораторных)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefresh)

    // Корутины: сетевые запросы выполняются в фоне, а не в главном потоке
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // Retrofit + Gson: запросы к Open-Meteo и разбор JSON в Kotlin-классы
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    // Firebase: BoM сам подбирает совместимые версии библиотек
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)   // регистрация и вход
    implementation(libs.firebase.ai)     // Gemini через Firebase AI Logic
    // App Check: защита ИИ от чужих приложений
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.kotlinx.serialization.json) // JsonObject для ИИ-агента
}
