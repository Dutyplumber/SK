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
import com.sc.app.data.AuthorBase
import com.sc.app.data.AuthorPassword
import com.sc.app.data.MergeResult
import com.sc.app.data.RecipeCsv
import com.sc.app.data.RecipeRepository
import com.sc.app.ui.components.ScNavigationDrawer
import com.sc.app.ui.model.displayTitle
import com.sc.app.ui.model.isAuthorRecipe
import com.sc.app.ui.model.pluralRecipes
import com.sc.app.ui.model.shareText
import com.sc.app.ui.components.rememberSkDrawerState
import com.sc.app.ui.screens.AuthorBaseBusy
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
import com.sc.app.ui.screens.TrashDestination
import com.sc.app.ui.screens.TrashKey
import com.sc.app.ui.screens.AuthorStats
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

    // Загрузка базы: схема читается с диска, а потом из корзины тихо
    // вычищается то, что пролежало больше месяца (TRASH_TTL_MILLIS).
    LaunchedEffect(recipesRepository) {
        recipesRepository.load()
        recipesRepository.purgeTrash()
    }

    // Последний результат выгрузки/загрузки; «Опции» показывают его предупреждением
    // с одной кнопкой «OK».
    //
    // Обёрнут в статус со свежим id, чтобы то же сообщение, сказанное дважды
    // (две выгрузки подряд), не пропало: диалог закрывается по id, и новое
    // событие с тем же текстом не путалось бы со старым.
    var databaseStatus by remember { mutableStateOf<DatabaseStatus?>(null) }
    var statusId by remember { mutableLongStateOf(0L) }
    val report: (String) -> Unit = { message ->
        statusId++
        databaseStatus = DatabaseStatus(id = statusId, message = message)
    }

    // Когда база последний раз записывалась; из этого строится строка под кнопками.
    val lastExportAt by settings.lastExportAt.collectAsState(initial = 0L)

    // Когда авторская база последний раз приходила из сети (0 — никогда).
    val lastAuthorSyncAt by settings.lastAuthorSyncAt.collectAsState(initial = 0L)

    // Чем занята карточка «Авторские рецепты»: сеть одна, и пока идёт запрос,
    // обе её кнопки заняты (см. AuthorBaseBusy).
    var authorBaseBusy by remember { mutableStateOf(AuthorBaseBusy.None) }

    // Результат последней проверки авторской базы — строка в карточке
    // «Авторские рецепты» (над «Посл. обновл.»). Живёт до загрузки базы или
    // следующей проверки: проверка ничего не пишет, и без строки человеку
    // пришлось бы помнить, что она ответила.
    var checkLabel by remember { mutableStateOf<String?>(null) }

    // Статистика авторской базы для стартового экрана: три возможных
    // исхода проверки (нашлось новое / новостей нет / нет связи). `null` —
    // проверка ещё идёт; тогда строк на старте нет.
    var startStats by remember { mutableStateOf<AuthorStats?>(null) }

    // Файл, в который пользователь выгружал последний раз. Запоминается (с
    // persistable-разрешением, которое берём ниже), чтобы «Выгрузить базу» молча
    // перезаписывала тот же файл, а не спрашивала место снова.
    val exportUri by settings.exportUri.collectAsState(initial = null)

    // Рецепт, который пользователь смотрел последним. «Рецепт» на старте открывает
    // его сразу; значение лежит в DataStore, поэтому переживает перезапуск.
    val lastRecipeId by settings.lastRecipeId.collectAsState(initial = null)

    // Метки рецептов, пришедших из авторской базы: «новый» — рецепт появился
    // впервые, «изменён» — содержимое переписала база. Снимаются при первом
    // открытии рецепта (onRecipeClick). Файловая загрузка — свой бэкап —
    // меток не ставит: там пользователь всё знает.
    val newIds by settings.newRecipeIds.collectAsState(initial = emptySet())
    val changedIds by settings.changedRecipeIds.collectAsState(initial = emptySet())

    // Показывать ли в «Базе рецептов» авторские рецепты с суффиксом `(asm)`.
    // Переключатель в шапке базы; по умолчанию включён, значение хранится
    // в DataStore и переживает перезапуск.
    val showAsm by settings.showAsm.collectAsState(initial = true)

    // Авторский режим (введён авторский пароль). В нём новые рецепты
    // получают метку автора, а авторские рецепты можно править и удалять.
    // Выйти можно в «Опциях» кнопкой «Выйти» (с подтверждением).
    val authorMode by settings.authorMode.collectAsState(initial = false)
    // Пишет базу в документ, который вернул системный выборщик файлов.
    suspend fun writeBaseTo(uri: Uri) {
        val csv = recipesRepository.export()
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toByteArray(Charsets.UTF_8))
        } ?: error("нет доступа к файлу")
    }

    // Тихий бэкап: если пользователь когда-то выбрал файл для выгрузки
    // (exportUri есть), перезаписываем его после каждой правки/создания
    // рецепта — без окон и без сообщений. Ошибка молчаливая: файла нет или
    // права отозваны — просто забываем uri, чтобы не ругаться на каждой
    // операции; пользователь выберет файл заново кнопкой «Выгрузить базу».
    //
    // После удаления рецепта бэкап НЕ пишется: так в старом файле остаётся
    // копия удалённого — случайное удаление есть откуда подтянуть.
    val backupQuietly: suspend () -> Unit = {
        val saved = exportUri?.toUri()
        if (saved != null) {
            val written = runCatching { writeBaseTo(saved) }.isSuccess
            if (written) {
                settings.setLastExportAt(System.currentTimeMillis())
            } else {
                settings.setExportUri(null)
            }
        }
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

    // Авторская база принесла рецепты: новые получают метку «новый», изменённые —
    // «изменён», до первого открытия. Заодно из меток выпадают id, которых в
    // базе уже нет. Файловая загрузка сюда не относится: она меток не ставит.
    suspend fun recordAuthorMarks(result: MergeResult) {
        if (result.addedIds.isEmpty() && result.changedIds.isEmpty()) return
        val present = recipesRepository.recipes.value.mapTo(mutableSetOf()) { it.id }
        settings.syncAuthorMarks(
            added = result.addedIds,
            changed = result.changedIds,
            present = present,
        )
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
                                // Метки не трогаем: они про «этот рецепт человек
                                // ещё не видел», а не про последнюю загрузку.
                                // Бэкап рецептов не меняет — снимать нечего;
                                // метка сходит только когда рецепт открыли
                                // (или его удалили, или базу очистили).
                                mergeMessage("База", result)
                            },
                        ) { "Ошибка файла: ${it.message}" }
                    },
                ) { "Не удалось прочитать файл: ${it.message}" },
            )
        }
    }

    // «Проверить новые»: качаем файл и сверяем с базой, но НИЧЕГО не пишем —
    // решает человек, грузить ли. Сравнение — то же слияние (mergeRecipes),
    // только без записи: счётчики те же, а база и файл целы.
    //
    // Про ход проверки окно не говорит: оно висит, пока его не нажмёшь, а
    // ждать тут нечего — карточка и так говорит, что кнопка занята (подпись
    // «Проверяю…», см. AuthorBaseBusy). Результат идёт строкой в карточку,
    // ошибка — окном: там есть что сказать и есть что нажать.
    val checkAuthorBase: () -> Unit = {
        if (authorBaseBusy == AuthorBaseBusy.None) {
            authorBaseBusy = AuthorBaseBusy.Check
            checkLabel = null
            scope.launch {
                val loaded = AuthorBase.download()
                loaded.fold(
                    onSuccess = { csv ->
                        recipesRepository.check(csv).fold(
                            onSuccess = { result -> checkLabel = checkMessage(result) },
                        ) { report("Ошибка авторской базы: ${it.message}") }
                    },
                ) { report("Не удалось получить авторскую базу: ${it.message}") }
                authorBaseBusy = AuthorBaseBusy.None
            }
        }
    }

    // Тихая проверка авторской базы при запуске — для строки/строк статистики
    // на старте.
    //
    // Только раз за запуск и без записи в базу и без окон: ответ — в строку
    // статистики, а не в диалог. Если связаться не вышло (нет сети, сервер
    // молчит, пришёл не наш CSV) — на старте так и написано: «Нет связи
    // с сервером»; молчать нельзя, иначе выглядит, будто проверилось успешно.
    LaunchedEffect(recipesRepository) {
        val loaded = AuthorBase.download()
        loaded.fold(
            onSuccess = { csv ->
                recipesRepository.check(csv).fold(
                    onSuccess = { result ->
                        // Удалённые — тоже новость: если автор убрал рецепты,
                        // база устарела так же, как при новых или изменённых.
                        startStats = if (result.added > 0 || result.changed > 0 || result.removed > 0) {
                            AuthorStats.Fresh(
                                newCount = result.added,
                                changedCount = result.changed,
                                removedCount = result.removed,
                            )
                        } else {
                            AuthorStats.Unchanged(
                                totalCount = recipesRepository.recipes.value.count { !it.isDeleted },
                            )
                        }
                    },
                ) { startStats = AuthorStats.NoConnection }
            },
        ) { startStats = AuthorStats.NoConnection }
    }

    // «Загрузить авторскую базу»: то же слияние, что и у файла, но файл не
    // выбирается вручную, а скачивается по постоянной ссылке (AUTHOR_BASE_URL).
    // Разбор и запись — те же, что у «Загрузить базу», включая правило
    // «слияние, а не замена»: локальные рецепты и правки остаются, пока в
    // пришедшем файле их не переписывают (подробнее — mergeRecipes).
    val downloadAuthorBase: () -> Unit = {
        if (authorBaseBusy == AuthorBaseBusy.None) {
            authorBaseBusy = AuthorBaseBusy.Download
            scope.launch {
                val loaded = AuthorBase.download()
                report(
                    loaded.fold(
                        onSuccess = { csv ->
                            recipesRepository.import(csv).fold(
                                onSuccess = { result ->
                                    // Время ставим только после успешного слияния:
                                    // неудачная попытка не должна говорить, что
                                    // база свежая.
                                    settings.setLastAuthorSyncAt(System.currentTimeMillis())
                                    // База загружена — ответ проверки больше не
                                    // нужен: он про то, чего в базе ещё нет.
                                    checkLabel = null
                                    // Новые — «новый», изменённые — «изменён».
                                    recordAuthorMarks(result)
                                    mergeMessage("Авторская база", result)
                                },
                            ) { "Ошибка авторской базы: ${it.message}" }
                        },
                    ) { "Не удалось получить авторскую базу: ${it.message}" },
                )
                authorBaseBusy = AuthorBaseBusy.None
            }
        }
    }

    // «Очистить базу»: файл переписывается одной шапкой, база становится
    // пустой — как на чистой установке, только без переустановки. Подтверждение
    // спрашивает экран (диалог в «Опциях»), сюда приходит уже согласие.
    val clearDatabase: () -> Unit = {
        scope.launch {
            val cleared = recipesRepository.clear()
            // Указатель на «последний рецепт» и ответ проверки — про базу,
            // которой больше нет; без сброса старт говорил бы о рецепте,
            // которого не существует, а карточка — о «новых» из старой базы.
            settings.setLastRecipeId(null)
            // Метки тоже были про те рецепты — база пуста, метки не нужны.
            settings.clearRecipeMarks()
            checkLabel = null
            report(if (cleared) "База очищена" else "База и так пуста")
        }
    }

    // Стартовая точка стека: экран входа. Все остальные экраны достигаются
    // через одну из его трёх кнопок.
    val backStack = rememberNavBackStack(StartKey)

    // «База рецептов» и «Новый рецепт» ведут из стартовых кнопок; закладка
    // «Старта» — под базой, чтобы «назад» с неё вело на старт, а не в пустой
    // стек (иначе активность уходила бы на рабочий стол).
    val openRecipeBase: () -> Unit = {
        backStack.clear()
        backStack.add(StartKey)
        backStack.add(RecipeBaseKey)
    }
    // «Новый рецепт» — действие с базы, а не раздел: как и пункт шторки с тем
    // же именем, редактор кладётся поверх списка рецептов, и «назад» с него
    // ведёт в «Базу рецептов».
    val openNewRecipe: () -> Unit = {
        backStack.clear()
        backStack.add(StartKey)
        backStack.add(RecipeBaseKey)
        backStack.add(RecipeEditorKey())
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
                                    onRecipeBaseClick = openRecipeBase,
                                    onNewRecipeClick = openNewRecipe,
                                    onMenuClick = openDrawer,
                                    stats = startStats,
                                )
                            }
                            entry<RecipeBaseKey> {
                                RecipeBaseDestination(
                                    recipes = recipes,
                                    onMenuClick = openDrawer,
                                    onRecipeClick = { recipe ->
                                        // Открытый рецепт становится «последним» (кнопка на старте
                                        // его больше не показывает, но запомнить не мешает).
                                        scope.launch {
                                            settings.setLastRecipeId(recipe.id)
                                            // Открыли — метка «новый» с него снимается.
                                            settings.markRecipeSeen(recipe.id)
                                        }
                                        backStack.add(RecipeDetailKey(recipe.id))
                                    },
                                    showAsm = showAsm,
                                    onShowAsmChange = { show ->
                                        scope.launch { settings.setShowAsm(show) }
                                    },
                                    newIds = newIds,
                                    changedIds = changedIds,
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
                                                // Тихий бэкап: если файл выгрузки уже
                                                // выбран, перезапишем его свежей базой
                                                // (без окон, без сообщений).
                                                backupQuietly()
                                                // id только что сохранённого рецепта: у нового
                                                // его выдал репозиторий, у правленого — старый.
                                                val savedId = editing?.id
                                                    ?: recipesRepository.recipes.value
                                                        .lastOrNull()
                                                        ?.takeIf { it.title == recipe.title }
                                                        ?.id
                                                savedId?.let { id ->
                                                    // «Последний открытый» — запомнить рецепт,
                                                    // к которому вёл последний переход.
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
                                    // «Поделиться» — системный диалог отправки: текст
                                    // рецепта (название, ингредиенты, описание) уходит
                                    // в любое приложение, которое умеет принять текст.
                                    onShareClick = {
                                        val recipe = recipes.firstOrNull { it.id == key.recipeId }
                                        if (recipe != null) {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, recipe.displayTitle)
                                                putExtra(Intent.EXTRA_TEXT, recipe.shareText())
                                            }
                                            context.startActivity(
                                                Intent.createChooser(send, "Поделиться рецептом"),
                                            )
                                        }
                                    },
                                    // Удаление убирает рецепт из файла базы, а затем
                                    // отступает назад: записи, из которой его открыли,
                                    // больше нечего показывать. Указатель на «последний
                                    // рецепт» сбрасывается вместе с ним, поэтому старт
                                    // показывает «Рецепт не выбран», а не мёртвый id.
                                    onDeleteRecipe = {
                                        scope.launch {
                                            // Удаление — пометка в базе (рецепт
                                            // уезжает в корзину), а не стирание:
                                            // вернуть его можно оттуда.
                                            recipesRepository.delete(
                                                recipeId = key.recipeId,
                                                authorMode = authorMode,
                                            )
                                            if (lastRecipeId == key.recipeId) {
                                                settings.setLastRecipeId(null)
                                            }
                                            // Из выдачи он пропал — и метка
                                            // «новый» с него долой.
                                            settings.markRecipeSeen(key.recipeId)
                                            backStack.removeLastOrNull()
                                        }
                                    },
                                )
                            }
                            entry<TrashKey> {
                                TrashDestination(
                                    deletedRecipes = recipes.filter { it.isDeleted },
                                    onBackClick = { backStack.removeLastOrNull() },
                                    onRestore = { recipe ->
                                        scope.launch {
                                            recipesRepository.restore(recipe.id)
                                        }
                                    },
                                    // Окончательное удаление из корзины:
                                    // запись стирается из файла целиком, минуя
                                    // месяц ожидания (его даёт purgeTrash).
                                    onDeleteForever = { recipe ->
                                        scope.launch {
                                            recipesRepository.deleteForever(recipe.id)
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
                                    // Уведомление прочитано (кнопка «OK») — гасим статус,
                                    // чтобы при возврате на «Опции» (экран пересоздаётся,
                                    // а статус живёт здесь) то же сообщение не всплыло
                                    // второй раз. Сверка по id: новое событие могло уже
                                    // перезаписать старый статус.
                                    onDatabaseStatusShown = { shownId ->
                                        if (databaseStatus?.id == shownId) {
                                            databaseStatus = null
                                        }
                                    },
                                    // Счётчики базы: «свои» и авторские рецепты — по
                                    // колонке «Автор», как и везде в приложении.
                                    // Удалённые (корзина) не считаются.
                                    ownCount = recipes.count { !it.isAuthorRecipe && !it.isDeleted },
                                    authorCount = recipes.count { it.isAuthorRecipe && !it.isDeleted },
                                    lastExportLabel = if (lastExportAt > 0L) {
                                        "Посл. сохр.: " + formatMoment(lastExportAt)
                                    } else {
                                        null
                                    },
                                    onExportDatabase = exportDatabase,
                                    onImportDatabase = {
                                        importLauncher.launch(arrayOf(CSV_MIME, "*/*"))
                                    },
                                    authorBaseBusy = authorBaseBusy,
                                    onCheckAuthorBase = checkAuthorBase,
                                    onDownloadAuthorBase = downloadAuthorBase,
                                    checkLabel = checkLabel,
                                    lastSyncLabel = if (lastAuthorSyncAt > 0L) {
                                        // Сокращение то же, что у «Посл. сохр.»: строка
                                        // должна влезать в карточку одной строкой.
                                        "Посл. обновл.: " + formatMoment(lastAuthorSyncAt)
                                    } else {
                                        null
                                    },
                                    onMenuClick = openDrawer,
                                    authorMode = authorMode,
                                    onClearDatabase = clearDatabase,
                                    onAuthorPassword = { password ->
                                        if (AuthorPassword.isAuthorPassword(password)) {
                                            // Верный пароль — включаем авторский режим.
                                            scope.launch { settings.setAuthorMode(enabled = true) }
                                            report("Режим автора включён")
                                        } else {
                                            report("Неверный пароль")
                                        }
                                    },
                                    // Выход из авторского режима: экран уже
                                    // переспросил дважды — снимаем флаг.
                                    onAuthorLogout = {
                                        scope.launch { settings.setAuthorMode(enabled = false) }
                                        report("Авторский режим выключен")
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

/**
 * Текст о результате слияния — один и тот же для файла и для авторской базы,
 * различается только слово, которым назван источник ([subject]): «База» или
 * «Авторская база».
 *
 * Загрузка вливает, а не заменяет: свои рецепты пользователя, которых нет
 * в файле, остаются в базе. А вот авторские, которые автор убрал (нет в файле
 * или там «Удалён»), пропадают — про них сообщение и говорит отдельно: иначе
 * рецепты исчезали бы молча.
 */
private fun mergeMessage(subject: String, result: MergeResult): String {
    val removed = if (result.removed > 0) ", удалено: ${result.removed}" else ""
    return if (result.added == 0 && result.changed == 0 && result.removed == 0) {
        "$subject не изменилась: ${result.unchanged} рецептов"
    } else {
        buildString {
            append("$subject загружена")
            if (result.added > 0) append(", новых: ${result.added}")
            if (result.changed > 0) append(", изменённых: ${result.changed}")
            append(removed)
        }
    }
}

/**
 * Строка результата «Проверить новые» в карточке «Авторские рецепты».
 *
 * Говорит две вещи сразу: сколько рецептов всего в базе после слияния
 * (авторская база + свои, без удалённых) и сколько из них база ещё не видела.
 * Ничего не записано — поэтому и слов «загружена» здесь нет (её говорит
 * загрузка), а про «не изменилась» и подавно: проверка отвечает ровно на
 * свой вопрос.
 */
private fun checkMessage(result: MergeResult): String {
    val total = result.recipes.size
    val removed = if (result.removed > 0) ", удалено: ${result.removed}" else ""
    return if (result.added == 0 && result.changed == 0 && result.removed == 0) {
        "Проверено: $total ${pluralRecipes(total)}, новых нет"
    } else {
        buildString {
            append("Проверено: $total ${pluralRecipes(total)}, новых: ${result.added}")
            if (result.changed > 0) append(", изменённых: ${result.changed}")
            append(removed)
        }
    }
}

