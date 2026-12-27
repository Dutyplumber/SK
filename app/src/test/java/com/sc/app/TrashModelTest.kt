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
    fun import_restores_a_deleted_recipe_from_the_backup() {
        // Бэкап — это наша база на момент выгрузки. Если в нём рецепт живой,
        // а у нас он лежит в корзине, файл сильнее удаления: рецепт
        // возвращается в базу. Иначе из бэкапа нельзя было бы восстановить
        // рецепт, который в нём ещё есть.
        val deleted = recipe.copy(deletedAt = 999L)
        val incoming = recipe.copy(description = "Новое описание из файла.")

        val result = mergeRecipes(current = listOf(deleted), incoming = listOf(incoming))

        assertEquals(1, result.added)
        assertFalse(result.recipes.single().isDeleted)
        assertEquals("Новое описание из файла.", result.recipes.single().description)
    }

    @Test
    fun trash_ttl_is_a_month() {
        assertEquals(30L * 24 * 60 * 60 * 1000, TRASH_TTL_MILLIS)
    }
}
