package com.sc.app.ui.model

/**
 * Русское согласование числительного для слова «рецепт».
 *
 * Нужно ровно в одном месте — в строке результата проверки авторской базы:
 * «Проверено: 28 рецептов, новых нет». Счётчики в карточке базы обходятся без
 * склонения («Своих рецептов: 5») — там всегда одна форма.
 */

/** Форма числительного: 1 → One, 2–4 → Few, 5–20 и 11–14 → Many. */
private enum class PluralCase { One, Few, Many }

/** «рецепт / рецепта / рецептов» для [count]. */
fun pluralRecipes(count: Int): String = when (pluralCase(count)) {
    PluralCase.One -> "рецепт"
    PluralCase.Few -> "рецепта"
    PluralCase.Many -> "рецептов"
}

private fun pluralCase(count: Int): PluralCase {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        // 11..14 — всегда «много», несмотря на последнюю цифру.
        mod100 in 11..14 -> PluralCase.Many
        mod10 == 1 -> PluralCase.One
        mod10 in 2..4 -> PluralCase.Few
        else -> PluralCase.Many
    }
}
