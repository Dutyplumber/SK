package com.sc.app

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.IngredientDraft
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Черновик редактора — мост между хранимым [Recipe] и сырыми строками,
 * с которыми работает форма. Правка рецепта заполняет форму через
 * [RecipeDraft.from] и пишет обратно через [RecipeDraft.toRecipe] — этот
 * round-trip должен быть без потерь, иначе открытие рецепта на правку молча
 * меняло бы его.
 */
class RecipeDraftTest {

    private val recipe = Recipe(
        id = "abc123def456",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(
            Ingredient("Мука", 250.0, "г"),
            Ingredient("Молоко", 12.5, "мл"),
            Ingredient("Яйцо", 2.0, "шт"),
        ),
        description = "Смешать и жарить.",
    )

    @Test
    fun draft_is_filled_from_a_recipe() {
        val draft = RecipeDraft.from(recipe)

        assertEquals("Блины", draft.title)
        assertEquals("Завтраки", draft.category)
        assertEquals("Смешать и жарить.", draft.description)
        assertEquals(
            listOf("Мука" to "250", "Молоко" to "12.5", "Яйцо" to "2"),
            draft.ingredients.map { it.name to it.amount },
        )
        assertEquals(listOf("г", "мл", "шт"), draft.ingredients.map { it.unit })
    }

    @Test
    fun round_trip_gives_back_the_same_recipe() {
        val rebuilt = RecipeDraft.from(recipe).toRecipe()

        assertEquals(recipe, rebuilt)
    }

    @Test
    fun a_filled_draft_is_already_editable_and_savable() {
        val draft = RecipeDraft.from(recipe)

        assertTrue(draft.canSave)
        // Форма не нетронутая: ответить «нет, изменений не было» на «Отменить»
        // значило бы потерять заполненную форму.
        assertFalse(draft.isPristine)
    }

    @Test
    fun removing_an_ingredient_makes_the_recipe_different() {
        val draft = RecipeDraft.from(recipe)
            .copy(ingredients = RecipeDraft.from(recipe).ingredients.dropLast(1))

        assertEquals(listOf("Мука", "Молоко"), draft.toRecipe()?.ingredients?.map { it.name })
    }

    @Test
    fun an_empty_draft_is_not_savable() {
        assertNull(RecipeDraft().toRecipe())
        assertTrue(RecipeDraft().isPristine)
    }

    @Test
    fun a_recipe_without_description_can_be_saved() {
        // Описание необязательно: рецепт с названием, категорией и одним
        // ингредиентом сохраняется и с пустым описанием.
        val draft = RecipeDraft(
            title = "Блины",
            category = "Завтраки",
            ingredients = listOf(
                IngredientDraft(name = "Мука", amount = "250", unit = "г"),
            ),
        )

        assertTrue(draft.canSave)
        val saved = draft.toRecipe()
        assertEquals("Блины", saved?.title)
        assertEquals("", saved?.description)
    }

    @Test
    fun without_title_or_category_or_ingredient_it_is_not_savable() {
        val full = RecipeDraft(
            title = "Блины",
            category = "Завтраки",
            ingredients = listOf(
                IngredientDraft(name = "Мука", amount = "250", unit = "г"),
            ),
        )

        assertNull(full.copy(title = " ").toRecipe())
        assertNull(full.copy(category = null).toRecipe())
        assertNull(full.copy(ingredients = emptyList()).toRecipe())
        assertNull(
            full.copy(ingredients = listOf(IngredientDraft(name = "", amount = "", unit = "г")))
                .toRecipe(),
        )
    }

    @Test
    fun copy_of_a_recipe_adds_the_suffix_to_its_title() {
        val copy = RecipeDraft.copyOf(recipe)

        assertEquals("Блины (копия)", copy.title)
        assertEquals("Завтраки", copy.category)
        assertEquals("Смешать и жарить.", copy.description)
        assertEquals(recipe.ingredients.size, copy.ingredients.size)
    }

    @Test
    fun a_copy_is_a_different_recipe_than_the_original() {
        // Копия должна быть новой: её сохранение добавляет второй рецепт,
        // а не перезаписывает оригинал. id у копии нет — его выдаст репозиторий.
        val copy = RecipeDraft.copyOf(recipe).toRecipe()

        assertEquals("Блины (копия)", copy?.title)
        assertEquals("", copy?.id)
        assertFalse(copy?.id == recipe.id)
    }

    @Test
    fun copy_of_an_author_recipe_loses_the_author_mark() {
        // Копия — всегда пользовательский рецепт: её можно править.
        val copy = RecipeDraft.copyOf(recipe.copy(author = true))

        assertFalse(copy.author)
        assertEquals("Блины (копия)", copy.title)
    }

    @Test
    fun copy_strips_the_author_suffix_from_the_title() {
        // Если в названии всё же оказался суффикс (пусть и не должно), копия
        // не должна его тащить: иначе её не сохранить.
        val copy = RecipeDraft.copyOf(recipe.copy(title = "Блины (asm)"))

        assertEquals("Блины (копия)", copy.title)
    }

    @Test
    fun a_title_with_the_author_suffix_cannot_be_saved() {
        // Запрещённая пометка в названии — форма не готова к сохранению.
        val draft = RecipeDraft.from(recipe).copy(title = "Блины (asm)")

        assertTrue(draft.hasAuthorSuffix)
        assertFalse(draft.canSave)
        assertNull(draft.toRecipe())
    }

    @Test
    fun the_author_suffix_is_caught_in_any_case() {
        // Любой регистр: (asm), (ASM), (Asm).
        listOf("(asm)", "(ASM)", "(Asm)").forEach { suffix ->
            val draft = RecipeDraft.from(recipe).copy(title = "Блины $suffix")
            assertTrue("не поймали $suffix", draft.hasAuthorSuffix)
            assertNull(draft.toRecipe())
        }
    }

    @Test
    fun the_author_suffix_is_caught_even_with_cyrillic_lookalikes() {
        // Кириллические двойники латинских a, s, m выглядят так же,
        // как авторская пометка, — ловятся тоже.
        listOf("(асм)", "(АСМ)", "(аСм)", "(аsм)").forEach { suffix ->
            val draft = RecipeDraft.from(recipe).copy(title = "Блины $suffix")
            assertTrue("не поймали $suffix", draft.hasAuthorSuffix)
            assertNull(draft.toRecipe())
        }
    }

    @Test
    fun the_author_suffix_is_only_the_one_in_parentheses() {
        // Простое слово «asm» в названии — не пометка, сохранять можно.
        val draft = RecipeDraft.from(recipe).copy(title = "Блины как у asm")

        assertFalse(draft.hasAuthorSuffix)
        assertTrue(draft.canSave)
    }

    @Test
    fun editing_a_recipe_keeps_its_id_and_author_mark() {
        // Переименование — всё равно тот же рецепт: id и метка автора
        // остаются прежними.
        val authorRecipe = recipe.copy(author = true)
        val draft = RecipeDraft.from(authorRecipe).copy(title = "Оладьи")

        val rebuilt = draft.toRecipe()

        assertEquals("abc123def456", rebuilt?.id)
        assertEquals("Оладьи", rebuilt?.title)
        assertTrue(rebuilt?.author == true)
    }
}
