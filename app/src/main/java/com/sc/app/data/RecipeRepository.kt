package com.sc.app.data

import android.content.Context
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.TRASH_TTL_MILLIS
import com.sc.app.ui.model.canModify
import com.sc.app.ui.model.newRecipeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * База рецептов: один CSV-файл во внутренней папке приложения.
 *
 * Раскладка: `filesDir/sc_base/sc_base.csv`. При самом первом запуске файла
 * ещё нет — он создаётся пустым (только шапка, см. [createEmptyBase]): в APK
 * нет ни одного рецепта, они приходят из файла, из авторской базы или
 * создаются вручную. Дальше файлом владеет приложение, а пользователь выносит
 * его наружу и заносит обратно через системный файловый пикер — см. [export] и
 * [import].
 *
 * Разбор и работа с диском идут в [Dispatchers.IO]: файл может быть
 * пользовательским, а то и на несколько сотен рецептов.
 */
class RecipeRepository(private val context: Context) {

    private val folder: File get() = File(context.filesDir, FOLDER)
    private val file: File get() = File(folder, FILE_NAME)

    private val _recipes = MutableStateFlow<List<Recipe>>(emptyList())

    /** Текущее содержимое базы; пусто до первого [load]. */
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    /** Читает базу в [recipes], создавая пустой файл при первом запуске. */
    suspend fun load() = withContext(Dispatchers.IO) {
        if (!file.exists()) createEmptyBase()
        _recipes.value = readFile()
    }

    /**
     * Текущая база в виде CSV-текста — то, что пишет «Выгрузить базу» в файл,
     * выбранный пользователем. Перечитывается с диска, чтобы выгруженный файл был
     * ровно базой.
     */
    suspend fun export(): String = withContext(Dispatchers.IO) {
        if (!file.exists()) createEmptyBase()
        file.readText()
    }

