package com.sc.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sc.app.ui.theme.TextScaleStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Настройки приложения, хранятся в Preferences DataStore.
 *
 * Пока только шаг размера текста. Чтение — холодный [Flow], так что интерфейс
 * сам следует за сохранённым значением; запись — suspend-функция.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sc_settings",
)

class SettingsRepository(private val context: Context) {

    private val textScaleKey = stringPreferencesKey("text_scale_step")

    /**
     * Документ, в который пользователь последний раз выгружал базу, в виде
     * непрозрачной строки URI. Хранится, чтобы следующая выгрузка могла писать
     * прямо в тот же файл, не показывая системный пикер заново.
     */
    private val exportUriKey = stringPreferencesKey("export_uri")

    /** Момент последней успешной выгрузки, epoch millis. */
    private val lastExportAtKey = longPreferencesKey("last_export_at")

    /**
     * Момент, когда авторская база последний раз приходила из сети (кнопка
     * «Авторская база» в «Опциях»), epoch millis. Отдельно от [lastExportAtKey]:
     * это разные вещи — одну базу отдают наружу, другую получают.
     */
    private val lastAuthorSyncAtKey = longPreferencesKey("last_author_sync_at")

    /**
     * Ссылка на авторскую базу, которую пользователь задал сам (кнопка
     * «Обновить ссылку» в «Опциях»). Пусто/null — берётся [AUTHOR_BASE_URL].
     *
     * Храним **готовый URL** для скачивания (а не id): база — это просто CSV,
     * и лежать он может где угодно (Google Диск, GitHub, свой сервер).
     * Разбор вставленного в поле и перевод ссылки Диска в прямую на скачивание
     * — в [authorBaseUrlFromLink].
     */
    private val authorBaseUrlKey = stringPreferencesKey("author_base_url")

    /**
     * Id рецепта, который пользователь открывал последним (название рецепта — см.
     * [com.sc.app.ui.model.Recipe.id]). Запоминается в DataStore, чтобы пережить
     * перезапуск приложения.
     */
    private val lastRecipeIdKey = stringPreferencesKey("last_recipe_id")

    /**
     * Показывать ли в "Базе рецептов" авторские рецепты (те, у кого в названии
     * стоит суффикс `(asm)`). Переключатель в шапке базы: включённый — «База
     * рецептов + ASM», выключенный — только рецепты пользователя.
     *
     * Значение живёт в DataStore, а не в `remember`: пользователь настраивает
     * базу однажды и дальше пользуется ею изо дня в день, так что выбор
     * должен переживать перезапуск.
     */
    private val showAsmKey = booleanPreferencesKey("show_asm")

    /**
     * Авторский режим — включён ли он (пользователь ввёл авторский пароль).
     *
     * В этом режиме все новые рецепты получают метку автора. Выхода из режима
     * нет: ввёл пароль — остаёшься автором до переустановки приложения.
     */
    private val authorModeKey = booleanPreferencesKey("author_mode")

    /**
     * id рецептов, пришедших **из авторской базы** и ещё не открытых:
     * им выдача рисует метку «новый». Метка снимается, когда рецепт открыли.
     *
     * Хранится именно список помеченных, а не «просмотренных»: метку получают
     * только пришедшие с сервера, а не вся база из ассета при первом запуске
     * и не файловая загрузка (свой бэкап пользователь знает) — и хранить надо
     * ровно тех, кого надо пометить.
     */
    private val newRecipeIdsKey = stringSetPreferencesKey("new_recipe_ids")

    /**
     * id рецептов, изменённых авторской базой (были в базе, но содержимое
     * отличается от пришедшего): им — метка «изменён». Устроено так же, как
     * [newRecipeIdsKey].
     */
    private val changedRecipeIdsKey = stringSetPreferencesKey("changed_recipe_ids")

    /** Ключ прежней версии (метка «новый» ставилась любой загрузке) — чистится при синхронизации. */
    private val legacyUnseenRecipeIdsKey = stringSetPreferencesKey("unseen_recipe_ids")

    /** Сохранённый шаг размера текста; иначе [TextScaleStep.Default]. */
    val textScale: Flow<TextScaleStep> = context.dataStore.data.map { prefs ->
        val stored = prefs[textScaleKey]
        TextScaleStep.entries.firstOrNull { it.name == stored } ?: TextScaleStep.Default
    }

    /** URI документа для выгрузки или null, если ещё ничего не выгружали. */
    val exportUri: Flow<String?> = context.dataStore.data.map { prefs -> prefs[exportUriKey] }

    /** Когда базу в последний раз выгружали, в epoch millis; 0 = никогда. */
    val lastExportAt: Flow<Long> = context.dataStore.data.map { prefs -> prefs[lastExportAtKey] ?: 0L }

