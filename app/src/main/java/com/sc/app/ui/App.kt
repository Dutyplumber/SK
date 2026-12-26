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
import com.sc.app.data.AuthorPassword
import com.sc.app.data.RecipeCsv
import com.sc.app.data.RecipeRepository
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

/** MIME-тип файла базы рецептов — CSV, общий с любым файловым приложением. */
private const val CSV_MIME = "text/csv"

/**
 * Корень приложения: тема, градиентный фон, меню и граф навигации.
 *
 * Навигация — это [NavDisplay] из Navigation 3: стек возвратов принадлежит
 * приложению ([rememberNavBackStack]), а каждый ключ отображается в контент
 * через [entryProvider]. Добавить экран — значит добавить `@Serializable`-ключ
 * в `screens/Destination.kt`, ветку в `entryProvider` ниже и (если экран
 * доступен из меню) пункт меню.
 *
 * `rememberViewModelStoreNavEntryDecorator()` привязывает `ViewModel` к одной
 * записи стека, поэтому состояние пропадает при её снятии.
 */
@Composable
fun App() {
    // Настройки живут в Preferences DataStore, поэтому выбранный размер текста
    // переживает перезапуск приложения и смерть процесса. Сохранённое значение —
    // единственный источник правды: UI читает его как Flow, а кнопки-опции пишут.
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context.applicationContext) }

    val textScale by settings.textScale.collectAsState(initial = TextScaleStep.Default)
    val scope = rememberCoroutineScope()

    // База рецептов — CSV-файл в приватной папке приложения; репозиторий создаёт
    // его из ассета внутри APK при самом первом запуске.
    val recipesRepository = remember(context) { RecipeRepository(context.applicationContext) }
    val recipes by recipesRepository.recipes.collectAsState()

    LaunchedEffect(recipesRepository) { recipesRepository.load() }

    // Последний результат выгрузки/загрузки; «Опции» показывают его всплывающим
    // сообщением.
    //
    // Обёрнут в статус со свежим id, чтобы то же сообщение, сказанное дважды
    // (две выгрузки подряд), не проглотилось проверкой равенства в эффекте.
    var databaseStatus by remember { mutableStateOf<DatabaseStatus?>(null) }
    var statusId by remember { mutableLongStateOf(0L) }
    val report: (String) -> Unit = { message ->
        statusId++
        databaseStatus = DatabaseStatus(id = statusId, message = message)
    }

    // Когда база последний раз записывалась; из этого строится строка под кнопками.
    val lastExportAt by settings.lastExportAt.collectAsState(initial = 0L)

    // Файл, в который пользователь выгружал последний раз. Запоминается (с
    // persistable-разрешением, которое берём ниже), чтобы «Выгрузить базу» молча
    // перезаписывала тот же файл, а не спрашивала место снова.
    val exportUri by settings.exportUri.collectAsState(initial = null)

    // Рецепт, который пользователь смотрел последним. «Рецепт» на старте открывает
    // его сразу; значение лежит в DataStore, поэтому переживает перезапуск.
    val lastRecipeId by settings.lastRecipeId.collectAsState(initial = null)

    // Показывать ли в «Базе рецептов» авторские рецепты с суффиксом `(asm)`.
    // Переключатель в шапке базы; по умолчанию включён, значение хранится
    // в DataStore и переживает перезапуск.
    val showAsm by settings.showAsm.collectAsState(initial = true)

    // Авторский режим (введён авторский пароль). В нём новые рецепты
    // получают метку автора. Выхода из режима нет: до переустановки приложения.
    val authorMode by settings.authorMode.collectAsState(initial = false)
    // Запомненного рецепта может уже не быть (удалён здесь или снесён загрузкой):
    // тогда открывать нечего, и «Рецепт» говорит именно об этом.
    val lastRecipe = lastRecipeId?.let { id -> recipes.firstOrNull { it.id == id } }
    // Пишет базу в документ, который вернул системный выборщик файлов.
    suspend fun writeBaseTo(uri: Uri) {
        val csv = recipesRepository.export()
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toByteArray(Charsets.UTF_8))
        } ?: error("нет доступа к файлу")
    }

    // Выгрузка: системный выборщик (Файлы, Диск, …) даёт Uri для записи, так что
    // место для базы выбирает пользователь. Предлагаемое имя — `sc_base.csv`;
    // выбранный документ запоминается на следующий раз.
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
                // Закрепляем разрешение: без него право записи теряется после
                // перезагрузки и выборщик пришлось бы показывать снова.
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
                ) { "Не удалось выгрузить: ${it.message}" },
            )
        }
    }

    // «Выгрузить базу»: молча перезаписать запомненный файл, а при самой первой
    // выгрузке — спросить файл.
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
                    ) {
                        // Файла больше нет (удалён, перенесён, разрешение
                        // отозвано) — забываем его и даём выбрать заново.
                        settings.setExportUri(null)
                        "Файл недоступен — выберите его заново"
                    },
                )
            }
        }
    }

    // Загрузка: выборщик возвращает любой выбранный пользователем документ; читаем
    // его как текст UTF-8 и вливаем в базу.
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
                                // Загрузка вливает, а не заменяет: рецепты, которых нет
                                // в файле, остаются в базе, поэтому сообщение говорит,
                                // что файл реально добавил.
                                val untouched = (result.added == 0) && (result.changed == 0)
                                when {
                                    untouched ->
                                        "База не изменилась: ${result.unchanged} рецептов"
                                    else -> buildString {
                                        append("База загружена")
                                        if (result.added > 0) append(", новых: ${result.added}")
                                        if (result.changed > 0) append(", изменённых: ${result.changed}")
                                    }
                                }
                            },
                        ) { "Ошибка файла: ${it.message}" }
                    },
                ) { "Не удалось прочитать файл: ${it.message}" },
            )
        }
    }

    // Стартовая точка стека: экран входа. Все остальные экраны достигаются
    // через одну из его трёх кнопок.
    val backStack = rememberNavBackStack(StartKey)

    // «Рецепт» на старте открывает рецепт, который смотрели последним.
    // «База рецептов» ведёт на саму базу.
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
                    // Пункты без родителя — это разделы (пункты меню — соседи,
                    // а не иерархия), поэтому они заменяют весь стек. Пункт с
                    // [DrawerEntry.under] — действие над тем экраном: он
                    // открывается поверх него, и назад возвращает туда.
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
                                    // Открытый рецепт становится «последним»: «Рецепт»
                                    // на старте возвращает именно к нему.
                                    scope.launch { settings.setLastRecipeId(recipe.id) }
                                    backStack.add(RecipeDetailKey(recipe.id))
                                },
                                showAsm = showAsm,
                                onShowAsmChange = { show ->
                                    scope.launch { settings.setShowAsm(show) }
                                },
                                onAddRecipeClick = {
                                    // «Новый рецепт» — плавающая кнопка внизу
                                    // базы: экран кладётся поверх базы,
                                    // назад возвращает к ней.
                                    backStack.add(RecipeEditorKey())
                                },
                            )
                        }
                        entry<RecipeEditorKey> { key ->
                            // Режим правки: id в ключе — id рецепта (не название).
                            // Если рецепт успели удалить с базы, форма открывается
                            // как новый рецепт (пустая), а не падает.
                            val editing = key.recipeId?.let { id ->
                                recipes.firstOrNull { it.id == id }
                            }
                            // Копия: рецепт-исходник из базы. Она открывается как
                            // новый рецепт (add), а не как правка, поэтому храним
                            // её отдельно от [editing].
                            val copying = key.copyOf?.let { id ->
                                recipes.firstOrNull { it.id == id }
                            }
                            // Название занято другим рецептом — редактор уже
                            // отказал в сохранении; флаг живёт на стеке и
                            // гасится после показа сообщения.
                            var nameTaken by remember(key) { mutableStateOf(value = false) }
                            RecipeEditorDestination(
                                initialRecipe = editing,
                                copyOfRecipe = copying,
                                nameTaken = nameTaken,
                                onNameTakenShown = { nameTaken = false },
                                onBackClick = { backStack.removeLastOrNull() },
                                onSave = { recipe ->
                                    scope.launch {
                                        // Новый рецепт пишется в базу сразу и получает
                                        // свежий id; правка обновляет тот же рецепт на
                                        // месте — его id не меняется.
                                        val saved = if (editing != null) {
                                            recipesRepository.update(
                                                originalId = editing.id,
                                                recipe = recipe,
                                                authorMode = authorMode,
                                            )
                                        } else {
                                            // В авторском режиме новый рецепт
                                            // автоматически получает метку автора.
                                            recipesRepository.add(recipe, author = authorMode)
                                        }
                                        if (saved) {
                                            // id только что сохранённого рецепта: у нового
                                            // его выдал репозиторий, у правленого — старый.
                                            val savedId = editing?.id
                                                ?: recipesRepository.recipes.value
                                                    .lastOrNull()
                                                    ?.takeIf { it.title == recipe.title }
                                                    ?.id
                                            savedId?.let { id ->
                                                // «Последний открытый» должен указывать
                                                // на сохранённый рецепт — иначе «Старт»
                                                // не сможет открыть его кнопкой.
                                                settings.setLastRecipeId(id)
                                                // После сохранения — на экран этого
                                                // же рецепта: форма закрывается, а на
                                                // её месте открывается готовый рецепт.
                                                // Редактор шёл либо поверх «Рецепта»
                                                // (правка и копия), либо поверх
                                                // «Базы» (новый рецепт). Правка и
                                                // копия снимают и старый «Рецепт». Итог
                                                // — [.., База, Рецепт].
                                                backStack.removeLastOrNull()
                                                if ((editing != null) || (copying != null)) {
                                                    backStack.removeLastOrNull()
                                                }
                                                backStack.add(RecipeDetailKey(id))
                                            }
                                        } else {
                                            // Отказ — название занято другим рецептом.
                                            nameTaken = true
                                        }
                                    }
                                },
                            )
                        }
                        entry<RecipeDetailKey> { key ->
                            RecipeDetailDestination(
                                recipe = recipes.firstOrNull { it.id == key.recipeId },
                                authorMode = authorMode,
                                onBackClick = { backStack.removeLastOrNull() },
                                // Карандаш в шапке — редактор этого же
                                // рецепта, положенный поверх него: назад
                                // возвращает на «Рецепт», уже с новыми данными.
                                onEditClick = {
                                    backStack.add(RecipeEditorKey(key.recipeId))
                                },
                                // Копировать — редактор нового рецепта, заполненный
                                // этим; в имени будет «(копия)».
                                onCopyClick = {
                                    backStack.add(RecipeEditorKey(copyOf = key.recipeId))
                                },
                                // Удаление убирает рецепт из файла базы, а затем
                                // отступает назад: записи, из которой его открыли,
                                // больше нечего показывать. Указатель на «последний
                                // рецепт» сбрасывается вместе с ним, поэтому старт
                                // показывает «Рецепт не выбран», а не мёртвый id.
                                onDeleteRecipe = {
                                    scope.launch {
                                        recipesRepository.delete(
                                            recipeId = key.recipeId,
                                            authorMode = authorMode,
                                        )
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
                                authorMode = authorMode,
                                onAuthorPassword = { password ->
                                    if (AuthorPassword.isAuthorPassword(password)) {
                                        // Верный пароль — включаем авторский режим
                                        // навсегда (до переустановки приложения).
                                        scope.launch { settings.setAuthorMode(enabled = true) }
                                        report("Режим автора включён")
                                    } else {
                                        report("Неверный пароль")
                                    }
                                },
                            )
                        }
                    },
                )
            }
        }
    }
}

/**
 * Дата и время последней выгрузки, в том же виде, что и в имени файла:
 * "25.12.2026 10:13". Местное время — это те часы, которые видит пользователь.
 */
private fun formatMoment(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(Date(millis))
