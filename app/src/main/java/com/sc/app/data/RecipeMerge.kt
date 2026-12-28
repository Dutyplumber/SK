package com.sc.app.data

import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.isAuthorRecipe

/**
 * Результат слияния загруженного файла с текущей базой.
 *
 * Общее правило — **слияние, а не замена**: свои рецепты пользователя файл не
 * трогает, даже если их в нём нет (он мог выгрузить часть базы или неаккуратно
 * поправить файл — терять из-за этого рецепты нельзя).
 *
 * А вот авторская база сильнее устройства: автор ей управляет, и если он убрал
 * рецепт у себя (реквизит «Удалён» в файле или рецепта в файле вовсе нет), то
 * рецепт пропадает и у пользователя — см. [removed]. Иначе рецепт «зависал» бы
 * на устройстве навсегда: автор его удалил, а пользователь не может от него
 * избавиться (ни удалить — он авторский, ни изменить — правка тоже запрещена).
 *
 *  - [added] — рецепты, которых в базе не было;
 *  - [changed] — рецепты, которые в базе уже были, но их содержимое отличается от
 *    файла. Побеждает файл: категория, описание и список ингредиентов берутся из
 *    него;
 *  - [unchanged] — рецепты из файла, совпадающие с базой;
 *  - [skipped] — рецепты из файла, помеченные удалёнными ([Recipe.isDeleted]):
 *    они в базу не попадают (ни в обычную, ни в корзину пользователя) —
 *    автор удалил их у себя;
 *  - [removed] — сколько рецептов из базы выпало: авторских, которых в файле
 *    нет или которые там помечены удалёнными. Стираются насовсем, без корзины;
 *  - [brokenRows] — сколько строк файла пришлось отбросить как испорченные
 *    (оторванный хвост описания без id, см. [RecipeCsv.decodeWithSkipped]);
 *  - [addedIds] — id только что добавленных: по ним выдача навешивает метку
 *    «новый», пока рецепт не откроют;
 *  - [changedIds] — id изменённых (были в базе, но содержимое отличается):
 *    им — метка «изменён».
 */
data class MergeResult(
    val recipes: List<Recipe>,
    val added: Int,
    val changed: Int,
    val unchanged: Int,
    val skipped: Int = 0,
    val removed: Int = 0,
    val brokenRows: Int = 0,
    val addedIds: List<String> = emptyList(),
    val changedIds: List<String> = emptyList(),
)

/**
 * Чистое слияние [incoming] (разобранного из файла) с [current] (базой).
 *
 * Ключ слияния — id рецепта ([Recipe.id]), а не название: он выдаётся
 * приложением один раз и не меняется, так что «Блины» пользователя и «Блины»
 * из авторской базы — два * разных * рецепта и не затирают друг друга. Порядок:
 * сначала база, потом рецепты, которые есть только в файле, — чтобы список не
 * перетасовывался при загрузке.
 *
 * Авторские рецепты — под управлением автора: если их нет в файле или они там
 * помечены удалёнными, из базы пользователя они пропадают ([MergeResult.removed]).
 * Свои рецепты пользователя файл не трогает никогда.
 */
fun mergeRecipes(current: List<Recipe>, incoming: List<Recipe>): MergeResult {
    val fromFile = incoming.associateBy(Recipe::id)
    val currentById = current.associateBy(Recipe::id)

    var added = 0
    var changed = 0
    var unchanged = 0
    var removed = 0
    val addedIds = mutableListOf<String>()
    val changedIds = mutableListOf<String>()

    // Сохраняем порядок базы; каждую запись либо обновляем, либо оставляем как есть.
    // Авторский рецепт, которого в файле нет или который там помечен удалённым,
    // в слияние не попадает вовсе — автор его убрал.
    val merged = current.asSequence().mapNotNull { existing ->
        when (val replacement = fromFile[existing.id]) {
            // Нет в файле: свой рецепт остаётся (файл — не приказ), авторский
            // пропадает — автор его убрал.
            null -> if (existing.isAuthorRecipe) {
                removed++
                null
            } else {
                existing
            }
            // Автор рецепт убрал (в файле «Удалён»): у пользователя он тоже
            // пропадает. Раньше локальная запись оставалась — и такой рецепт
            // зависал: автор его удалил, а пользователь и удалить не может
            // (авторский), и правку применить нельзя.
            // Свой рецепт пользователя это не касается: его файл не трогает.
            else -> if (replacement.isDeleted) {
                if (existing.isAuthorRecipe && !existing.isDeleted) {
                    removed++
                    null
                } else {
                    // Свой рецепт (или уже удалённый у пользователя — не наше
                    // дело, пусть дочистит корзина) остаётся как есть.
                    unchanged++
                    existing
                }
            } else if (existing.isDeleted) {
                // Рецепт в файле живой, а у пользователя он в корзине.
                // Бэкап — это наша база в том виде, в каком она была, когда его
                // сохранили, поэтому он сильнее удаления: рецепт возвращается
                // в базу. Иначе из бэкапа было бы нельзя восстановить рецепт,
                // который в нём ещё есть.
                added++
                addedIds.add(existing.id)
                replacement
            } else if (existing == replacement) {
                unchanged++
                existing
            } else {
                changed++
                changedIds.add(existing.id)
                replacement
            }
        }
    }.toMutableList()

    // Рецепты из файла, о которых база знать не знает.
    // Помеченные удалёнными в самом файле (автор убрал рецепт у себя) —
    // пропускаются: в базу пользователя они не попадают ни живыми, ни
    // в корзину. Корзина — это то, что удалил сам пользователь, а не
    // слепок чужих удалений: своих рецептов у него в корзине и так хватит.
    var skipped = 0
    incoming.forEach { recipe ->
        if (currentById[recipe.id] == null) {
            if (recipe.isDeleted) {
                skipped++
                return@forEach
            }
            merged.add(recipe)
            added++
            addedIds.add(recipe.id)
        }
    }

    return MergeResult(
        recipes = merged,
        added = added,
        changed = changed,
        unchanged = unchanged,
        skipped = skipped,
        removed = removed,
        addedIds = addedIds,
        changedIds = changedIds,
    )
}
