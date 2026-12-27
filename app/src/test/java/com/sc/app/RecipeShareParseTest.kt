package com.sc.app

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.parseSharedRecipe
import com.sc.app.ui.model.shareText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Разбор текста рецепта, полученного из мессенджера: то, что отдал [shareText],
 * должно разбираться обратно в черновик, а небольшие правки (лишние пробелы,
 * другой вид тире) не должны ломать разбор.
 */
class RecipeShareParseTest {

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
    fun round_trip_share_text_gives_back_the_same_draft() {
        val draft = parseSharedRecipe(recipe.shareText())

        assertEquals("Блины", draft.title)
        assertEquals(
            listOf("Молоко" to "500", "Мука" to "250", "Яйцо" to "2"),
            draft.ingredients.map { it.name to it.amount },
        )
        assertEquals(listOf("мл", "г", "шт"), draft.ingredients.map { it.unit })
        assertEquals("Смешать и жарить.", draft.description)
        // Категории в тексте нет — её должен выбрать человек.
        assertNull(draft.category)
    }

    @Test
    fun parse_keeps_author_mark_in_title() {
        val draft = parseSharedRecipe(recipe.copy(author = true).shareText())

        assertEquals("Блины (asm)", draft.title)
        // То же, что вставил человек: редактор попросит пометку убрать.
        assertTrue(draft.hasAuthorSuffix)
    }

    @Test
    fun parse_without_description_leaves_description_empty() {
        val draft = parseSharedRecipe(recipe.copy(description = "").shareText())

        assertEquals("", draft.description)
        assertEquals(3, draft.ingredients.size)
    }

    @Test
    fun parse_tolerates_plain_dashes_and_extra_spaces() {
        val text = "Оладьи\n\nИнгредиенты:\n" +
            "- Кефир - 500 мл\n" +
            "  Сахар – 2  г \n\n" +
            "Жарить на масле."

        val draft = parseSharedRecipe(text)

        assertEquals("Оладьи", draft.title)
        assertEquals(listOf("Кефир", "Сахар"), draft.ingredients.map { it.name })
        assertEquals(listOf("500", "2"), draft.ingredients.map { it.amount })
        assertEquals("Жарить на масле.", draft.description)
    }

    @Test
    fun parse_unknown_unit_falls_back_to_default() {
        val draft = parseSharedRecipe("Блины\n\nИнгредиенты:\n• Мука — 250 щепоток")

        assertEquals("Мука", draft.ingredients.single().name)
        assertEquals("250", draft.ingredients.single().amount)
        assertEquals("г", draft.ingredients.single().unit)
    }

    @Test
    fun parse_garbage_gives_at_least_a_title_line() {
        val draft = parseSharedRecipe("Просто текст")

        assertEquals("Просто текст", draft.title)
        // Строка ингредиента всегда одна — пустая, как в новой форме.
        assertEquals(1, draft.ingredients.size)
        assertEquals("", draft.ingredients.single().name)
    }
}
