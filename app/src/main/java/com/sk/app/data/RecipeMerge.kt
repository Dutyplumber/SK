package com.sk.app.data

import com.sk.app.ui.model.Recipe

/**
 * Result of merging an imported file into the current base.
 *
 * The merge never deletes: a recipe that exists in the base but is missing from
 * the file is simply kept, so a user who exported a subset (or edited the file
 * carelessly) does not lose the recipes they did not mention.
 *
 *  - [added] — recipes the base did not have;
 *  - [changed] — recipes the base already had, whose content differs from the
 *    file. The file wins: category, description and the ingredient list are
 *    taken from it;
 *  - [unchanged] — recipes in the file that are identical to the base.
 */
data class MergeResult(
    val recipes: List<Recipe>,
    val added: Int,
    val changed: Int,
    val unchanged: Int,
)

/**
 * Pure merge of [incoming] (parsed from a file) into [current] (the base).
 *
 * Keyed by recipe title — the same key the CSV codec uses: a recipe's title is
 * its identity ([Recipe.id]). Order: the base first, then the recipes that only
 * the file has, so the list does not reshuffle on import.
 */
fun mergeRecipes(current: List<Recipe>, incoming: List<Recipe>): MergeResult {
    val fromFile = incoming.associateBy { it.title }
    val currentByTitle = current.associateBy { it.title }

    var added = 0
    var changed = 0
    var unchanged = 0

    // Keep the base order; update or leave each entry.
    val merged = current.map { existing ->
        val replacement = fromFile[existing.title]
        when {
            replacement == null -> existing // not in the file — keep as is
            replacement == existing -> {
                unchanged++
                existing
            }
            else -> {
                changed++
                replacement
            }
        }
    } .toMutableList()

    // Recipes the file brings that the base has no idea about.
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
