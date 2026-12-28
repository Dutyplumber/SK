package com.sc.app

import com.sc.app.data.RecipeCsv
import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * CSV-кодек — это контракт между приложением и файлом самого пользователя,
 * поэтому он проверяется на JVM: round-trip, правила кавычек по RFC 4180,
 * склейка строк ингредиентов обратно в один рецепт и тексты ошибок,
 * которые видит пользователь.
 */
class RecipeCsvTest {

    private val blini = Recipe(
        id = "abc123def456",
        title = "Блины",
        category = "Завтраки",
        ingredients = listOf(
            Ingredient("Молоко", 500.0, "мл"),
            Ingredient("Мука", 250.0, "г"),
            Ingredient("Яйцо", 2.0, "шт"),
        ),
        description = "Смешать и жарить.",
    )

    @Test
    fun header_has_all_columns_in_order() {
        assertEquals(
            "id,Название рецепта,Категория,Ингредиент,Граммовка," +
                "Единица измерения,Описание рецепта,Автор,Удалён",
            RecipeCsv.Header,
        )
    }

    @Test
    fun export_file_name_is_stable() {
        // Экспорт запоминает документ, в который писал, и перезаписывает
        // именно его, поэтому в предлагаемом имени не должно быть ни даты,
        // ни счётчика.
        assertEquals("sc_base.csv", RecipeCsv.EXPORT_FILE_NAME)
    }

    @Test
    fun encode_starts_with_bom_and_uses_crlf() {
        val csv = RecipeCsv.encode(listOf(blini))

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\r\n"))
        // Три ингредиента → три строки данных плюс шапка.
        assertEquals(4, csv.trim().split("\r\n").size)
    }

    @Test
    fun empty_base_encodes_to_header_only_and_decodes_back_to_empty() {
        // «Очистить базу» пишет именно это: BOM + шапка. Файл должен
        // оставаться читаемым — иначе следующая загрузка не смогла бы
        // влить рецепты из файла.
        val csv = RecipeCsv.encode(emptyList())

        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals(RecipeCsv.Header, csv.removePrefix("\uFEFF").trimEnd())
        assertTrue(RecipeCsv.decode(csv).isEmpty())
    }

    @Test
    fun encode_writes_whole_numbers_without_decimal_point() {
        val csv = RecipeCsv.encode(listOf(blini))

        assertTrue(csv.contains(",500,мл,"))
        assertTrue(csv.contains(",2,шт,"))
        assertTrue(!csv.contains("500.0"))
    }

    @Test
    fun encode_quotes_fields_with_comma_quote_and_newline() {
        val tricky = blini.copy(
            description = "Смешать, \"взбить\" и\nпожарить",
            ingredients = listOf(Ingredient("Соль", 1.0, "г")),
        )
        val csv = RecipeCsv.encode(listOf(tricky))

        // Запятая и кавычки — повод для кавычек, а перенос стал маркером \n:
        // ячейка целиком лежит в одной строке файла.
        assertTrue(csv.contains("\"Смешать, \"\"взбить\"\" и\\nпожарить\""))
        // Живого переноса в файле нет — таблица не может разорвать ячейку.
        assertFalse(csv.contains("\nпо"))
    }

