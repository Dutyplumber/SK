package com.sk.app.ui.screens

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

/** «Опции» — app settings, currently the text size control. */
@Serializable
data object OptionsKey : NavKey

/**
 * Route key for a future recipe detail screen: the id is part of the key, so
 * the back stack entry is saved and restored with it.
 */
@Serializable
data class RecipeDetailKey(val recipeId: Int) : NavKey
