package com.sc.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import com.sc.app.data.RecipeCsv
import com.sc.app.data.RecipeRepository
import com.sc.app.ui.components.ScDrawerEntries
import com.sc.app.ui.components.ScNavigationDrawer
import com.sc.app.ui.components.rememberSkDrawerState
import com.sc.app.ui.screens.DatabaseStatus
import com.sc.app.ui.screens.OptionsDestination
import com.sc.app.ui.screens.OptionsKey
import com.sc.app.ui.screens.RecipeBaseDestination
import com.sc.app.ui.screens.RecipeBaseKey
import com.sc.app.ui.screens.RecipeDetailDestination
import com.sc.app.ui.screens.RecipeDetailKey
import com.sc.app.ui.screens.RecipeEditorDestination
import com.sc.app.ui.screens.RecipeEditorKey
import com.sc.app.ui.screens.StartDestination
import com.sc.app.ui.screens.StartKey
import com.sc.app.data.SettingsRepository
import com.sc.app.ui.theme.ScBackground
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.TextScaleStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Wire (MIME) type of the recipe base file — CSV, shared with any file app. */
private const val CSV_MIME = "text/csv"

/**
 * App root: theme, gradient backdrop, drawer and the navigation graph.
 *
 * Navigation is [NavDisplay] from Navigation 3 — the app owns the back stack
 * ([rememberNavBackStack]) and maps each key to content through
 * [entryProvider]. Adding a screen means adding a `@Serializable` key in
 * `screens/Destination.kt`, a branch to the `entryProvider` below, and (if it
 * is reachable from the menu) a drawer entry.
 *
 * `rememberViewModelStoreNavEntryDecorator()` scopes a `ViewModel` to a single
 * back-stack entry, so state is dropped when that entry is popped.
 */
