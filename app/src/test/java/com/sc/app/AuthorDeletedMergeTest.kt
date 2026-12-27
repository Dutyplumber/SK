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
    fun deleted_in_file_goes_to_the_user_trash() {
        // Рецепт из файла с пометкой «Удалён» не отбрасывается: он кладётся
        // в корзину пользователя — с той датой, что в файле. Человек видит,
        // что рецепт был, и сам решает, вернуть ли; а истёкший срок дочистит
        // обычная чистка корзины при запуске.
        val result = mergeRecipes(
            current = emptyList(),
            incoming = listOf(recipe("a1", "Блины"), recipe("a2", "Оладьи", deletedAt = 999L)),
        )

        assertEquals(2, result.recipes.size)
        val blini = result.recipes.first { it.id == "a1" }
        assertFalse(blini.isDeleted)
        val oladi = result.recipes.first { it.id == "a2" }
        assertTrue(oladi.isDeleted)
        assertEquals(999L, oladi.deletedAt)
        // Удалённый из файла — не новинка: метки «новый» ему не нужно.
        assertEquals(1, result.added)
        assertEquals(listOf("a1"), result.addedIds)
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
    fun live_recipe_in_file_restores_a_local_deleted_recipe() {
        // Бэкап (и авторская база) сильнее удаления: рецепт в файле живой,
        // а у пользователя в корзине — значит рецепт возвращается в базу.
        val local = recipe("a1", "Блины").copy(deletedAt = 111L)
        val incoming = recipe("a1", "Блины").copy(description = "Другое.")

        val result = mergeRecipes(current = listOf(local), incoming = listOf(incoming))

        assertEquals("Другое.", result.recipes.single().description)
        assertFalse(result.recipes.single().isDeleted)
        assertEquals(1, result.added)
    }

    @Test
    fun author_deleted_recipe_disappears_from_the_user_base() {
        // Автор убрал рецепт (в файле «Удалён») — у пользователя его тоже
        // больше нет: авторская база сильнее устройства.
        val local = recipe("a1", "Блины")
        val incoming = recipe("a1", "Блины").copy(deletedAt = 999L)

        val result = mergeRecipes(current = listOf(local), incoming = listOf(incoming))

        assertTrue(result.recipes.isEmpty())
        assertEquals(1, result.removed)
        assertEquals(0, result.unchanged)
    }

    @Test
    fun author_recipe_missing_from_the_file_disappears_from_the_user_base() {
        // Рецепт был авторский, а в свежей базе его нет вовсе (автор убрал
        // его не пометкой, а самой строкой) — тоже пропадает.
        val local = recipe("a1", "Блины")
        val other = recipe("a2", "Оладьи")

        val result = mergeRecipes(current = listOf(local, other), incoming = listOf(other))

        assertEquals(listOf("a2"), result.recipes.map { it.id })
        assertEquals(1, result.removed)
        assertEquals(1, result.unchanged)
    }

    @Test
    fun own_recipe_missing_from_the_file_lingers() {
        // Свой рецепт пользователя файл не трогает: даже если его нет в
        // файле, он остаётся в базе.
        val own = recipe("a1", "Блины").copy(author = false)

        val result = mergeRecipes(current = listOf(own), incoming = emptyList())

        assertEquals(listOf("a1"), result.recipes.map { it.id })
        assertEquals(0, result.removed)
    }

    @Test
    fun own_recipe_is_not_touched_by_the_deleted_mark() {
        // Файл не может удалить СВОЙ рецепт пользователя, даже если по
        // какому-то совпадению id там стоит «Удалён» В базе автора
        // таких совпадений быть не должно, но правило — одно.
        val own = recipe("a1", "Блины").copy(author = false)
        val incoming = recipe("a1", "Блины").copy(deletedAt = 999L)

        val result = mergeRecipes(current = listOf(own), incoming = listOf(incoming))

        assertEquals(listOf("a1"), result.recipes.map { it.id })
        assertEquals(0, result.removed)
    }
}
