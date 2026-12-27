package com.sc.app

import com.sc.app.data.mergeRecipes
import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Авторская база может прийти с помеченными удалёнными рецептами (автор убрал
 * их у себя). Такие рецепты в базу пользователя не попадают — ни живыми, ни
 * в корзину.
 */
class AuthorDeletedMergeTest {

    private fun recipe(id: String, title: String, deletedAt: Long = 0L) = Recipe(
        id = id,
        title = title,
        category = "Второе",
        ingredients = listOf(Ingredient("Мука", 250.0, "г")),
        description = "Жарить.",
        author = true,
        deletedAt = deletedAt,
    )

    @Test
    fun deleted_in_file_is_not_added_to_the_user_base() {
        val result = mergeRecipes(
            current = emptyList(),
            incoming = listOf(recipe("a1", "Блины"), recipe("a2", "Оладьи", deletedAt = 999L)),
        )

        assertEquals(1, result.added)
        assertEquals(1, result.recipes.size)
        assertEquals("a1", result.recipes.single().id)
        assertEquals(1, result.skipped)
        assertTrue(result.addedIds == listOf("a1"))
    }

    @Test
    fun deleted_in_file_does_not_touch_a_live_local_recipe() {
        val local = recipe("a1", "Блины").copy(author = false)
        val incoming = recipe("a1", "Блины").copy(deletedAt = 999L)

        val result = mergeRecipes(current = listOf(local), incoming = listOf(incoming))

        assertEquals(0, result.changed)
        assertFalse(result.recipes.single().isDeleted)
        assertEquals(0, result.skipped)
    }

    @Test
    fun deleted_in_file_does_not_restore_a_local_deleted_recipe() {
        val local = recipe("a1", "Блины").copy(deletedAt = 111L)
        val incoming = recipe("a1", "Блины").copy(description = "Другое.")

        val result = mergeRecipes(current = listOf(local), incoming = listOf(incoming))

        assertEquals(0, result.changed)
        assertTrue(result.recipes.single().isDeleted)
        assertEquals("Жарить.", result.recipes.single().description)
    }
}
