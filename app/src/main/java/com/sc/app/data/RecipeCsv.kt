package com.sc.app.data

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.model.RecipeUnits
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * CSV-кодек для внешней базы рецептов.
 *
 * Формат: строка заголовков с человекочитаемыми русскими названиями колонок,
 * дальше по одной строке на *ингредиент*.
 *
 * Собственные поля рецепта (название, категория, описание) пишутся **один раз** —
 * в строке его первого ингредиента. Строки следующих ингредиентов оставляют эти
 * ячейки пустыми, так что описание не повторяется в файле N раз. Это классическое
 * табличное соглашение «fill down»: любой читатель, который его понимает,
 * поднимает пустые ячейки вверх до последнего значения; кодек делает то же самое
 * в [decode].
 *
 * В результате получается всё та же плоская таблица — правится в Excel, читается
 * в текстовом редакторе — но без повторов.
 *
 * Написано чистыми функциями без зависимостей от Android, чтобы весь кодек
 * прогонялся юнит-тестами на JVM.
 */
object RecipeCsv {

    const val COL_ID = "id"
    const val COL_TITLE = "Название рецепта"
    const val COL_CATEGORY = "Категория"
    const val COL_INGREDIENT = "Ингредиент"
    const val COL_AMOUNT = "Граммовка"
    const val COL_UNIT = "Единица измерения"
    const val COL_DESCRIPTION = "Описание рецепта"
    const val COL_AUTHOR = "Автор"

    /**
     * Колонка пометки удаления: пусто — рецепт обычный, число — момент удаления
     * (epoch millis, когда он попал в корзину). Новая колонка: файлы без неё
     * (старые выгрузки, ассет) читаются как прежде — все рецепты живые.
     */
    const val COL_DELETED = "Удалён"

    /**
     * Значение колонки «Автор» у авторского рецепта. Пусто — пользовательский.
     *
     * Эта метка — единственный источник признака авторства; в название рецепта
     * она не попадает (приложение дорисовывает её само при показе).
     */
    const val AUTHOR_MARK = "asm"

    /**
     * Предлагаемое имя файла в системном диалоге «сохранить как».
     *
     * Без даты: выгрузка запоминает документ, который выбрал пользователь, и при
     * следующих выгрузках перезаписывает именно его (см. `App`), так что именно
     * постоянное имя позволяет держать один файл, а не по файлу на каждое
     * сохранение.
     */
    const val EXPORT_FILE_NAME = "sc_base.csv"

    /** Порядок колонок в файле. */
    val Columns = listOf(
        COL_ID,
        COL_TITLE,
        COL_CATEGORY,
        COL_INGREDIENT,
        COL_AMOUNT,
        COL_UNIT,
        COL_DESCRIPTION,
        COL_AUTHOR,
        COL_DELETED,
    )

    /**
     * Колонки, без которых файл всё ещё наша база (старые выгрузки без
     * пометки удаления). В [decode] их можно не искать — тогда пометка пустая.
     */
    val OptionalColumns = setOf(COL_DELETED)

    /** Строка заголовков в том виде, в каком она лежит в файле. */
    val Header: String = Columns.joinToString(",")

    /**
     * Excel под Windows читает UTF-8 как ANSI, если файл не начинается с BOM,
     * и кириллица превращается в кракозябры. В остальных местах BOM не виден.
     */
    private const val BOM = "\uFEFF"

    /** Разделитель строк по RFC 4180 — то, что Excel сам пишет и ожидает. */
    private const val EOL = "\r\n"

    /**
     * Чем в файле обозначен перевод строки внутри описания.
     *
     * Настоящий перевод строки внутри ячейки (RFC 4180 его разрешает) таблица
     * рисует как несколько строк — и ячейка визуально «рвётся». Стоит один раз
     * потерять кавычку при таком разрыве — и хвост описания становится отдельной
     * строкой без id (см. [decode]).
     *
     * Поэтому в файле перенос записывается двумя символами — `\` и `n` —
     * а при чтении разворачивается обратно. Ячейка всегда занимает одну
     * физическую строку, рвать её нечем.
     */
    private const val LINE_BREAK_MARK = "\\n"

