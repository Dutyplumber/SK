package com.sc.app.ui.model

import androidx.compose.runtime.Immutable

/**
 * Одна строка ингредиента в форме редактора: всё, что пользователь набрал, —
 * ещё сырые строки, а не готовый [Ingredient].
 *
 * [amount] хранится текстом, потому что в поле ввода важны промежуточные
 * состояния («5,» — это ещё не число), [unit] — выбранный чип.
 */
@Immutable
data class IngredientDraft(
    val name: String = "",
    val amount: String = "",
    val unit: String = RecipeUnits.first(),
)

/**
 * Состояние формы «Новый рецепт».
 *
 * [category] — null, пока пользователь не выбрал категорию: чип категории не
 * подсвечен, а «Сохранить» отключена.
 *
 * [ingredients] — хотя бы одна строка: с пустого списка некуда набирать, а
 * добавленная строка остаётся в списке до явного удаления.
 *
 * Сохранить можно, только когда **всё** заполнено: название, категория,
 * описание и каждая строка ингредиента (имя + положительная граммовка).
 */
@Immutable
data class RecipeDraft(
    val title: String = "",
    val category: String? = null,
    val ingredients: List<IngredientDraft> = listOf(IngredientDraft()),
    val description: String = "",
) {
    /**
     * Рецепт, готовый к записи в базу. Пустые или недозаполненные строки —
     * это незаполненная форма: `null` (и «Сохранить» остаётся неактивной),
     * а не «пропустить строку».
     */
    fun toRecipe(): Recipe? {
        val title = title.trim()
        if (title.isEmpty()) return null
        val category = category ?: return null
        if (description.isBlank()) return null
        if (ingredients.isEmpty()) return null
        val parsed = ingredients.map { draft ->
            val name = draft.name.trim()
            val amount = draft.amount.replace(',', '.').toDoubleOrNull()
            if (name.isEmpty() || amount == null || amount <= 0.0) return null
            Ingredient(name = name, amount = amount, unit = draft.unit)
        }
        return Recipe(
            id = title,
            title = title,
            category = category,
            ingredients = parsed,
            description = description.trim(),
        )
    }

    /** «Сохранить» активна, только когда рецепт целиком заполнен. */
    val canSave: Boolean get() = toRecipe() != null

    /** Ничего не тронуто: «Отменить» тогда просто уходит, без вопроса. */
    val isPristine: Boolean
        get() = title.isBlank() &&
            category == null &&
            description.isBlank() &&
            ingredients.size == 1 &&
            ingredients.first() == IngredientDraft()
}
