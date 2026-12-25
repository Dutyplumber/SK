package com.sk.app.ui.model

/**
 * One ingredient of a recipe: the name, how much of it and in which unit.
 *
 * [amount] is a number, not a string, so the CSV stays sortable/editable in a
 * spreadsheet and a future scale (для N порций) can do arithmetic on it.
 */
data class Ingredient(
    val name: String,
    val amount: Double,
    val unit: String,
)

/**
 * A recipe as it is stored in the external base (`sk_base.csv`).
 *
 * [id] is derived from the title — the CSV has no id column — and is used as a
 * stable list key and, later, to open the recipe detail screen.
 */
data class Recipe(
    val id: String,
    val title: String,
    val category: String,
    val ingredients: List<Ingredient>,
    val description: String,
)

/**
 * Category filter row on the recipe base screen: [All] first, then the fixed
 * list of recipe categories. The same names are written into the CSV, so the
 * two can never drift apart.
 */
const val AllCategories = "Все"

/** Fixed set of recipe categories stored in the base. */
val RecipeCategories = listOf(
    "Завтраки",
    "Первое",
    "Второе",
    "Салаты и закуски",
    "ВДХ",
    "Прочее",
)

/** Values allowed in the "Единица измерения" column. */
val RecipeUnits = listOf(
    "г",
    "кг",
    "мл",
    "л",
    "шт",
)
