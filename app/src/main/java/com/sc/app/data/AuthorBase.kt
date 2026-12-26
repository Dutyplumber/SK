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
    "https://drive.google.com/uc?export=download&id=1nguRt99sxA3F7tBNVPkrBmAyou7VpWd-"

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

    /** Бросается, когда базу не удалось получить; сообщение — для пользователя. */
    class AuthorBaseException(message: String) : Exception(message)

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
                    return@withContext Result.failure(
                        AuthorBaseException("сервер ответил $code"),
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