    @Test
    fun multiline_description_is_stored_on_one_line_and_restored_on_read() {
        // Многострочное описание: в файле одна строка (переводы строк заменены
        // маркером \n), а после чтения — те же самые абзацы.
        val source = blini.copy(
            description = "Первая строка\nВторая строка\nТретья",
        )
        val csv = RecipeCsv.encode(listOf(source))

        // Шапка + три ингредиента = 4 строки, как и без описания:
        // многострочность рецепта файл не раздувает.
        val rows = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotBlank() }
        assertEquals(4, rows.size)
        // В файле — маркер, а не живой перенос.
        assertTrue(rows[1].contains("Первая строка\\nВторая строка\\nТретья"))
        assertFalse(rows[1].contains("\n"))
        // А на экране рецепта — снова абзацы.
        assertEquals(source.description, RecipeCsv.decode(csv).single().description)
    }

    @Test
    fun old_file_with_real_line_breaks_still_reads() {
        // Старый файл (до маркера): перевод строки внутри кавычек — живой.
        // Он по-прежнему должен читаться без потерь.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Заметки,Прочее,1,1,шт,\"первая\nвторая\nтретья\",,\r\n"

        val recipe = RecipeCsv.decode(csv).single()
        assertEquals("первая\nвторая\nтретья", recipe.description)
    }

    @Test
    fun round_trip_keeps_recipes_intact() {
        val recipes = listOf(
            blini,
            Recipe(
                id = "fff999",
                title = "Борщ",
                category = "Первое",
                ingredients = listOf(
                    Ingredient("Свёкла", 2.0, "шт"),
                    Ingredient("Вода", 1.5, "л"),
                ),
                description = "Варить два часа.",
            ),
            // Авторский рецепт: заворачивается только колонка «Автор».
            blini.copy(id = "author1", title = "Пельмени", author = true),
        )

        assertEquals(recipes, RecipeCsv.decode(RecipeCsv.encode(recipes)))
    }

    @Test
    fun encode_writes_recipe_fields_only_on_the_first_ingredient_row() {
        val csv = RecipeCsv.encode(listOf(blini))
        val rows = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotBlank() }

        // Шапка + три ингредиента.
        assertEquals(4, rows.size)
        // В первой строке есть id, название, категория, описание и автор.
        assertTrue(rows[1].startsWith("abc123def456,Блины,Завтраки,Молоко,500,мл"))
        // В остальных — только колонки ингредиента, без повторов.
        // Колонок теперь девять (добавилась «Удалён»), значит восемь запятых.
        assertEquals(",,,Мука,250,г,,,", rows[2])
        assertEquals(",,,Яйцо,2,шт,,,", rows[3])
    }

    @Test
    fun encode_does_not_repeat_the_description() {
        val csv = RecipeCsv.encode(listOf(blini))

        assertEquals(1, csv.split("Смешать и жарить.").size - 1)
    }

    @Test
    fun encode_marks_author_only_on_the_first_row() {
        val csv = RecipeCsv.encode(listOf(blini.copy(author = true)))
        val rows = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotBlank() }

        assertTrue(rows[1].endsWith(",asm,"))
        assertTrue(rows[2].endsWith(",,"))
    }

    @Test
    fun encode_leaves_author_cell_empty_for_user_recipes() {
        val csv = RecipeCsv.encode(listOf(blini))
        val rows = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotBlank() }

        assertFalse(rows[1].contains("asm"))
    }

    @Test
    fun decode_reads_author_from_its_own_column() {
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,\"Описание\",asm\r\n"

        val recipe = RecipeCsv.decode(csv).single()

        assertEquals("a1", recipe.id)
        assertEquals("Блины", recipe.title)
        assertTrue(recipe.author)
    }

    @Test
    fun decode_keeps_user_recipe_without_author() {
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,\"Описание\",\r\n"

        assertFalse(RecipeCsv.decode(csv).single().author)
    }

    @Test
    fun decode_merges_ingredient_rows_into_one_recipe() {
        // Строки-продолжения рецепта: свой id — только в первой строке
        // (fill down), в остальных ячейка id пустая.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Смешать и жарить.,\r\n" +
            ",,,Мука,250,г,,\r\n"

        val recipes = RecipeCsv.decode(csv)

        assertEquals(1, recipes.size)
        assertEquals("Блины", recipes.single().title)
        assertEquals(2, recipes.single().ingredients.size)
        assertEquals("Мука", recipes.single().ingredients[1].name)
    }

    @Test
    fun decode_inherits_recipe_fields_from_the_row_above() {
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Смешать и жарить.,\r\n" +
            ",,,Мука,250,г,,\r\n" +
            ",,,Яйцо,2,шт,,\r\n"

        val recipes = RecipeCsv.decode(csv)
        val recipe = recipes.single()

        assertEquals("a1", recipe.id)
        assertEquals("Блины", recipe.title)
        assertEquals("Завтраки", recipe.category)
        assertEquals("Смешать и жарить.", recipe.description)
        assertEquals(3, recipe.ingredients.size)
    }

    @Test
    fun decode_accepts_comma_as_decimal_separator() {
        // В CSV запятая — разделитель полей, поэтому десятичную запятую
        // приходится брать в кавычки: "1,5".
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,\"1,5\",л,Описание,\r\n"

        assertEquals(1.5, RecipeCsv.decode(csv).single().ingredients.single().amount, 0.0001)
    }

    @Test
    fun decode_skips_row_without_id() {
        // Строка без id разобраться не может — пропускается, а файл
        // читается дальше (раньше здесь было исключение на весь файл).
        val csv = RecipeCsv.Header + "\r\n" +
            ",Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        assertEquals(listOf("b2"), result.recipes.map { it.id })
    }

    @Test
    fun duplicate_id_is_ignored_and_the_first_block_wins() {
        // Руки сдублировали блок рецепта в таблице: второй блок с тем же id
        // пропускается целиком — рецепт один, ингредиенты не задваиваются,
        // поля остаются от первого.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            ",,,Мука,250,г,,\r\n" +
            "a1,Оладьи,Второе,Яйцо,2,шт,Другое,\r\n" +
            ",,,Сахар,50,г,,\r\n"

        val recipe = RecipeCsv.decode(csv).single()
        assertEquals("a1", recipe.id)
        assertEquals("Блины", recipe.title)
        assertEquals("Завтраки", recipe.category)
        assertEquals("Описание", recipe.description)
        assertEquals(listOf("Молоко", "Мука"), recipe.ingredients.map { it.name })
    }

    @Test
    fun duplicate_id_does_not_leak_into_the_next_recipe() {
        // Строки брошенного дубля (fill down) не должны прицепиться
        // к следующему рецепту файла.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            "a1,Блины,Завтраки,Мука,250,г,Описание,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val recipes = RecipeCsv.decode(csv)
        assertEquals(2, recipes.size)
        val blini = recipes.first { it.id == "a1" }
        assertEquals(listOf("Молоко"), blini.ingredients.map { it.name })
        val borsh = recipes.first { it.id == "b2" }
        assertEquals(listOf("Свёкла"), borsh.ingredients.map { it.name })
    }

    @Test
    fun broken_row_with_shifted_columns_is_dropped_not_fatal() {
        // В таблице потерялись кавычки у многострочного описания: его хвост
        // стал отдельной строкой без id, а «Автор» уехал в «Граммовку».
        // Раньше чтение падало на «граммовка «asm» — не число» — и база
        // не грузилась целиком. Теперь такая строка отбрасывается.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Заметки,Прочее,1,1,шт,Описание,\r\n" +
            ",,,зультаты выдачи и ввода в окно при п,asm,,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.recipes.size)
        assertEquals(1, result.skipped)
        assertEquals(3, result.firstSkippedLine)
        val recipe = result.recipes.single()
        assertEquals("a1", recipe.id)
        assertEquals("Заметки", recipe.title)
        // Испорченная строка не приросла чужим «ингредиентом».
        assertEquals(listOf("1"), recipe.ingredients.map { it.name })
    }

    @Test
    fun normal_ingredient_row_without_id_still_attaches_to_its_recipe() {
        // Строка без id — это и нормальный ингредиент того же рецепта.
        // Отличать надо по «граммовке» и единице, а не по пустому id.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            ",,,Мука,250,г,,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(0, result.skipped)
        assertEquals(
            listOf("Молоко", "Мука"),
            result.recipes.single().ingredients.map { it.name },
        )
    }

    @Test
    fun broken_row_in_the_middle_does_not_break_the_next_rows() {
        // Битая строка посреди блока: она пропущена, а следующие
        // ингредиенты того же рецепта читаются как обычно — поля рецепта
        // (название, категория, описание) из неё не «заражают» соседние.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            ",,,Мука,полтора,г,,\r\n" +
            ",,,Яйцо,2,шт,,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        val recipe = result.recipes.single()
        assertEquals("a1", recipe.id)
        assertEquals("Блины", recipe.title)
        assertEquals("Завтраки", recipe.category)
        assertEquals(listOf("Молоко", "Яйцо"), recipe.ingredients.map { it.name })
    }

    @Test
    fun broken_row_without_id_is_skipped_and_the_file_still_reads() {
        // Отрванный хвост описания: пустой id и колонки съехали на две влево
        // («asm» уехал в граммовку). Строка пропущена, файл читается.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,\r\n" +
            ",,,Хвост описания,asm,,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        assertEquals(listOf("a1", "b2"), result.recipes.map { it.id })
        assertEquals(listOf("Молоко"), result.recipes.first().ingredients.map { it.name })
    }

    @Test
    fun deleted_mark_does_not_leak_into_the_next_recipe() {
        // Пометка удаления — поле рецепта: в файле она стоит только в строке
        // первого ингредиента, а дальше строки рецепта её наследуют.
        // На границе блоков наследование обязано обнулиться — иначе один
        // удалённый рецепт в начале файла «заражает» все следующие,
        // и они тоже читаются удалёнными (так ломалась авторская база).
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,,111111\r\n" +
            ",,,Мука,250,г,,,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,,\r\n" +
            ",,,Соль,5,г,,,\r\n"

        val recipes = RecipeCsv.decode(csv)
        assertEquals(2, recipes.size)
        val blini = recipes.first { it.id == "a1" }
        assertEquals(111111L, blini.deletedAt)
        val borsh = recipes.first { it.id == "b2" }
        assertFalse(borsh.isDeleted)
        assertEquals(0L, borsh.deletedAt)
    }

    @Test
    fun deleted_mark_stays_within_its_own_recipe() {
        // Та же проверка с другой стороны: у удалённого рецепта пометку
        // получают все его строки, а не только первая.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,мл,Описание,,222222\r\n" +
            ",,,Мука,250,г,,,\r\n" +
            ",,,Яйцо,2,шт,,,\r\n"

        val recipe = RecipeCsv.decode(csv).single()
        assertTrue(recipe.isDeleted)
        assertEquals(222222L, recipe.deletedAt)
        assertEquals(3, recipe.ingredients.size)
    }

    @Test
    fun decode_rejects_empty_file() {
        assertFormatError("") { RecipeCsv.decode(it) }
    }

    @Test
    fun decode_rejects_missing_columns() {
        assertFormatError("Название рецепта,Категория\r\nБлины,Завтраки\r\n") {
            RecipeCsv.decode(it)
        }
    }

    @Test
    fun decode_skips_row_with_unknown_category() {
        // Строка с неизвестной категорией не роняет чтение файла — она
        // пропускается, а соседние рецепты читаются.
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Ужин,Молоко,500,мл,Описание,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        assertEquals(listOf("b2"), result.recipes.map { it.id })
    }

    @Test
    fun decode_skips_row_with_unknown_unit() {
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,500,чашка,Описание,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        assertEquals(listOf("b2"), result.recipes.map { it.id })
    }

    @Test
    fun decode_skips_row_with_non_numeric_amount() {
        val csv = RecipeCsv.Header + "\r\n" +
            "a1,Блины,Завтраки,Молоко,полтора,л,Описание,\r\n" +
            "b2,Борщ,Первое,Свёкла,2,шт,Варить,\r\n"

        val result = RecipeCsv.decodeWithSkipped(csv)
        assertEquals(1, result.skipped)
        assertEquals(listOf("b2"), result.recipes.map { it.id })
    }

    @Test
    fun looks_like_base_accepts_encoded_base() {
        // Свой же экспорт — эталон «похоже на базу»: BOM, шапка, строки.
        assertTrue(RecipeCsv.looksLikeBase(RecipeCsv.encode(listOf(blini))))
    }

    @Test
    fun looks_like_base_rejects_html_page_instead_of_file() {
        // Так отвечает Диск на закрытую ссылку или превышенную квоту: страница
        // вместо CSV. Такой ответ должен отбиваться сразу, до разбора.
        val html = "<!DOCTYPE html><html><head><title>Google Drive — нет доступа" +
            "</title></head><body>Войдите в аккаунт</body></html>"

        assertFalse(RecipeCsv.looksLikeBase(html))
        assertFalse(RecipeCsv.looksLikeBase(""))
    }

    @Test
    fun looks_like_base_allows_other_column_order() {
        // Разбор берет колонки по именам, а не по местам, поэтому и проверка
        // не должна требовать исходного порядка.
        val reordered = "Автор,id,Название рецепта,Категория,Ингредиент,Граммовка," +
            "Единица измерения,Описание рецепта,Удалён\r\n"

        assertTrue(RecipeCsv.looksLikeBase(reordered))
    }

    private fun assertFormatError(csv: String, block: (String) -> Unit) {
        try {
            block(csv)
            fail("Ожидалась ошибка формата")
        } catch (expected: RecipeCsv.FormatException) {
            assertTrue(expected.message!!.isNotBlank())
        }
    }
}
