package com.sc.app

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.canModify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Кто какие рецепты правит.
 *
 * Правило одно ([canModify]) и им пользуются двое: экран (показывать ли
 * карандаш и корзину) и репозиторий (разрешать ли запись). Здесь оно
 * зафиксировано отдельно, чтобы не разъехалось.
 */
class RecipePermissionTest {

    private val userRecipe = Recipe(
        id = "user-1",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(Ingredient("Молоко", 500.0, "мл")),
        description = "Смешать.",
        author = false,
    )

    private val authorRecipe = userRecipe.copy(id = "author-1", author = true)

    @Test
    fun a_user_recipe_can_be_modified_always() {
        assertTrue(userRecipe.canModify(authorMode = false))
        assertTrue(userRecipe.canModify(authorMode = true))
    }

    @Test
    fun an_author_recipe_cannot_be_modified_in_user_mode() {
        // Обычный пользователь авторский рецепт не трогает — только копирует.
        assertFalse(authorRecipe.canModify(authorMode = false))
    }

    @Test
    fun an_author_recipe_can_be_modified_in_author_mode() {
        // Ввёл пароль — ты автор, и свои рецепты правишь.
        assertTrue(authorRecipe.canModify(authorMode = true))
    }
}
