package com.sc.app.data

import com.sc.app.ui.model.Recipe

/**
 * Результат слияния загруженного файла с текущей базой.
 *
 * Слияние никогда не удаляет: рецепт, который есть в базе, но отсутствует в файле,
 * просто остаётся — так пользователь, выгрузивший часть базы (или неаккуратно
 * поправивший файл), не теряет рецепты, о которых в файле не было речи.
 *
 *  - [added] — рецепты, которых в базе не было;
 *  - [changed] — рецепты, которые в базе уже были, но их содержимое отличается от
 *    файла. Побеждает файл: категория, описание и список ингредиентов берутся из
 *    него;
 *  - [unchanged] — рецепты из файла, совпадающие с базой.
 */
data class MergeResult(
    val recipes: List<Recipe>,
    val added: Int,
    val changed: Int,
    val unchanged: Int,
)

/**
 * Чистое слияние [incoming] (разобранного из файла) с [current] (базой).
 *
 * Ключ — название рецепта, тот же, что использует CSV-кодек: название и есть
 * идентичность рецепта ([Recipe.id]). Порядок: сначала база, потом рецепты,
 * которые есть только в файле, — чтобы список не перетасовывался при загрузке.
 */
fun mergeRecipes(current: List<Recipe>, incoming: List<Recipe>): MergeResult {
    val fromFile = incoming.associateBy(Recipe::title)
    val currentByTitle = current.associateBy(Recipe::title)

    var added = 0
    var changed = 0
    var unchanged = 0

    // Сохраняем порядок базы; каждую запись либо обновляем, либо оставляем как есть.
    val merged = current.asSequence().map { existing ->
        when (val replacement = fromFile[existing.title]) {
            null -> existing // нет в файле — оставляем как есть
            existing -> {
                unchanged++
                existing
            }
            else -> {
                changed++
                replacement
            }
        }
    }.toMutableList()

    // Рецепты из файла, о которых база знать не знает.
    incoming.forEach { recipe ->
        if (currentByTitle[recipe.title] == null) {
            merged.add(recipe)
            added++
        }
    }

    return MergeResult(
        recipes = merged,
        added = added,
        changed = changed,
        unchanged = unchanged,
    )
}
