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
 *
 * [id] — id правимого рецепта; `null` при создании нового, и тогда его выдаст
 * репозиторий. При правке не меняется никогда, даже если пользователь
 * переименовал рецепт.
 *
 * [author] — авторский ли рецепт. В форму не выводится: приходит из рецепта
 * (правка) и возвращается обратно в [toRecipe] нетронутой.
 */
@Immutable
data class RecipeDraft(
    val title: String = "",
    val category: String? = null,
    val ingredients: List<IngredientDraft> = listOf(IngredientDraft()),
    val description: String = "",
    val id: String? = null,
    val author: Boolean = false,
) {
    /**
     * Запрещённую пометку авторского рецепта в название вписывать нельзя.
     *
     * Авторский рецепт приложение помечает [AuthorSuffix] само при показе,
     * а введённая вручную пометка считается в том же виде, что и авторская,
     * — отсюда путаница. Ловится в любом регистре и **с подменой букв на
     * кириллические двойники**: `(asm)`, `(ASM)`, `(аСм)` — см. [normalizeAuthorSuffix].
     */
    val hasAuthorSuffix: Boolean
        get() = normalizeAuthorSuffix(title).contains(AuthorSuffix)

    /**
     * Приводит строку к виду, в котором `asm` ловится независимо от того,
     * набрал ли его пользователь латиницей или кириллическими двойниками.
     *
     * Зачем: `ignoreCase` сравнивает буквы одного алфавита, и `(асм)`
     * кириллицей не поймается, а выглядит точно так же, как авторское
     * `(asm)` — подделка проходит.
     *
     * Кириллическая «с» — двойник латинской **s** (не c: тяжёлая «с» в шрифте
     * выглядит как s), «а» — a, «м» — m.
     */
    private fun normalizeAuthorSuffix(text: String): String =
        text.lowercase().map { c ->
            when (c) {
                'а' -> 'a'
                'с' -> 's'
                'м' -> 'm'
                else -> c
            }
        }.joinToString("")

    /**
     * Рецепт, готовый к записи в базу. Пустые или недозаполненные строки —
     * это незаполненная форма: `null` (и «Сохранить» остаётся неактивной),
     * а не «пропустить строку».
     *
     * Описание **необязательно**: рецепт без описания — законный рецепт
     * (его можно записать и потом дописать правкой), поэтому пустое описание
     * сохранению не мешает. Обязательны название, категория и хотя бы один
     * полностью заполненный ингредиент.
     *
     * Название с пометкой [AuthorSuffix] тоже считается незаполненной формой:
     * сохранить такой рецепт нельзя (см. [hasAuthorSuffix]).
     */
    fun toRecipe(): Recipe? {
        val title = title.trim()
        if (title.isEmpty()) return null
        if (hasAuthorSuffix) return null
        val category = category ?: return null
        if (ingredients.isEmpty()) return null
        val parsed = ingredients.map { draft ->
            val name = draft.name.trim()
            val amount = draft.amount.replace(',', '.').toDoubleOrNull()
            if (name.isEmpty() || amount == null || amount <= 0.0) return null
            Ingredient(name = name, amount = amount, unit = draft.unit)
        }
        return Recipe(
            // У нового рецепта id ещё нет — его выдаст репозиторий при записи.
            // Пустая строка здесь — именно «ещё не выдан», а не какой-то id.
            id = id.orEmpty(),
            title = title,
            category = category,
            ingredients = parsed,
            description = description.trim(),
            author = author,
        )
    }

    /** «Сохранить» активна, когда есть всё обязательное (описание — по желанию). */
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
            // id и авторство — свойства самого рецепта, не формы: правка их
            // перетаскивает из исходного рецепта без изменений.
            id = recipe.id,
            author = recipe.author,
        )

        /**
         * Копия рецепта: та же форма, но к названию дописано «(копия)» —
         * пользователь сохраняет похожий рецепт, а не правит исходный.
         *
         * Копия — это всегда **пользовательский** рецепт: даже и с авторского
         * она уходит без [author], а с названия снимается [AuthorSuffix], если
         * он там почему-то остался. Тогда чужую копию можно править свободно.
         *
         * Суффикс именно такой, как просил пользователь: «Название (копия)».
         * Если и такое имя в базе занято — сохранить не даст обычная
         * проверка уникальности (`add` → [RecipeDraft] форма покажет
         * «Такое название уже есть»).
         */
        fun copyOf(recipe: Recipe): RecipeDraft = from(recipe).copy(
            id = null,
            author = false,
            title = "${recipe.title.removeSuffix(" $AuthorSuffix")}$COPY_SUFFIX",
        )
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