    /** Когда авторская база в последний раз приходила из сети; 0 = никогда. */
    val lastAuthorSyncAt: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[lastAuthorSyncAtKey] ?: 0L
    }

    /**
     * Ссылка на авторскую базу, выбранная пользователем; null — не выбирал
     * (тогда работает [AUTHOR_BASE_URL] из кода).
     */
    val authorBaseUrl: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[authorBaseUrlKey]
    }

    /** Название последнего открытого рецепта или null, если ещё никакого не открывали. */
    val lastRecipeId: Flow<String?> = context.dataStore.data.map { prefs -> prefs[lastRecipeIdKey] }

    /**
     * Показывать ли авторские рецепты с суффиксом `(asm)`.
     *
     * По умолчанию — да: пустая база пользователя выглядела бы пустой
     * при самом первом запуске, а так сразу видно, что в базе есть.
     */
    val showAsm: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[showAsmKey] ?: true
    }

    /**
     * id рецептов с меткой «новый» (пришли из авторской базы, ещё не открывались).
     * Пустое множество — меток нет.
     */
    val newRecipeIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[newRecipeIdsKey] ?: emptySet()
    }

    /**
     * id рецептов с меткой «изменён» (авторская база переписала их содержимое).
     */
    val changedRecipeIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[changedRecipeIdsKey] ?: emptySet()
    }

    /** Включён ли авторский режим; по умолчанию — нет. */
    val authorMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[authorModeKey] ?: false
    }

    suspend fun setTextScale(step: TextScaleStep) {
        context.dataStore.edit { prefs ->
            prefs[textScaleKey] = step.name
        }
    }

    suspend fun setExportUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(exportUriKey) else prefs[exportUriKey] = uri
        }
    }

    suspend fun setLastExportAt(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[lastExportAtKey] = millis
        }
    }

    /** Запоминает, когда авторская база последний раз приходила из сети. */
    suspend fun setLastAuthorSyncAt(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[lastAuthorSyncAtKey] = millis
        }
    }

    /**
     * Запоминает ссылку на авторскую базу (или сбрасывает на встроенную,
     * если null).
     */
    suspend fun setAuthorBaseUrl(url: String?) {
        context.dataStore.edit { prefs ->
            if (url == null) prefs.remove(authorBaseUrlKey) else prefs[authorBaseUrlKey] = url
        }
    }

    /** Запоминает (или забывает, если null) рецепт, открытый последним. */
    suspend fun setLastRecipeId(recipeId: String?) {
        context.dataStore.edit { prefs ->
            if (recipeId == null) prefs.remove(lastRecipeIdKey) else prefs[lastRecipeIdKey] = recipeId
        }
    }

    /** Включает или выключает показ авторских рецептов `(asm)` в базе. */
    suspend fun setShowAsm(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[showAsmKey] = show
        }
    }

    /** Включает или выключает авторский режим (выключается по кнопке «Выйти»). */
    suspend fun setAuthorMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[authorModeKey] = enabled
        }
    }

    /**
     * Обновляет метки после загрузки **авторской** базы.
     *
     * Пришедшие впервые ([added]) становятся «новыми», изменённые ([changed]) —
     * «изменёнными». Рецепт, который уже был «новым» и ещё не открывался,
     * а потом ещё раз изменился, так и остаётся «новым» — его только что
     * привезли, и для человека он по-прежнему нов.
     *
     * id, которых в базе уже нет ([present]), из меток выпадают — иначе метки
     * висели бы за рецептами-призраками. Одно пересечение тоже невозможно:
     * «новый» сильнее «изменённого».
     */
    suspend fun syncAuthorMarks(
        added: Collection<String>,
        changed: Collection<String>,
        present: Set<String>,
    ) {
        context.dataStore.edit { prefs ->
            val newBefore = prefs[newRecipeIdsKey].orEmpty()
            val changedBefore = prefs[changedRecipeIdsKey].orEmpty()

            val newSet = ((newBefore + added) intersect present) - changed
            val changedSet = ((changedBefore + changed) intersect present) - newSet

            if (newSet.isEmpty()) prefs.remove(newRecipeIdsKey) else prefs[newRecipeIdsKey] = newSet
            if (changedSet.isEmpty()) {
                prefs.remove(changedRecipeIdsKey)
            } else {
                prefs[changedRecipeIdsKey] = changedSet
            }
            // Ключ прежней версии (метка ставилась любой загрузке) больше не нужен.
            prefs.remove(legacyUnseenRecipeIdsKey)
        }
    }

    /** Снимает метку с рецепта — его открыли (или удалили). */
    suspend fun markRecipeSeen(recipeId: String) {
        context.dataStore.edit { prefs ->
            val newSet = prefs[newRecipeIdsKey]?.minus(recipeId)
            if (newSet != null) {
                if (newSet.isEmpty()) prefs.remove(newRecipeIdsKey) else prefs[newRecipeIdsKey] = newSet
            }
            val changedSet = prefs[changedRecipeIdsKey]?.minus(recipeId)
            if (changedSet != null) {
                if (changedSet.isEmpty()) {
                    prefs.remove(changedRecipeIdsKey)
                } else {
                    prefs[changedRecipeIdsKey] = changedSet
                }
            }
        }
    }

    /** Снимает все метки (базу очистили — помечать больше нечего). */
    suspend fun clearRecipeMarks() {
        context.dataStore.edit { prefs ->
            prefs.remove(newRecipeIdsKey)
            prefs.remove(changedRecipeIdsKey)
            prefs.remove(legacyUnseenRecipeIdsKey)
        }
    }
}
