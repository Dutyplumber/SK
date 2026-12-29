package com.sc.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Поиск по базе продуктов КБЖУ (SQLite в assets).
 *
 * База `assets/products.db` — готовая встроенная база продуктов из открытого
 * проекта КБЖУ.Оффлайн (~24.5 тыс. позиций: обычные продукты и магазинные
 * товары со штрихкодами). Здесь она **только читается**: справочник для
 * поиска, ничего не сохраняем.
 *
 * При первом обращении файл копируется из assets в `filesDir` — SQLite не умеет
 * открывать базу прямо из сжатого APK-ассета, ему нужен обычный файл на диске.
 * Дальше открывается как обычная SQLiteDatabase (только на чтение).
 *
 * Ищем по названию (как в базе рецептов): подстрока, регистр не важен.
 * Сначала точное совпадение, потом — что начинается с запроса, потом — где
 * слово просто встречается: так «молоко» выведет «Молоко 2,5%» выше, чем
 * «Каша манная на молоке».
 */
object ProductsDb {

    private const val DB_NAME = "products.db"

    /**
     * Продукт из справочника.
     *
     * [kcal], [protein], [fat], [carb] — на 100 г (так они хранятся в базе).
     * [brand] и [category] — подписи под названием (бренда у обычных продуктов
     * нет — пустая строка). [id] нужен, чтобы открыть экран продукта по ключу
     * навигации, а не таскать туда весь объект.
     */
    data class Product(
        val id: Long,
        val name: String,
        val brand: String,
        val category: String,
        val kcal: Double,
        val protein: Double,
        val fat: Double,
        val carb: Double,
    )

    private fun dbFile(context: Context): File = File(context.filesDir, DB_NAME)

    /**
     * Гарантирует, что база лежит на диске (копирует из assets при первом
     * обращении). Возвращает файл.
     */
    private fun ensureDb(context: Context): File {
        val file = dbFile(context)
        if (!file.exists() || file.length() == 0L) {
            context.assets.open(DB_NAME).use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return file
    }

    /** Открывает базу только на чтение. Закрывать — вызывающей стороне. */
    private fun open(context: Context): SQLiteDatabase =
        SQLiteDatabase.openDatabase(
            ensureDb(context).absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )

    private fun readProduct(c: android.database.Cursor): Product = Product(
        id = c.getLong(0),
        name = c.getString(1),
        brand = c.getString(2).orEmpty(),
        category = c.getString(3).orEmpty(),
        kcal = c.getDouble(4),
        protein = c.getDouble(5),
        fat = c.getDouble(6),
        carb = c.getDouble(7),
    )

    private const val COLUMNS = "id, name, brand, cat, kcal, p, f, c"

    /**
     * Ищет продукты по названию. Пустой запрос — пустой список (не показываем
     * всю базу сразу: 24 тыс. строк на экране не нужны).
     *
     * Порядок выдачи: точное совпадение → начинается с запроса → просто
     * вхождение. Внутри — по алфавиту.
     */
    suspend fun search(context: Context, query: String, limit: Int = 50): List<Product> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()

            val db = open(context)
            try {
                val like = "%" + escapeLike(q) + "%"
                val sql = """
                    SELECT $COLUMNS FROM products
                    WHERE name LIKE ? ESCAPE '\'
                    ORDER BY
                        CASE WHEN lower(name) = lower(?) THEN 0
                             WHEN lower(name) LIKE lower(?) ESCAPE '\' THEN 1
                             ELSE 2
                        END,
                        rank, name
                    LIMIT ?
                """.trimIndent()
                val args = arrayOf(like, q, escapeLike(q) + "%", limit.toString())
                val out = ArrayList<Product>()
                db.rawQuery(sql, args).use { c ->
                    while (c.moveToNext()) out.add(readProduct(c))
                }
                out
            } finally {
                db.close()
            }
        }

    /** Продукт по id (для экрана «Продукт»); null — такого нет. */
    suspend fun byId(context: Context, id: Long): Product? =
        withContext(Dispatchers.IO) {
            val db = open(context)
            try {
                db.rawQuery(
                    "SELECT $COLUMNS FROM products WHERE id = ? LIMIT 1",
                    arrayOf(id.toString()),
                ).use { c ->
                    if (c.moveToFirst()) readProduct(c) else null
                }
            } finally {
                db.close()
            }
        }

    /** Экранирует спецсимволы LIKE (`%`, `_`, `\`) — чтобы «%» не совпал со всем. */
    private fun escapeLike(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
