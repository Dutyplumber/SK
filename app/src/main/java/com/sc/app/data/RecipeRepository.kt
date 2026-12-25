package com.sc.app.data

import android.content.Context
import com.sc.app.ui.model.Recipe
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
 * ещё нет, поэтому он копируется из `assets/sc_base.csv` (заголовок + один
 * демо-рецепт). Дальше файлом владеет приложение, а пользователь выносит его
 * наружу и заносит обратно через системный файловый пикер — см. [export] и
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

    /** Читает базу в [recipes], создавая файл из ассета при необходимости. */
    suspend fun load() = withContext(Dispatchers.IO) {
        if (!file.exists()) copyAsset()
        _recipes.value = readFile()
    }

    /**
     * Текущая база в виде CSV-текста — то, что пишет «Выгрузить базу» в файл,
     * выбранный пользователем. Перечитывается с диска, чтобы выгруженный файл был
     * ровно базой.
     */
    suspend fun export(): String = withContext(Dispatchers.IO) {
        if (!file.exists()) copyAsset()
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
            val incoming = RecipeCsv.decode(csv)
            val merged = mergeRecipes(current = _recipes.value, incoming = incoming)
            folder.mkdirs()
            file.writeText(RecipeCsv.encode(merged.recipes))
            _recipes.value = merged.recipes
            merged
        }
    }

    /**
     * Удаляет рецепт с [recipeId] (его названием) из базы и переписывает файл,
     * так что удаление переживает выгрузку, загрузку и перезапуск.
     *
     * Возвращает true, только если рецепт и правда был удалён: id, которого в
     * базе уже нет, — ничто, и файл остаётся нетронутым.
     */
    suspend fun delete(recipeId: String): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val remaining = current.filterNot { it.id == recipeId }
        if (remaining.size == current.size) return@withContext false
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(remaining))
        _recipes.value = remaining
        true
    }

    /**
     * Добавляет новый рецепт в базу и сразу переписывает файл — чтобы он пережил
     * выгрузку, загрузку и перезапуск.
     *
     * Рецепт, чей id (его название) уже занят, не добавляется: база ключуется по
     * названию, так что сохранение молча затёрло бы другой рецепт. Вместо этого
     * вызыватель получает `false` и может сказать пользователю.
     */
    suspend fun add(recipe: Recipe): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        if (current.any { it.id == recipe.id }) return@withContext false
        val updated = current + recipe
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    /**
     * Заменяет рецепт [originalId] (его нынешнее название) на [recipe] и
     * переписывает файл сразу, так что правка переживает выгрузку, загрузку
     * и перезапуск.
     *
     * Имя может поменяться: id рецепта — это его название, поэтому правка
     * заголовка меняет и id. Если новое название уже занято **другим**
     * рецептом, запись не делается — иначе одно название затёрло бы чужой
     * рецепт (база ключуется по названию). Возвращается false, и экран
     * говорит об этом пользователю.
     *
     * Порядок рецептов в базе сохраняется: обновлённый стоит на месте старого,
     * а не уезжает в конец.
     */
    suspend fun update(originalId: String, recipe: Recipe): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val index = current.indexOfFirst { it.id == originalId }
        if (index < 0) return@withContext false
        val nameTaken = (recipe.id != originalId) && current.any { it.id == recipe.id }
        if (nameTaken) return@withContext false
        val updated = current.toMutableList().also { it[index] = recipe }
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    private fun readFile(): List<Recipe> = runCatching {
        RecipeCsv.decode(file.readText())
    }.getOrDefault(emptyList())

    private fun copyAsset() {
        folder.mkdirs()
        context.assets.open(ASSET_NAME).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private companion object {
        const val FOLDER = "sc_base"
        const val FILE_NAME = "sc_base.csv"
        const val ASSET_NAME = "sc_base.csv"
    }
}
