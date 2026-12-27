package com.sc.app

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.shareText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Текст рецепта для «Поделиться»: название, ингредиенты строками с количеством
 * и описание внизу (если оно есть). Текст читается человеком в мессенджере,
 * поэтому проверяем именно то, что он увидит.
 */
class RecipeShareTest {

    private val recipe = Recipe(
        id = "abc123",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(
            Ingredient("Молоко", 500.0, "мл"),
            Ingredient("Мука", 250.0, "г"),
            Ingredient("Яйцо", 2.0, "шт"),
        ),
        description = "Смешать и жарить.",
    )

    @Test
    fun share_text_has_title_ingredients_and_description() {
        val text = recipe.shareText()

        val expected = listOf(
            "Блины",
            "",
            "Ингредиенты:",
            "• Молоко — 500 мл",
            "• Мука — 250 г",
            "• Яйцо — 2 шт",
            "",
            "Смешать и жарить.",
        ).joinToString("\n")

        assertEquals(expected, text)
    }

    @Test
    fun share_text_shows_author_mark_in_title() {
        val authorRecipe = recipe.copy(author = true)

        assertTrue(authorRecipe.shareText().startsWith("Блины (asm)\n"))
    }

    @Test
    fun share_text_rounds_pieces_and_uses_decimal_comma() {
        val draft = recipe.copy(
            ingredients = listOf(
                Ingredient("Сахар", 1.5, "г"),
                Ingredient("Яйцо", 2.6, "шт"),
            ),
        )

        val text = draft.shareText()

        assertTrue(text.contains("Сахар — 1,5 г"))
        assertTrue(text.contains("Яйцо — 3 шт"))
    }

    @Test
    fun share_text_without_description_has_no_trailing_blank_line() {
        val text = recipe.copy(description = "  ").shareText()

        assertFalse(text.endsWith("\n"))
        assertFalse(text.contains("Смешать"))
    }
}