    /** Бросается, когда файл не читается как база рецептов. */
    class FormatException(message: String) : Exception(message)

    // ---------------------------------------------------------------- encode

    /**
     * Сериализует [recipes] в содержимое файла (BOM + заголовок + строки).
     *
     * Поля рецепта попадают только в строку его первого ингредиента; остальные
     * его строки несут лишь колонки ингредиента. Переносы строк в описании
     * записываются маркером [LINE_BREAK_MARK] — ячейка всегда одна строка файла
     * (см. [decode]).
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
                                COL_ID -> if (first) recipe.id else ""
                                COL_TITLE -> if (first) recipe.title else ""
                                COL_CATEGORY -> if (first) recipe.category else ""
                                COL_INGREDIENT -> ingredient.name
                                COL_AMOUNT -> formatAmount(ingredient.amount)
                                COL_UNIT -> ingredient.unit
                                COL_AUTHOR -> if (first && recipe.author) AUTHOR_MARK else ""
                                COL_DELETED -> if (first && recipe.isDeleted) recipe.deletedAt.toString() else ""
                                else -> if (first) markLineBreaks(recipe.description) else ""
                            },
                        )
                    },
                ).append(EOL)
            }
        }
        return out.toString()
    }

    /** "250.0" → "250", "2.5" → "2,5" — так, как записал бы повар. */
    private fun formatAmount(amount: Double): String =
        if (amount == amount.roundToInt().toDouble()) {
            amount.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.3f", amount).trimEnd('0').trimEnd('.')
        }

    /**
     * Заменяет настоящие переводы строк в тексте на маркер [LINE_BREAK_MARK]:
     * одна ячейка — одна строка файла.
     *
     * Оба вида перевода (CRLF и одиночный LF) дают один и тот же маркер —
     * в файле разница между ними ни к чему.
     */
    private fun markLineBreaks(value: String): String =
        value.replace("\r\n", LINE_BREAK_MARK)
            .replace("\n", LINE_BREAK_MARK)
            .replace("\r", LINE_BREAK_MARK)

    /**
     * Обратное к [markLineBreaks]: разворачивает маркер обратно в перевод строки.
     */
    private fun unmarkLineBreaks(value: String): String =
        value.replace(LINE_BREAK_MARK, "\n")

    /** Берёт поле в кавычки только когда это нужно (запятая, кавычка, перевод строки). */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    // ---------------------------------------------------------------- decode

    /**
     * Разбирает содержимое файла в рецепты.
     *
     * Пустые ячейки рецепта наследуют значение строки выше ("fill down"):
     * экспортёр пишет название/категорию/описание один раз на рецепт, и это
     * вторая половина того же соглашения. Строка с названием начинает новый
     * рецепт, так что файл, где название повторяется в каждой строке, тоже
     * разберётся.
     *
     * Ингредиенты сохраняют порядок, в котором идут в файле.
     *
     * Бросает [FormatException] только когда читать **нечего**: файл пуст
     * или в нём нет наших колонок. Испорченные строки данными — не ошибка:
     * они пропускаются (см. ниже).
     *
     * Повтор id — не ошибка, а повод пропустить блок: если в файле второй раз
     * встретился уже виденный id (рецепт сдублировали руками в таблице),
     * этот блок игнорируется целиком, а актуальным остаётся первый — тот,
     * что прочитан раньше. Так дубль не прирастает ингредиентами к первому
     * рецепту и не даёт второго рецепта с тем же ключом.
     *
     * **Испорченная строка** — не повод падать. Раньше любая из них (битая
     * граммовка, неизвестная единица или категория, пропавшее название, а
     * также оторванный хвост многострочного описания без id) роняла **весь
     * файл** — база не грузилась целиком.
     *
     * Так выглядит правленная руками таблица: у многострочного описания
     * потерялись кавычки — его хвост стал отдельной строкой без id (а иногда
     * и со сдвигом колонок: тогда в «Граммовке» оказывается «asm»). Принять
     * такую строку за ингредиент нельзя: она прирастёт к предыдущему рецепту
     * чужим текстом.
     *
     * Поэтому такая строка **пропускается**, а остальные рецепты читаются.
     * Сколько строк пропущено — говорит [DecodeResult.skipped].
     */
    fun decode(text: String): List<Recipe> = decodeWithSkipped(text).recipes

