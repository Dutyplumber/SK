package com.sc.app

import com.sc.app.data.RecipeCsv
import com.sc.app.data.mergeRecipes
import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.TRASH_TTL_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Корзина: удаление — это пометка в самом рецепте (колонка «Удалён» в CSV),
 * а не перенос в другой файл. Пометка переживает encode/decode, импорт
 * удалённое не воскрешает.
 */
class TrashModelTest {

    private val recipe = Recipe(
        id = "a1",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(Ingredient("Мука", 250.0, "г")),
        description = "Жарить.",
    )

    @Test
    fun deleted_mark_survives_round_trip() {
        val deleted = recipe.copy(deletedAt = 1234567890L)

        val restored = RecipeCsv.decode(RecipeCsv.encode(listOf(deleted))).single()

        assertTrue(restored.isDeleted)
        assertEquals(1234567890L, restored.deletedAt)
    }

    @Test
    fun a_live_recipe_has_empty_deleted_cell() {
        val text = RecipeCsv.encode(listOf(recipe))
        val row = text.removePrefix("\uFEFF").split("\r\n")[1]

        assertTrue(row.endsWith(","))
        assertFalse(RecipeCsv.decode(text).single().isDeleted)
    }

    @Test
    fun import_does_not_resurrect_a_deleted_recipe() {
        val deleted = recipe.copy(deletedAt = 999L)
        val incoming = recipe.copy(description = "Новое описание из файла.")

        val result = mergeRecipes(current = listOf(deleted), incoming = listOf(incoming))

        assertEquals(0, result.changed)
        assertTrue(result.recipes.single().isDeleted)
        assertEquals("Жарить.", result.recipes.single().description)
    }

    @Test
    fun trash_ttl_is_a_month() {
        assertEquals(30L * 24 * 60 * 60 * 1000, TRASH_TTL_MILLIS)
    }
}