@Composable
fun App() {
    // Settings live in Preferences DataStore, so the chosen text size survives
    // app restarts and process death. The stored value is the single source of
    // truth: the UI reads it as a Flow, and the option buttons write to it.
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context.applicationContext) }

    val textScale by settings.textScale.collectAsState(initial = TextScaleStep.Default)
    val scope = rememberCoroutineScope()

    // The recipe base is a CSV file in the app's private folder; the repository
    // creates it from the bundled asset on the very first run.
    val recipesRepository = remember(context) { RecipeRepository(context.applicationContext) }
    val recipes by recipesRepository.recipes.collectAsState()

    LaunchedEffect(recipesRepository) { recipesRepository.load() }

    // Last result of an export/import; «Опции» shows it as a pop-up message.
    //
    // Wrapped in a status with a fresh id so that the same message repeated
    // (two exports in a row) is not swallowed by the effect's equality check.
    var databaseStatus by remember { mutableStateOf<DatabaseStatus?>(null) }
    var statusId by remember { mutableLongStateOf(0L) }
    val report: (String) -> Unit = { message ->
        statusId++
        databaseStatus = DatabaseStatus(id = statusId, message = message)
    }

    // When the base was last written out; drives the line under the buttons.
    val lastExportAt by settings.lastExportAt.collectAsState(initial = 0L)

    // The file the user last exported into. Remembered (with a persistable URI
    // grant taken below) so «Выгрузить базу» overwrites that same file silently
    // instead of asking for a place again.
    val exportUri by settings.exportUri.collectAsState(initial = null)

    // The recipe the user looked at last. The start screen's «Рецепт» opens it
    // directly; the value lives in DataStore, so it survives restarts.
    val lastRecipeId by settings.lastRecipeId.collectAsState(initial = null)
    // A remembered title may be gone (deleted here, or dropped by an import):
    // then there is nothing to open and «Рецепт» says so instead.
    val lastRecipe = lastRecipeId?.let { id -> recipes.firstOrNull { it.id == id } }

    // Writes the base into a document the system picker returned.
    suspend fun writeBaseTo(uri: Uri) {
        val csv = recipesRepository.export()
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toByteArray(Charsets.UTF_8))
        } ?: error("нет доступа к файлу")
    }

    // Export: the system picker (Files, Drive, …) gives us a Uri to write into,
    // so the user chooses where the base goes. The suggested name is
    // `sc_base.csv`; the picked document is remembered for next time.
    val exportLauncher = rememberLauncherForActivityResult(
        PersistableCreateDocument(),
    ) { uri ->
        if (uri == null) {
            report("Выгрузка отменена")
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = runCatching {
                writeBaseTo(uri)
                // Persist the grant: without it the write permission is gone
                // after a reboot and the picker would have to be shown again.
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            report(
                result.fold(
                    onSuccess = {
                        settings.setExportUri(uri.toString())
                        settings.setLastExportAt(System.currentTimeMillis())
                        "База выгружена"
                    },
                    onFailure = { "Не удалось выгрузить: ${it.message}" },
                ),
            )
        }
    }

    // «Выгрузить базу»: silently overwrite the remembered file, or ask for one
    // on the very first export.
    val exportDatabase: () -> Unit = {
        val saved = exportUri?.toUri()
        if (saved == null) {
            exportLauncher.launch(RecipeCsv.EXPORT_FILE_NAME)
        } else {
            scope.launch {
                val result = runCatching { writeBaseTo(saved) }
                report(
                    result.fold(
                        onSuccess = {
                            settings.setLastExportAt(System.currentTimeMillis())
                            "База выгружена"
                        },
                        onFailure = {
                            // The file is gone (deleted, moved, permission
                            // revoked) — forget it and let the user pick again.
                            settings.setExportUri(null)
                            "Файл недоступен — выберите его заново"
                        },
                    ),
                )
            }
        }
    }

    // Import: the picker returns any document the user picks; we read it as
    // UTF-8 text and merge it into the base.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            report("Загрузка отменена")
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                } ?: error("файл недоступен")
            }
            report(
                text.fold(
                    onSuccess = { csv ->
                        recipesRepository.import(csv).fold(
                            onSuccess = { result ->
                                // Import merges: recipes not mentioned in the file
                                // stay in the base, so the message says what the
                                // file actually contributed.
                                when {
                                    result.added == 0 && result.changed == 0 ->
                                        "База не изменилась: ${result.unchanged} рецептов"
                                    else -> buildString {
                                        append("База загружена")
                                        if (result.added > 0) append(", новых: ${result.added}")
                                        if (result.changed > 0) append(", изменённых: ${result.changed}")
                                    }
                                }
                            },
                            onFailure = { "Ошибка файла: ${it.message}" },
                        )
                    },
                    onFailure = { "Не удалось прочитать файл: ${it.message}" },
                ),
            )
        }
    }

    // The starting destination of the back stack: the landing screen. Every
    // other screen is reached through one of its three buttons.
    val backStack = rememberNavBackStack(StartKey)

    // The landing screen's «Рецепт» opens the recipe the user looked at last.
    // «База рецептов» goes to the base itself.
    val openRecipeBase: () -> Unit = {
        backStack.clear()
        backStack.add(RecipeBaseKey)
    }
    val openLastRecipe: () -> Unit = {
        lastRecipe?.let { recipe ->
            backStack.clear()
            backStack.add(RecipeDetailKey(recipe.id))
        }
    }

    val drawerState = rememberSkDrawerState()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    ScTheme(textScale = textScale) {
        ScBackground {
            ScNavigationDrawer(
                drawerState = drawerState,
                onEntryClick = { entry ->
                    // Entries without a parent are sections (drawer
                    // destinations are peers, not a hierarchy), so they
                    // replace the whole stack. An entry with [DrawerEntry.under]
                    // is an action on that screen: it is opened on top of it,
                    // and back returns there.
                    backStack.clear()
                    entry.under?.let { backStack.add(it) }
                    backStack.add(entry.key)
                },
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider {
                        entry<StartKey> {
                            StartDestination(
                                lastRecipeTitle = lastRecipe?.title,
                                onRecipeBaseClick = openRecipeBase,
                                onRecipeClick = openLastRecipe,
                                onOptionsClick = {
                                    backStack.clear()
                                    backStack.add(OptionsKey)
                                },
                            )
                        }
                        entry<RecipeBaseKey> {
                            RecipeBaseDestination(
                                recipes = recipes,
                                onMenuClick = openDrawer,
                                onRecipeClick = { recipe ->
                                    // Opening a recipe makes it «the last one»:
                                    // the start screen's «Рецепт» brings it back.
                                    scope.launch { settings.setLastRecipeId(recipe.id) }
                                    backStack.add(RecipeDetailKey(recipe.id))
                                },
                                // «Плюс» в шапке базы — новый рецепт: экран
                                // кладётся поверх базы, назад возвращает к ней.
                                onAddRecipeClick = { backStack.add(RecipeEditorKey) },
                            )
                        }
                        entry<RecipeEditorKey> {
                            RecipeEditorDestination(
                                onBackClick = { backStack.removeLastOrNull() },
                                onSave = { recipe ->
                                    // Новый рецепт пишется в базу сразу и
                                    // заменяет собой редактор: после сохранения
                                    // возвращаться в форму незачем.
                                    scope.launch {
                                        recipesRepository.add(recipe)
                                        backStack.removeLastOrNull()
                                    }
                                },
                            )
                        }
                        entry<RecipeDetailKey> { key ->
                            RecipeDetailDestination(
                                recipe = recipes.firstOrNull { it.id == key.recipeId },
                                onBackClick = { backStack.removeLastOrNull() },
                                // Deleting removes the recipe from the base file,
                                // then steps back: the detail entry it was opened
                                // from has nothing left to show. The «last
                                // recipe» pointer is dropped with it, so the
                                // start screen shows «Рецепт не выбран» rather
                                // than a dead id.
                                onDeleteRecipe = {
                                    scope.launch {
                                        recipesRepository.delete(key.recipeId)
                                        if (lastRecipeId == key.recipeId) {
                                            settings.setLastRecipeId(null)
                                        }
                                        backStack.removeLastOrNull()
                                    }
                                },
                            )
                        }
                        entry<OptionsKey> {
                            OptionsDestination(
                                textScale = textScale,
                                onTextScaleChange = { newScale ->
                                    scope.launch { settings.setTextScale(newScale) }
                                },
                                databaseStatus = databaseStatus,
                                lastExportLabel = if (lastExportAt > 0L) {
                                    "Посл. сохр.: " + formatMoment(lastExportAt)
                                } else {
                                    null
                                },
                                onExportDatabase = exportDatabase,
                                onImportDatabase = {
                                    importLauncher.launch(arrayOf(CSV_MIME, "*/*"))
                                },
                                onMenuClick = openDrawer,
                            )
                        }
                    },
                )
            }
        }
    }
}

/**
 * Date + time of the last export, in the same shape the file name would have:
 * "25.12.2026 10:13". Local time — it is the clock the user sees.
 */
private fun formatMoment(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(Date(millis))
