package com.sk.app.ui.model

/**
 * Recipe card shown in the recipe base list. Placeholder data for now — the
 * real source (Room / network) comes later.
 */
data class Recipe(
    val id: Int,
    val title: String,
    val category: String,
    val timeMinutes: Int,
)

/** Recipe categories used by the filter row on the recipe base screen. */
val RecipeCategories = listOf(
    "Все",
    "Завтрак",
    "Обед",
    "Ужин",
    "Десерт",
    "Выпечка",
)

/** Demo content, replaced once there is a data source. */
val SampleRecipes = listOf(
    Recipe(1, "Блины", "Завтрак", 25),
    Recipe(2, "Омлет", "Завтрак", 10),
    Recipe(3, "Сырники", "Завтрак", 20),
    Recipe(4, "Борщ", "Обед", 90),
    Recipe(5, "Пельмени", "Ужин", 60),
    Recipe(6, "Шарлотка", "Выпечка", 50),
    Recipe(7, "Тирамису", "Десерт", 30),
    Recipe(8, "Куриный суп", "Обед", 45),
)
