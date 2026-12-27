package com.sc.app.ui.model

/**
 * Разбор текста рецепта, полученного через «Поделиться» (см. [shareText]), в
 * черновик редактора.
 *
 * Формат — тот же, что пишет [shareText], и читается максимально прощающе:
 * это текст, который человек вытащил из мессенджера и мог слегка поправить
 * (пробелы, тире, «—»/«-»). Что распознать не удалось — не ошибка: такой
 * текст просто заполнит форму настолько, насколько получилось, а остальное
 * человек допишет в редакторе.
 *
 * Разбор целиком в JVM (без Android), поэтому и тестируется обычными
 * юнит-тестами.
 *
 * Что заполняется:
 *  - **название** — первая непустая строка до «Ингредиенты:» (или вся строка,
 *    если заголовка нет). авторская пометка `(asm)` в нём остаётся (редактор
 *    сам не даст сохранить, пока её не снимут — так и задумано);
 *  - **ингредиенты** — строки после «Ингредиенты:» вида `• Название — 250 г`
 *    (маркер необязателен: `•`, `-`, `*` или просто начало строки;
 *    разделитель — «—», «–» или «-»);
 *  - **описание** — всё, что не попало в ингредиенты и идёт ниже них;
 *  - **категория не заполняется** — её в тексте нет, редактор попросит выбрать.
 */
fun parseSharedRecipe(text: String): RecipeDraft {
    val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')

    // Первая непустая строка, не являющаяся заголовком «Ингредиенты:»,
    // — название.
    var title = ""
    var index = 0
    while (index < lines.size) {
        val line = lines[index].trim()
        if (line.isNotEmpty() && !isIngredientsHeader(line)) {
            title = line
            index++
            break
        }
        index++
    }

    // Ингредиенты начинаются после «Ингредиенты:» (если он есть).
    var ingredientsStart = -1
    for (i in index until lines.size) {
        if (isIngredientsHeader(lines[i].trim())) {
            ingredientsStart = i + 1
            break
        }
    }

    val ingredients = mutableListOf<IngredientDraft>()
    var descriptionStart = lines.size
    if (ingredientsStart != -1) {
        var i = ingredientsStart
        while (i < lines.size) {
            val raw = lines[i].trim()
            if (raw.isEmpty()) {
                // Пустая строка после ингредиентов — граница, за ней описание.
                descriptionStart = i + 1
                break
            }
            val parsed = parseIngredientLine(raw)
            if (parsed == null) {
                // Строка не похожа на ингредиент — с неё начинается описание.
                descriptionStart = i
                break
            }
            ingredients += parsed
            i++
        }
        if (i >= lines.size) descriptionStart = lines.size
    }

    val description = if (descriptionStart < lines.size) {
        lines.subList(descriptionStart, lines.size).joinToString("\n").trim()
    } else {
        ""
    }

    // В форме всегда должна быть хотя бы одна строка ингредиента.
    val ingredientsInDraft = ingredients.ifEmpty { listOf(IngredientDraft()) }

    return RecipeDraft(
        title = title,
        // Категорию не восстанавливаем: её в тексте нет, человек выберет сам.
        category = null,
        ingredients = ingredientsInDraft,
        description = description,
    )
}

/** Строка-заголовок списка ингредиентов: «Ингредиенты:» (допускаются пробелы). */
private fun isIngredientsHeader(line: String): Boolean =
    line.trimEnd(':').trim().equals("Ингредиенты", ignoreCase = true)

/**
 * Разбор одной строки ингредиента: `• Мука — 250 г`.
 *
 * Допускается маркер списка (`•`, `-`, `*`, за ним пробел), затем название
 * (может содержать дефисы — отделяем по последнему разделителю), затем тире
 * (`—`, `–` или `-` в окружении пробелов) и количество с единицей.
 *
 * Возвращает null, если строка на ингредиент не похожа (нет количества).
 */
private fun parseIngredientLine(line: String): IngredientDraft? {
    // Снимаем маркер списка, если он есть.
    var rest = line.trim()
    for (marker in listOf("• ", "- ", "* ", "· ")) {
        if (rest.startsWith(marker)) {
            rest = rest.removePrefix(marker).trim()
            break
        }
    }

    // Ищем последний разделитель «—»/«–» или « - ».
    val dashSeparators = listOf(" — ", " – ", " - ")
    var dashAt = -1
    var dashLength = 0
    for (sep in dashSeparators) {
        val at = rest.lastIndexOf(sep)
        if (at > dashAt) {
            dashAt = at
            dashLength = sep.length
        }
    }
    if (dashAt <= 0) return null

    val name = rest.substring(0, dashAt).trim()
    val tail = rest.substring(dashAt + dashLength).trim()
    if (name.isEmpty()) return null

    // Хвост: «250 г», «1,5 л», «2 шт» — число (с запятой или точкой) и единица.
    val match = Regex("""^([0-9]+(?:[.,][0-9]+)?)\s*(.+)$""").find(tail) ?: return null
    val amount = match.groupValues[1].replace(',', '.')
    val unit = match.groupValues[2].trim()

    return IngredientDraft(
        name = name,
        amount = amount,
        unit = if (unit in RecipeUnits) unit else RecipeUnits.first(),
    )
}