    /**
     * Сливает [csv] с базой и сообщает, что изменилось.
     *
     * Не замена: рецепты, о которых в файле нет ни слова, остаются в базе как
     * были (см. [mergeRecipes]); упомянутые в файле добавляются или обновляются,
     * если их содержимое отличается. Файл перезаписывается только когда текст
     * разобрался, так что сломанный выбор файла оставляет прежнюю базу целой;
     * ошибка возвращается как [Result.failure] с
     * [RecipeCsv.FormatException], в котором готовое к показу сообщение.
     */
    suspend fun import(csv: String): Result<MergeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = RecipeCsv.decodeWithSkipped(csv)
            val merged = mergeRecipes(current = _recipes.value, incoming = decoded.recipes)
                .copy(brokenRows = decoded.skipped)
            folder.mkdirs()
            file.writeText(RecipeCsv.encode(merged.recipes))
            _recipes.value = merged.recipes
            merged
        }
    }

    /**
     * Очищает базу целиком: файл переписывается одной шапкой (валидная
     * пустая база), [recipes] становится пустым.
     *
     * Нужно, чтобы начать с нуля, не переустанавливая приложение: дальше
     * рецепты приходят обычными путями — «Загрузить базу» из файла или
     * «Загрузить авторскую базу» из сети.
     *
     * Возвращает true, если в базе что-то было: пустую базу незачем
     * переписывать лишний раз (и говорить «очищено», когда и так пусто).
     */
    suspend fun clear(): Boolean = withContext(Dispatchers.IO) {
        if (_recipes.value.isEmpty()) return@withContext false
        folder.mkdirs()
        // encode(emptyList()) — это BOM + строка заголовков: файл остаётся
        // читаемым базой (пустой), а не мусором.
        file.writeText(RecipeCsv.encode(emptyList()))
        _recipes.value = emptyList()
        true
    }

    /**
     * Сверяет [csv] с текущей базой, **ничего не записывая**: те же правила
     * сравнения, что у [import] (слияние по `id`), но файл и [recipes] остаются
     * нетронутыми. Возвращает счётчики [MergeResult] — сколько рецептов
     * пришло бы нового, сколько изменилось бы и сколько совпало.
     *
     * Так кнопка «Проверить новые» отвечает на вопрос «есть ли смысл качать»,
     * не меняя базу: загрузку человек запускает сам.
     */
    suspend fun check(csv: String): Result<MergeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = RecipeCsv.decodeWithSkipped(csv)
            mergeRecipes(current = _recipes.value, incoming = decoded.recipes)
                .copy(brokenRows = decoded.skipped)
        }
    }

    /**
     * Удаляет рецепт с [recipeId] из базы и переписывает файл, так что удаление
     * переживает выгрузку, загрузку и перезапуск.
     *
     * Авторский рецепт удаляет только сам автор — в авторском режиме (введён
     * авторский пароль, [authorMode] = true). Пользователь его не трогает: он
     * может просто спрятать его из выдачи (снять «+ ASM» в шапке базы).
     *
     * Возвращает true, только если рецепт и правда был удалён: id, которого в
     * базе уже нет, — ничто, и файл остаётся нетронутым.
     */
    suspend fun delete(recipeId: String, authorMode: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            val current = _recipes.value
            val index = current.indexOfFirst { it.id == recipeId }
            if (index < 0) return@withContext false
            val target = current[index]
            if (!target.canModify(authorMode)) return@withContext false
            // Удаление — пометка, а не стирание: рецепт остаётся в базе (и,
            // значит, в выгрузке и тихом бэкапе) с временем удаления. Из
            // выдачи он выпадает, а вернуть его можно из корзины.
            val remaining = current.toMutableList().also {
                it[index] = target.copy(deletedAt = System.currentTimeMillis())
            }
            folder.mkdirs()
            file.writeText(RecipeCsv.encode(remaining))
            _recipes.value = remaining
            true
        }

    /** Возвращает рецепт из корзины: снимает пометку удаления. */
    suspend fun restore(recipeId: String): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val index = current.indexOfFirst { it.id == recipeId }
        if (index < 0) return@withContext false
        val target = current[index]
        if (!target.isDeleted) return@withContext false
        val updated = current.toMutableList().also {
            it[index] = target.copy(deletedAt = 0L)
        }
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    /**
     * Стирает рецепт из корзины насовсем — без месяца на раздумье.
     *
     * В отличие от [purgeTrash] (та чистит по сроку, тихо и молча) здесь
     * человек сам решает, что рецепт ему больше не нужен: тап по строке в
     * «Корзине» → «Удалить окончательно» → подтверждение. Запись исчезает из
     * файла целиком, восстановить её будет нечем.
     *
     * Возвращает true, только если рецепт и правда был в корзине: живой
     * рецепт и неизвестный id не трогаются (живой удаляют пометкой — [delete]).
     */
    suspend fun deleteForever(recipeId: String): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val index = current.indexOfFirst { it.id == recipeId }
        if (index < 0) return@withContext false
        if (!current[index].isDeleted) return@withContext false
        val remaining = current.filterNot { it.id == recipeId }
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(remaining))
        _recipes.value = remaining
        true
    }

    /**
     * Тихо вычищает из корзины рецепты, у которых вышел срок: прошло больше
     * [TRASH_TTL_MILLIS] с удаления. Стирает их из файла насовсем.
     *
     * Вызывается при запуске приложения; возвращает число вычищенных.
     */
    suspend fun purgeTrash(now: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            val current = _recipes.value
            val expired = current.filter { it.isDeleted && (now - it.deletedAt) >= TRASH_TTL_MILLIS }
            if (expired.isEmpty()) return@withContext 0
            val remaining = current.filterNot { expired.contains(it) }
            folder.mkdirs()
            file.writeText(RecipeCsv.encode(remaining))
            _recipes.value = remaining
            expired.size
        }

    /**
     * Добавляет новый рецепт в базу и сразу переписывает файл — чтобы он пережил
     * выгрузку, загрузку и перезапуск.
     *
     * Рецепту выдаётся свежий [newRecipeId]: id неповторяющийся, поэтому два
     * рецепта с одинаковым названием (например «Блины» свои и авторские)
     * мирно живут рядом и не перезаписывают друг друга.
     *
     * Рецепт, чей id уже занят, не добавляется — вызыватель получает `false` и
     * говорит об этом пользователю. Название с пометкой «(asm)» сюда уже не
     * доходит: форму отсекает `RecipeDraft.toRecipe()`.
     */
    suspend fun add(recipe: Recipe, author: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        // Авторство ставится по режиму приложения (авторский пароль), а не по
        // форме: в форме такого поля нет и быть не должно.
        val fresh = recipe.copy(id = newRecipeId(), author = author)
        if (current.any { it.id == fresh.id }) return@withContext false
        val updated = current + fresh
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    /**
     * Заменяет рецепт [originalId] на [recipe] и переписывает файл сразу,
     * так что правка переживает выгрузку, загрузку и перезапуск.
     *
     * id рецепта не меняется никогда: [recipe] приходит из формы с тем же id
     * (переименование больше не ломает ключ), а если id всё же не совпал —
     * запись не делается, и вызыватель получает `false`.
     *
     * Авторский рецепт правит только сам автор — в авторском режиме
     * ([authorMode] = true, введён пароль); пользователь его только копирует
     * (копия становится его собственным рецептом).
     *
     * Порядок рецептов в базе сохраняется: обновлённый стоит на месте старого,
     * а не уезжает в конец.
     */
    suspend fun update(
        originalId: String,
        recipe: Recipe,
        authorMode: Boolean = false,
    ): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val index = current.indexOfFirst { it.id == originalId }
        if (index < 0) return@withContext false
        // Авторский рецепт — не наш, править нечего (в авторском режиме — можно).
        if (!current[index].canModify(authorMode)) return@withContext false
        // id при правке не меняется: переименование — это не новый рецепт.
        if (recipe.id != originalId) return@withContext false
        val updated = current.toMutableList().also { it[index] = recipe }
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    private fun readFile(): List<Recipe> = runCatching {
        RecipeCsv.decode(file.readText())
    }.getOrDefault(emptyList())

    /**
     * Создаёт файл базы на первом запуске — пустой: только шапка
     * (`RecipeCsv.encode(emptyList())`), ни одного рецепта. Рецепты потом
     * приходят кнопками («Загрузить базу», «Загрузить авторскую базу») или
     * создаются вручную.
     *
     * Раньше база копировалась из `assets/sc_base.csv` — и ассет с рецептами
     * ехал в каждом APK: у нового пользователя рецепты заводились бы сами,
     * чего быть не должно.
     */
    private fun createEmptyBase() {
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(emptyList()))
    }

    private companion object {
        const val FOLDER = "sc_base"
        const val FILE_NAME = "sc_base.csv"
    }
}
