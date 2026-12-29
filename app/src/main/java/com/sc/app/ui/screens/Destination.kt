package com.sc.app.ui.screens

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Ключи навигации Navigation 3.
 *
 * Каждый ключ реализует [NavKey] и помечен `@Serializable` — именно это нужно
 * `rememberNavBackStack`, чтобы пережить смену конфигурации и смерть процесса.
 * Для экранов без аргументов ключи — `data object`, для экранов с параметрами —
 * `data class`: параметры становятся частью ключа и восстанавливаются сами.
 */
@Serializable
data object RecipeBaseKey : NavKey

/** «Старт» — экран входа с логотипом и тремя большими кнопками. */
@Serializable
data object StartKey : NavKey

/** «Опции» — настройки приложения, сейчас это управление размером текста. */
@Serializable
data object OptionsKey : NavKey

/**
 * «Редактор» — форма рецепта. Три режима:
 *
 *  - [recipeId] = null, [copyOf] = null — новый рецепт, пустая форма;
 *  - [recipeId] — правка существующего, форма заполнена его данными, а
 *    сохранение обновляет именно его;
 *  - [copyOf] — копия: форма заполнена рецептом, но это **новый** рецепт
 *    (к имени дописывается «(копия)», сохраняется через add).
 *
 * Параметры кладутся в ключ, а не в отдельное состояние, чтобы редактор
 * пережил пересоздание процесса: id — это название рецепта, тот же ключ, что
 * использует CSV-кодек.
 */
@Serializable
data class RecipeEditorKey(
    val recipeId: String? = null,
    val copyOf: String? = null,
) : NavKey

/** «Корзина» — список удалённых рецептов с возможностью вернуть рецепт.
 * Фильтров и поиска нет: это просто список.
 */
@Serializable
data object TrashKey : NavKey

/**
 * «База продуктов» — пробный экран: поиск по встроенной базе КБЖУ
 * (`assets/products.db`).
 */
@Serializable
data object ProductsKey : NavKey

/** «Продукт» — карточка одного продукта из базы КБЖУ (КБЖУ на 100 г). */
@Serializable
data class ProductDetailKey(val productId: Long) : NavKey

/**
 * «Рецепт» — экран одного рецепта. id — это название рецепта, тот же ключ,
 * которым пользуется CSV-кодек, поэтому запись восстанавливается после смерти
 * процесса без таблицы соответствий.
 */
@Serializable
data class RecipeDetailKey(val recipeId: String) : NavKey