    /**
     * То же, что [decode], но ещё и говорит, сколько строк файла пропущено
     * как нечитаемые.
     *
     * Счётчик нужен, чтобы показать человеку «в файле испорчено строк: N»:
     * молча выкинуть данные нельзя, а ронять из-за одной строки всю базу — тем более.
     */
    fun decodeWithSkipped(text: String): DecodeResult {
        val rows = parseRows(text.removePrefix(BOM))
            .filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) throw FormatException("Файл пуст")

        val header = rows.first().map { it.trim() }
        val index = Columns.associateWith { column ->
            header.indexOfFirst { it.equals(column, ignoreCase = true) }
        }
        // Необязательные колонки (пометка удаления) могут отсутствовать — тогда
        // просто читается как «не удалён». Обязательные — должны быть все.
        val missing = Columns.filter { index[it] == -1 && it !in OptionalColumns }
        if (missing.isNotEmpty()) {
            throw FormatException("В файле нет колонок: ${missing.joinToString(", ")}")
        }

        val recipes = LinkedHashMap<String, Recipe>()
        // Значения, которые наследуют строки с пустыми ячейками рецепта.
        var carriedId = ""
        var carriedTitle = ""
        var carriedCategory = ""
        var carriedDescription = ""
        var carriedAuthor = false
        var carriedDeletedAt = 0L
        // Блоки-дубли (id уже прочитанных выше рецептов): их строки до конца
        // блока пропускаются целиком, не трогая и не прирастая к прочитанному.
        // Пропуск идёт до разбора полей — поэтому дубль-блок может быть
        // с любой кривой категорией и не уронит чтение файла.
        var skippingDuplicate = false
        // Сколько строк отброшено как оторванные (см. KDoc выше).
        var skipped = 0
        // Номер первой отброшенной строки — чтобы сообщение называло её,
        // а не только количество.
        var firstSkippedLine = 0

