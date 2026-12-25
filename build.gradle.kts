// Корневой build-файл: общие настройки для всех подпроектов/модулей.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}