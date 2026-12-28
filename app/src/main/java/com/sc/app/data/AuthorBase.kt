package com.sc.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Адрес авторской базы рецептов в интернете — CSV-файл на Google Диске.
 *
 * Ссылка «как её даёт Диск» (`.../file/d/<id>/view`) отдаёт HTML-страницу
 * просмотрщика, а не файл, поэтому здесь прямая ссылка на скачивание
 * (`uc?export=download&id=<id>`): она отвечает самим CSV и редиректом
 * переводит на `drive.usercontent.google.com`.
 *
 * Сам файл — того же формата, что и `assets/sc_base.csv` (колонки
 * [RecipeCsv.Columns], авторские рецепты помечены в колонке «Автор»),
 * поэтому разбирается тем же кодеком и вливается тем же слиянием.
 */
const val AUTHOR_BASE_URL =
    "https://drive.google.com/uc?export=download&id=1fkZzgNZq8jV23agUiZJeyyetanvBJ3vn"

/**
 * Приводит то, что вставил человек, к ссылке, по которой можно скачать CSV.
 *
 * **Принимается любая ссылка**, а не только ссылка Диска: база — это просто
 * CSV, и он может лежать на любом хостинге (GitHub, свой сервер). Поэтому:
 *
 *  - если это ссылка Google Диска — переводим её в прямую `uc?export=download&id=…`:
 *    форма `/file/d/<ID>/view` отдаёт HTML-просмотрщик, а не файл;
 *    понимаем все её виды: `/file/d/<ID>/view…`, `/d/<ID>/…`, `uc?...&id=<ID>`,
 *    `open?id=<ID>`, голый id;
 *  - иначе — возвращаем адрес **как есть** (лишь обрезаем пробелы):
 *    приложение просто скачает его и проверит, похоже ли на базу.
 *
 * Возвращает `null` только когда строки нет совсем — тогда и разбирать нечего
 * (пустое поле / одни пробелы). Не похоже на URL — не наша беда: пусть отчекает
 * сеть и скажет, что не вышло.
 */
fun authorBaseUrlFromLink(link: String): String? {
    val text = link.trim()
    if (text.isEmpty()) return null

    // --- ссылка Google Диска: переводим в прямую на скачивание ---
    // Прямая форма: ?id=<ID> (uc?export=download и open?id=)
    val byQuery = Regex("[?&]id=([A-Za-z0-9_-]{10,})").find(text)
    if (byQuery != null) {
        return authorBaseUrlFromId(byQuery.groupValues[1])
    }
    // Форма просмотра: /file/d/<ID>/ или /d/<ID>/
    val byPath = Regex("/d/([A-Za-z0-9_-]{10,})").find(text)
    if (byPath != null) {
        return authorBaseUrlFromId(byPath.groupValues[1])
    }
    // Голый id: ровно 22 символа base64url, больше ничего.
    if (Regex("[A-Za-z0-9_-]{16,}").matches(text)) {
        return authorBaseUrlFromId(text)
    }

    // --- всё прочее: отдаём как есть ---
    return text
}

/**
 * Прямая ссылка на скачивание по id файла: та же форма, что у [AUTHOR_BASE_URL].
 */
fun authorBaseUrlFromId(id: String): String =
    "https://drive.google.com/uc?export=download&id=$id"

/**
 * Сеть для авторской базы: одна загрузка по [AUTHOR_BASE_URL].
 *
 * Всё, что может пойти не так (нет сети, сервер молчит, ответ — не наш CSV),
 * приходит как [AuthorBaseException] с русским текстом, готовым к показу в
 * снекбаре: «Не удалось получить авторскую базу: <текст>».
 *
 * Разбор ответа и запись в базу — не здесь: загрузчик отдаёт текст CSV, а
 * вливает его `RecipeRepository.import` тем же путём, что и файл, выбранный
 * вручную (слияние по `id`, ничего не удаляется).
 */
object AuthorBase {

    /** Сколько ждём соединения с сервером. */
    private const val CONNECT_TIMEOUT_MS = 10_000

    /** Сколько ждём данных после соединения. */
    private const val READ_TIMEOUT_MS = 15_000

    /**
     * Потолок размера ответа: база — это десятки килобайт (59 КБ), так что
     * двух мегабайт хватит с большим запасом, а чужой/битый ответ не съест
     * память целиком.
     */
    private const val MAX_BYTES = 2 * 1024 * 1024

    private const val BUFFER_BYTES = 8 * 1024

    /**
     * Бросается, когда базу не удалось получить; сообщение — для пользователя.
     *
     * [notFound] — сервер ответил 404: адрес верный, но файла по нему нет
     * (автор перезалил файл на Диск — у него новый id, или ссылка устарела).
     * Это не «нет связи»: сеть работает, файла просто нет. Стартовый экран
     * говорит разное — «Файл не найден» против «Нет связи с сервером».
     */
    class AuthorBaseException(
        message: String,
        val notFound: Boolean = false,
    ) : Exception(message)

    /**
     * Скачивает CSV авторской базы и отдаёт его текст.
     *
     * Блокирующее чтение вынесено в [Dispatchers.IO]. Ответ проверяется на
     * «похожесть на базу» ([RecipeCsv.looksLikeBase]): Диск на закрытую ссылку
     * или превышенную квоту отвечает страницей HTML, и без проверки она дошла
     * бы до разбора, где ошибка звучала бы как «в файле нет колонок».
     */
    suspend fun download(url: String = AUTHOR_BASE_URL): Result<String> =
        withContext(Dispatchers.IO) {
            val connection = runCatching {
                URL(url).openConnection() as HttpURLConnection
            }.getOrElse { return@withContext Result.failure(AuthorBaseException("неверный адрес")) }

            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                // Диск сначала отвечает редиректом на drive.usercontent.google.com:
                // без этого пришлось бы разбирать 302 руками.
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("Accept", "text/csv, */*")

                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    // 404 — не «нет связи»: адрес верный, просто файла по нему
                    // нет (автор перезалил файл на Диск — новый id). Звать
                    // это «нет связи» значит врать: сеть работает.
                    val notFound = code == HttpURLConnection.HTTP_NOT_FOUND
                    return@withContext Result.failure(
                        AuthorBaseException(
                            if (notFound) "файл не найден" else "сервер ответил $code",
                            notFound = notFound,
                        ),
                    )
                }

                val text = readText(connection)
                    ?: return@withContext Result.failure(
                        AuthorBaseException("файл слишком большой"),
                    )

                if (!RecipeCsv.looksLikeBase(text)) {
                    return@withContext Result.failure(
                        AuthorBaseException("ответ не похож на базу рецептов"),
                    )
                }
                Result.success(text)
            } catch (_: SocketTimeoutException) {
                Result.failure(AuthorBaseException("сервер не ответил"))
            } catch (_: IOException) {
                Result.failure(AuthorBaseException("нет связи"))
            } finally {
                connection.disconnect()
            }
        }

    /**
     * Читает тело ответа целиком как UTF-8. Возвращает null, если ответ больше
     * [MAX_BYTES] — тогда база не наша, и качать дальше незачем.
     */
    private fun readText(connection: HttpURLConnection): String? {
        // Сжатие не просим, но если сервер всё же ответил gzip — разворачиваем.
        val raw = connection.inputStream
        val stream = if (connection.contentEncoding.equals("gzip", ignoreCase = true)) {
            GZIPInputStream(raw)
        } else {
            raw
        }
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if ((out.size() + read) > MAX_BYTES) return null
                out.write(buffer, 0, read)
            }
            return out.toByteArray().toString(Charsets.UTF_8)
        }
    }
}
