package com.sk.app.data

import com.sk.app.ui.model.Ingredient
import com.sk.app.ui.model.Recipe
import com.sk.app.ui.model.RecipeCategories
import com.sk.app.ui.model.RecipeUnits
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * CSV codec for the external recipe base.
 *
 * Format: a header row with human-readable Russian column names, then one row
 * per *ingredient*.
 *
 * A recipe's own fields (title, category, description) are written **once** — on
 * the row of its first ingredient. Rows of the following ingredients leave those
 * cells empty, so the file never repeats the description N times. This is the
 * classic "fill down" spreadsheet convention: every reader that understands it
 * scrolls the empty cells up to the last value; the codec does the same in
 * [decode].
 *
 * The result is still a plain table — editable in Excel, readable in a text
 * editor — without the repetition.
 *
 * Written as pure functions with no Android dependencies so the whole codec is
 * unit-testable on the JVM.
 */
object RecipeCsv {

    const val COL_TITLE = "Название рецепта"
    const val COL_CATEGORY = "Категория"
    const val COL_INGREDIENT = "Ингредиент"
    const val COL_AMOUNT = "Граммовка"
    const val COL_UNIT = "Единица измерения"
    const val COL_DESCRIPTION = "Описание рецепта"

    /**
     * Suggested file name shown by the system "save as" dialog.
     *
     * No date in it: the export remembers the document the user picked and
     * overwrites that same file on later exports (see `App`), so a stable name
     * is what keeps one file instead of one per save.
     */
    const val EXPORT_FILE_NAME = "sk_base.csv"

    /** Column order in the file. */
    val Columns = listOf(
        COL_TITLE,
        COL_CATEGORY,
        COL_INGREDIENT,
        COL_AMOUNT,
        COL_UNIT,
        COL_DESCRIPTION,
    )

    /** Header line as it appears in the file. */
    val Header: String = Columns.joinToString(",")

    /**
     * Excel on Windows reads a UTF-8 file as ANSI unless it starts with a BOM,
     * which turns Cyrillic into mojibake. The BOM is invisible everywhere else.
     */
    private const val BOM = "\uFEFF"

    /** RFC 4180 line separator — what Excel produces and expects. */
    private const val EOL = "\r\n"

    /** Thrown when the file cannot be read as a recipe base. */
    class FormatException(message: String) : Exception(message)

    // ---------------------------------------------------------------- encode

    /**
     * Serialises [recipes] into the file contents (BOM + header + rows).
     *
     * Recipe fields appear only on the row of the recipe's first ingredient;
     * the rest of its rows carry the ingredient columns only.
     */
    fun encode(recipes: List<Recipe>): String {
        val out = StringBuilder(BOM)
        out.append(Header).append(EOL)
        recipes.forEach { recipe ->
            recipe.ingredients.forEachIndexed { index, ingredient ->
                val first = index == 0
                out.append(
                    Columns.joinToString(",") { column ->
                        escape(
                            when (column) {
                                COL_TITLE -> if (first) recipe.title else ""
                                COL_CATEGORY -> if (first) recipe.category else ""
                                COL_INGREDIENT -> ingredient.name
                                COL_AMOUNT -> formatAmount(ingredient.amount)
                                COL_UNIT -> ingredient.unit
                                else -> if (first) recipe.description else ""
                            },
                        )
                    },
                ).append(EOL)
            }
        }
        return out.toString()
    }

    /** "250.0" → "250", "2.5" → "2,5" — the way a cook writes it down. */
    private fun formatAmount(amount: Double): String =
        if (amount == amount.roundToInt().toDouble()) {
            amount.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.3f", amount).trimEnd('0').trimEnd('.')
        }

    /** Quotes a field only when it needs it (comma, quote, newline). */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    // ---------------------------------------------------------------- decode

    /**
     * Parses the file contents into recipes.
     *
     * Empty recipe cells inherit the value of the row above ("fill down"): the
     * exporter writes the title/category/description only once per recipe, and
     * this is the other half of that convention. A row with a title starts a new
     * recipe, so a file where every row repeats the title still parses.
     *
     * Ingredients keep the order they have in the file. Throws [FormatException]
     * with a message that can be shown to the user as is.
     */
    fun decode(text: String): List<Recipe> {
        val rows = parseRows(text.removePrefix(BOM))
            .filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) throw FormatException("Файл пуст")

        val header = rows.first().map { it.trim() }
        val index = Columns.associateWith { column ->
            header.indexOfFirst { it.equals(column, ignoreCase = true) }
        }
        val missing = Columns.filter { index[it] == -1 }
        if (missing.isNotEmpty()) {
            throw FormatException("В файле нет колонок: ${missing.joinToString(", ")}")
        }

        val recipes = LinkedHashMap<String, Recipe>()
        // Values inherited by the rows whose recipe cells are left empty.
        var carriedTitle = ""
        var carriedCategory = ""
        var carriedDescription = ""

        rows.drop(1).forEachIndexed { rowIndex, row ->
            val line = rowIndex + 2 // 1-based, header is line 1
            fun cell(column: String): String = row.getOrNull(index.getValue(column)).orEmpty().trim()

            val title = cell(COL_TITLE).ifEmpty { carriedTitle }
            if (title.isEmpty()) {
                throw FormatException("Строка $line: не указано название рецепта")
            }
            carriedTitle = title

            val category = cell(COL_CATEGORY).ifEmpty { carriedCategory }
            if (category !in RecipeCategories) {
                throw FormatException(
                    "Строка $line: неизвестная категория «$category». " +
                        "Допустимо: ${RecipeCategories.joinToString(", ")}",
                )
            }
            carriedCategory = category

            val description = cell(COL_DESCRIPTION).ifEmpty { carriedDescription }
            carriedDescription = description

            val amountText = cell(COL_AMOUNT).replace(',', '.')
            val amount = amountText.toDoubleOrNull()
                ?: throw FormatException("Строка $line: граммовка «$amountText» — не число")

            val unit = cell(COL_UNIT)
            if (unit !in RecipeUnits) {
                throw FormatException(
                    "Строка $line: неизвестная единица измерения «$unit». " +
                        "Допустимо: ${RecipeUnits.joinToString(", ")}",
                )
            }

            val ingredient = Ingredient(
                name = cell(COL_INGREDIENT),
                amount = abs(amount),
                unit = unit,
            )

            val existing = recipes[title]
            recipes[title] = if (existing == null) {
                Recipe(
                    id = title,
                    title = title,
                    category = category,
                    ingredients = listOf(ingredient),
                    description = description,
                )
            } else {
                existing.copy(ingredients = existing.ingredients + ingredient)
            }
        }
        return recipes.values.toList()
    }

    /**
     * Splits CSV text into rows of fields, honouring quoted fields that contain
     * commas, doubled quotes and line breaks (RFC 4180).
     */
    private fun parseRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun endField() {
            row.add(field.toString())
            field.setLength(0)
        }

        fun endRow() {
            endField()
            rows.add(row)
            row = mutableListOf()
        }

        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == ',' -> endField()
                !inQuotes && c == '\r' -> {
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    endRow()
                }
                !inQuotes && c == '\n' -> endRow()
                else -> field.append(c)
            }
            i++
        }
        // A trailing newline leaves an empty field/row behind — drop it.
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
