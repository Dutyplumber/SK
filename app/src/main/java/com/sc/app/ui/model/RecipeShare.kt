package com.sc.app.ui.model

import kotlin.math.roundToInt

/**
 * Текст рецепта для отправки в мессенджер / почту / куда угодно ссылкой
 * «Поделиться» (системный диалог отправки).
 *
 * Формат — простой читаемый «как на экране»: название, ниже ингредиенты
 * строками (количество с единицей — как в рецепте), затем описание, если оно
 * есть. Без markdown и HTML: системное «Поделиться» в мессенджерах его не
 * разбирает, а раскладка текстом читается везде.
 *
 * Граммовка показывается как в приложении ([formatAmount]): «250 г»,
 * «1,5 л», «2 шт» — целые без запятой, дробные с одной цифрой.
 */
fun Recipe.shareText(): String {
    val lines = mutableListOf<String>()
    // Название — какой его видит пользователь: у авторского с пометкой (asm).
    lines += displayTitle
    lines += ""
    lines += "Ингредиенты:"
    ingredients.forEach { ingredient ->
        lines += "• ${ingredient.name} — ${shareAmount(ingredient)}"
    }
    val description = description.trim()
    if (description.isNotEmpty()) {
        lines += ""
        lines += description
    }
    return lines.joinToString("\n")
}

/**
 * Количество ингредиента для шаринга: «250 г», «1,5 л», «2 шт».
 *
 * «шт» округляются до целого (как и при пересчёте на экране рецепта): 3,2 яйца
 * в тексте для человека — бессмыслица.
 */
private fun shareAmount(ingredient: Ingredient): String {
    val amount = if (ingredient.unit == "шт") {
        ingredient.amount.roundToInt().toDouble()
    } else {
        ingredient.amount
    }
    return "${formatAmount(amount)} ${ingredient.unit}"
}
