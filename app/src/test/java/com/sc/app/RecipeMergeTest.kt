package com.sc.app

import com.sc.app.data.mergeRecipes
import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Импорт объединяет, а не заменяет: правила для рецепта, который добавлен,
 * изменён, сохранён как есть или отсутствует в файле.
 */
class RecipeMergeTest {

    private val blini = Recipe(
        id = "user-blini",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(Ingredient("Молоко", 500.0, "мл")),
        description = "Смешать.",
    )

    private val borsh = Recipe(
        id = "user-borsh",
        title = "Борщ",
        category = "Первое",
        ingredients = listOf(Ingredient("Свёкла", 2.0, "шт")),
        description = "Варить.",
    )

    @Test
    fun new_recipe_is_added() {
        val result = mergeRecipes(current = listOf(blini), incoming = listOf(borsh))

        assertEquals(1, result.added)
        assertEquals(0, result.changed)
        assertEquals(0, result.unchanged)
        assertEquals(listOf("Блины", "Борщ"), result.recipes.map(Recipe::title))
    }

    @Test
    fun changed_recipe_is_updated_from_the_file() {
        val updated = blini.copy(
            category = "Завтраки",
            description = "Новое описание.",
            ingredients = listOf(Ingredient("Молоко", 750.0, "мл")),
        )

        val result = mergeRecipes(current = listOf(blini), incoming = listOf(updated))

        assertEquals(0, result.added)
        assertEquals(1, result.changed)
        assertEquals(listOf(updated), result.recipes)
    }

    @Test
    fun identical_recipe_is_reported_as_unchanged() {
        val result = mergeRecipes(current = listOf(blini), incoming = listOf(blini))

        assertEquals(0, result.added)
        assertEquals(0, result.changed)
        assertEquals(1, result.unchanged)
        assertEquals(listOf(blini), result.recipes)
    }

    @Test
    fun recipe_missing_from_the_file_is_kept() {
        // В файле только Борщ — Блины должны уцелеть.
        val result = mergeRecipes(current = listOf(blini, borsh), incoming = listOf(borsh))

        assertEquals(2, result.recipes.size)
        assertTrue(result.recipes.any { it.title == "Блины" })
        assertEquals(0, result.added)
        assertEquals(0, result.changed)
        assertEquals(1, result.unchanged)
    }

    @Test
    fun base_order_is_preserved_and_new_recipes_go_last() {
        val result = mergeRecipes(
            current = listOf(blini, borsh),
            incoming = listOf(
                borsh,
                blini,
                Recipe(
                    id = "Салат",
                    title = "Салат",
                    category = "Салаты и закуски",
                    ingredients = listOf(Ingredient("Огурец", 1.0, "шт")),
                    description = "Нарезать.",
                ),
            ),
        )

        assertEquals(listOf("Блины", "Борщ", "Салат"), result.recipes.map { it.title })
        assertEquals(1, result.added)
    }

    @Test
    fun added_ids_name_only_the_new_recipes() {
        // По addedIds выдача вешает метку «новый»: туда попадают только
        // действительно новые рецепты, а не изменённые и не совпавшие.
        val changedBlini = blini.copy(description = "Другое описание.")

        val result = mergeRecipes(
            current = listOf(blini),
            incoming = listOf(changedBlini, borsh),
        )

        assertEquals(listOf("user-borsh"), result.addedIds)
        assertEquals(1, result.added)
        assertEquals(1, result.changed)
    }

    @Test
    fun added_ids_are_empty_when_nothing_is_new() {
        val result = mergeRecipes(current = listOf(blini), incoming = listOf(blini))

        assertTrue(result.addedIds.isEmpty())
        assertTrue(result.changedIds.isEmpty())
    }

    @Test
    fun changed_ids_name_the_rewritten_recipes() {
        // Изменённым (а не новым) — метка «изменён»: по changedIds видно,
        // кого именно переписала авторская база.
        val changedBlini = blini.copy(description = "Новое описание.")
        val changedBorsh = borsh.copy(description = "Тоже новое.")
        val newSalad = Recipe(
            id = "new-salad",
            title = "Салат",
            category = "Салаты и закуски",
            ingredients = listOf(Ingredient("Огурец", 1.0, "шт")),
            description = "Нарезать.",
        )

        val result = mergeRecipes(
            current = listOf(blini, borsh),
            incoming = listOf(changedBlini, changedBorsh, newSalad),
        )

        assertEquals(listOf("user-blini", "user-borsh"), result.changedIds)
        assertEquals(listOf("new-salad"), result.addedIds)
    }

    @Test
    fun empty_file_leaves_the_base_untouched() {
        val result = mergeRecipes(current = listOf(blini, borsh), incoming = emptyList())

        assertEquals(listOf(blini, borsh), result.recipes)
        assertEquals(0, result.added)
        assertEquals(0, result.changed)
        assertEquals(0, result.unchanged)
    }

    @Test
    fun the_same_title_with_a_different_id_is_a_different_recipe() {
        // В пользовательской базе свои «Блины», а из файла пришли авторские
        // «Блины» с другим id. Это два рецепта: ничто не должно затереться,
        // и оба должны остаться в базе.
        val authorBlini = blini.copy(id = "author-blini", author = true)

        val result = mergeRecipes(current = listOf(blini), incoming = listOf(authorBlini))

        assertEquals(1, result.added)
        assertEquals(0, result.changed)
        assertEquals(listOf("user-blini", "author-blini"), result.recipes.map { it.id })
        assertEquals(listOf("Блины", "Блины"), result.recipes.map { it.title })
    }

    @Test
    fun the_author_mark_survives_the_merge() {
        val authorBorsh = borsh.copy(author = true)

        val result = mergeRecipes(current = emptyList(), incoming = listOf(authorBorsh))

        assertTrue(result.recipes.single().author)
    }
}
