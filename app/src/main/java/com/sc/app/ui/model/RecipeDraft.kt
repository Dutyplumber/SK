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

    companion object {
        /**
         * Форма, заполненная существующим рецептом — вход редактора в режиме
         * правки. Обратное к [toRecipe]: граммовка становится строкой поля,
         * приведённой [roundToOneDecimal] (те же одна цифра после запятой,
         * что и у пересчёта на «Рецепте»).
         */
        fun from(recipe: Recipe): RecipeDraft = RecipeDraft(
            title = recipe.title,
            category = recipe.category,
            ingredients = recipe.ingredients.map { ingredient ->
                IngredientDraft(
                    name = ingredient.name,
                    amount = formatDraftAmount(ingredient.amount),
                    unit = ingredient.unit,
                )
            },
            description = recipe.description,
        )

        /**
         * Копия рецепта: та же форма, но к названию дописано «(копия)» —
         * пользователь сохраняет похожий рецепт, а не правит исходный.
         *
         * Суффикс именно такой, как просил пользователь: «Название (копия)».
         * Если и такое имя в базе занято — сохранить не даст обычная
         * проверка уникальности (`add` → [RecipeDraft] форма покажет
         * «Такое название уже есть»).
         */
        fun copyOf(recipe: Recipe): RecipeDraft =
            from(recipe).copy(title = "${recipe.title}$COPY_SUFFIX")
    }
}

/** Суффикс к имени рецепта-копии: «Блины» → «Блины (копия)». */
private const val COPY_SUFFIX = " (копия)"

/**
 * Граммовка для поля редактора: целое — без дробной части («250»), дробное —
 * с одним знаком после запятой («12.5»). Значение приходит из CSV-базы
 * (`Double`), а поле вводит и показывает текст, так что округляем теми же
 * правилами, что и пересчёт: [roundToOneDecimal].
 */
private fun formatDraftAmount(amount: Double): String {
    val rounded = roundToOneDecimal(amount)
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
