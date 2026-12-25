package com.sc.app.ui.screens

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Navigation 3 keys.
 *
 * Every key implements [NavKey] and is `@Serializable`, which is what
 * `rememberNavBackStack` needs to survive configuration changes and process
 * death. Keys are `data object` for screens without arguments and
 * `data class` for screens that take parameters — the parameters become part
 * of the key and are restored automatically.
 */
@Serializable
data object RecipeBaseKey : NavKey

/** «Старт» — the landing screen with the logo and the three big buttons. */
@Serializable
data object StartKey : NavKey

/** «Опции» — app settings, currently the text size control. */
@Serializable
data object OptionsKey : NavKey

/**
 * «Редактор» — создание нового рецепта. Пока без аргументов: пустой экран
 * открывается и из меню, и с базы рецептов.
 */
@Serializable
data object RecipeEditorKey : NavKey

/**
 * «Рецепт» — the detail screen of one recipe. The id is the recipe's title, the
 * same key the CSV codec uses, so the entry can be restored after process death
 * without a lookup table.
 */
@Serializable
data class RecipeDetailKey(val recipeId: String) : NavKey