        rows.drop(1).forEachIndexed { rowIndex, row ->
            val line = rowIndex + 2 // нумерация с 1, заголовок — строка 1
            fun cell(column: String): String {
                val at = index.getValue(column)
                if (at == -1) return ""
                return row.getOrNull(at).orEmpty().trim()
            }

            // Своя ячейка id — начало нового блока рецепта; пустая — продолжение
            // того же (fill down).
            val ownId = cell(COL_ID)
            if (ownId.isNotEmpty()) {
                // Новый блок: дубль, если такой id уже прочитан выше.
                skippingDuplicate = recipes.containsKey(ownId)
                carriedId = ownId
                // Поля рецепта наследуются только внутри своего блока: на новом
                // id накопленное сбрасывается, иначе пустая ячейка нового
                // рецепта возьмёт значение предыдущего. С пометкой удаления это
                // особенно важно: один удалённый рецепт в начале файла иначе
                // «заражает» все следующие.
                carriedTitle = ""
                carriedCategory = ""
                carriedDescription = ""
                carriedAuthor = false
                carriedDeletedAt = 0L
            }
            if (skippingDuplicate) {
                // Строки пропущенного дубля, как и обычные, несут поля
                // рецепта вниз (fill down): подхватываем их, чтобы потом
                // не прицепились к следующему рецепту.
                carriedTitle = cell(COL_TITLE).ifEmpty { carriedTitle }
                carriedCategory = cell(COL_CATEGORY).ifEmpty { carriedCategory }
                carriedDescription = unmarkLineBreaks(cell(COL_DESCRIPTION)).ifEmpty { carriedDescription }
                carriedAuthor = cell(COL_AUTHOR).ifEmpty {
                    if (carriedAuthor) AUTHOR_MARK else ""
                }.isNotEmpty()
                carriedDeletedAt = cell(COL_DELETED).ifEmpty { carriedDeletedAt.toString() }
                    .toLongOrNull() ?: 0L
                return@forEachIndexed
            }

            try {
                // Разбор строки в кандидата на ингредиент: всё, что не сошлось
                // (нет id, нет названия, кривая категория, граммовка не число,
                // чужая единица) — [FormatException], и строка пропускается.
                // Именно исключение — единственная точка выхода, чтобы все
                // причины пропуска считались одинаково.
                val id = ownId.ifEmpty { carriedId }
                if (id.isEmpty()) throw FormatException("строка $line: не указан id")

                val title = cell(COL_TITLE).ifEmpty { carriedTitle }
                if (title.isEmpty()) throw FormatException("строка $line: нет названия")

                val category = cell(COL_CATEGORY).ifEmpty { carriedCategory }
                if (category !in RecipeCategories) {
                    throw FormatException("строка $line: категория «$category»")
                }

                val amountText = cell(COL_AMOUNT).replace(',', '.')
                val amount = amountText.toDoubleOrNull()
                    ?: throw FormatException("строка $line: граммовка «$amountText»")

                val unit = cell(COL_UNIT)
                if (unit !in RecipeUnits) {
                    throw FormatException("строка $line: единица «$unit»")
                }

                val description = unmarkLineBreaks(cell(COL_DESCRIPTION)).ifEmpty { carriedDescription }
                val author = cell(COL_AUTHOR).ifEmpty { if (carriedAuthor) AUTHOR_MARK else "" }
                val deletedText = cell(COL_DELETED).ifEmpty { carriedDeletedAt.toString() }
                val deletedAt = deletedText.toLongOrNull() ?: 0L

                // Строка разобралась — только теперь переносим её поля вниз
                // (fill down): иначе битая строка «заражала» бы следующие.
                carriedTitle = title
                carriedCategory = category
                carriedDescription = description
                carriedAuthor = author.isNotEmpty()
                carriedDeletedAt = deletedAt

                val ingredient = Ingredient(
                    name = cell(COL_INGREDIENT),
                    amount = abs(amount),
                    unit = unit,
                )

                val existing = recipes[id]
                recipes[id] = if (existing == null) {
                    Recipe(
                        id = id,
                        title = title,
                        category = category,
                        ingredients = listOf(ingredient),
                        description = description,
                        author = author.isNotEmpty(),
                        deletedAt = deletedAt,
                    )
                } else {
                    existing.copy(ingredients = existing.ingredients + ingredient)
                }
            } catch (_: FormatException) {
                // Строка не разобралась — пропускаем её и идём дальше.
                // Файл при этом не теряется целиком.
                skipped++
                if (firstSkippedLine == 0) firstSkippedLine = line
            }
        }
        return DecodeResult(
            recipes = recipes.values.toList(),
            skipped = skipped,
            firstSkippedLine = firstSkippedLine,
        )
    }

    /**
     * Что получилось из разбора файла: сами рецепты и сколько строк файла
     * пришлось отбросить как испорченные.
     *
     * [skipped] — число отброшенных строк (оторванных хвостов без id),
     * [firstSkippedLine] — номер первой из них в файле (0 — таких не было).
     * Обычная выгрузка даёт `skipped = 0`.
     */
    data class DecodeResult(
        val recipes: List<Recipe>,
        val skipped: Int = 0,
        val firstSkippedLine: Int = 0,
    )

    /**
     * Похож ли текст на нашу базу: в первой непустой строке есть все колонки
     * [Columns].
     *
     * Нужно там, где CSV приходит из сети ([com.sc.app.data.AuthorBase]): сервер
     * может ответить страницей HTML (закрытая ссылка, превышена квота), и такой
     * ответ должен быть отбит как «не наша база», а не разобран до сообщения
     * «в файле нет колонок» — оно звучит так, будто файл наш, но испорчен.
     *
     * Порядок колонок не важен (его и [decode] не требует) — важно лишь, что все
     * они на месте.
     */
    fun looksLikeBase(text: String): Boolean {
        val header = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
            .lineSequence()
            .firstOrNull()
            .orEmpty()
        val cells = header.split(',').map { it.trim() }
        return Columns.all { column -> cells.any { it.equals(column, ignoreCase = true) } }
    }

    /**
     * Разбивает CSV-текст на строки полей, учитывая взятые в кавычки поля с
     * запятыми, удвоенными кавычками и переводами строк (RFC 4180).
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
        // Завершающий перевод строки оставляет пустое поле/строку — выбрасываем их.
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
