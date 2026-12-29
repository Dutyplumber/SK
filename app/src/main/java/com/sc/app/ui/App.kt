package com.sc.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import com.sc.app.data.AUTHOR_BASE_URL
import com.sc.app.data.AuthorBase
import com.sc.app.data.AuthorPassword
import com.sc.app.data.authorBaseUrlFromLink
import com.sc.app.data.MergeResult
import com.sc.app.data.RecipeCsv
import com.sc.app.data.RecipeRepository
import com.sc.app.ui.components.ScNavigationDrawer
import com.sc.app.ui.model.displayTitle
import com.sc.app.ui.model.isAuthorRecipe
import com.sc.app.ui.model.shareText
import com.sc.app.ui.components.rememberSkDrawerState
import com.sc.app.ui.screens.DatabaseStatus
import com.sc.app.ui.screens.OptionsDestination
import com.sc.app.ui.screens.OptionsKey
import com.sc.app.ui.screens.ProductDetailKey
import com.sc.app.ui.screens.ProductDetailScreen
import com.sc.app.ui.screens.ProductsKey
import com.sc.app.ui.screens.ProductsSearchScreen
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
import com.sc.app.ui.theme.ScDimens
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

    // Ссылка на файл авторской базы, если пользователь сам её задал (кнопка
    // «Обновить ссылку» в «Опциях»). null — работает зашитый в код адрес
    // (AUTHOR_BASE_URL). Хранится именно URL (а не id): база — это CSV, он
    // может лежать на любом хостинге.
    val authorBaseUrlSetting by settings.authorBaseUrl.collectAsState(initial = null)
    val authorBaseUrl = authorBaseUrlSetting ?: AUTHOR_BASE_URL

    // Статистика авторской базы для стартового экрана: три возможных
    // исхода синхронизации (нашлось новое / новостей нет / нет связи).
    // `null` — синхронизация ещё идёт; тогда на старте строка
    // «Проверяю авторскую базу…».
    var startStats by remember { mutableStateOf<AuthorStats?>(null) }

    // Сколько раз синхронизация запускалась в этой сессии: начинает тихая
    // при запуске, увеличивается кнопкой «повторить» при «Нет связи
    // с сервером» (см. retryAuthorBase). Счётчик в ключе LaunchedEffect —
    // чтобы повтор действительно пошёл в сеть, а не был проглочен как уже
    // выполненный.
    var authorBaseAttempt by remember { mutableIntStateOf(0) }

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

    // Тихая синхронизация авторской базы при запуске — заменяет прежние
    // кнопки «Проверить новые» / «Загрузить авторскую базу» (их больше нет:
    // пользователь не обслуживает базу, приложение делает это само).
    //
    // Один раз за запуск и без окон: качаем файл по AUTHOR_BASE_URL (или по
    // ссылке, которую задал пользователь) и вливаем слиянием — те же правила,
    // что были у «Загрузить авторскую базу»: авторская база сильнее
    // устройства (удалённые автором пропадают), свои рецепты не трогаются.
    // Новые и изменённые получают метки «новый»/«изменён» (recordAuthorMarks).
    //
    // Ответ уходит в строки статистики на старте, а не в диалог: при удаче —
    // «Новых N / Изменённых M / Удалённых K» или «Авторская база актуальна»,
    // при неудаче — «Нет связи с сервером» (с кнопкой «повторить», см. ниже).
    // authorBaseAttempt в ключе: кнопка «повторить» увеличивает счётчик и тем
    // самым запускает тот же блок заново.
    //
    // authorBaseUrl — тоже ключ: id приходит из DataStore асинхронно, и на
    // первом кадре его ещё нет (collectAsState(initial = null) даёт null, то
    // есть fallback на зашитый AUTHOR_BASE_URL). Без него в ключе тихая
    // синхронизация ушла бы по старому id и больше бы не перезапустилась,
    // когда адрес из настроек доедет.
    LaunchedEffect(recipesRepository, authorBaseAttempt, authorBaseUrl) {
        // Пока идёт — на старте снова «Проверяю авторскую базу…».
        startStats = null
        val loaded = AuthorBase.download(authorBaseUrl)
        loaded.fold(
            onSuccess = { csv ->
                recipesRepository.import(csv).fold(
                    onSuccess = { result ->
                        // Время ставим только после успешного слияния: неудачная
                        // попытка не должна говорить, что база свежая.
                        settings.setLastAuthorSyncAt(System.currentTimeMillis())
                        // Новые — «новый», изменённые — «изменён».
                        recordAuthorMarks(result)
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
        ) { error ->
            // 404 — не «нет связи»: сеть работает, файла по ссылке нет
            // (автор перезалил базу — у файла новый id). На старте своя
            // строка, а не общее «Нет связи с сервером».
            val notFound = (error as? AuthorBase.AuthorBaseException)?.notFound == true
            startStats = if (notFound) AuthorStats.NotFound else AuthorStats.NoConnection
        }
    }

    // «Повторить» — кнопка с круглой стрелкой рядом с «Нет связи с сервером»
    // на старте. Бьёт в сервер ещё раз, не заставляя перезапускать
    // приложение: вдруг сеть уже появилась. Больше нигде кнопок у авторской
    // базы нет — только эта.
    val retryAuthorBase: () -> Unit = {
        authorBaseAttempt++
    }

    // «Обновить ссылку»: автор перезалил файл на Диск (новый id) или база
    // переехала на другой хостинг. Человек вставляет ссылку — принимаем
    // **любую**: ссылку Диска переводим в прямую на скачивание, прочую берём
    // как есть (см. authorBaseUrlFromLink). Нечего разбирать (пусто) —
    // говорим, настройки не трогаем.
    val authorBaseLink: (String) -> Unit = { link ->
        val url = authorBaseUrlFromLink(link)
        if (url == null) {
            report("Пустая ссылка")
        } else {
            scope.launch {
                settings.setAuthorBaseUrl(url)
                // После смены ссылки синхронизация перезапустится сама:
                // authorBaseUrl — один из ключей LaunchedEffect.
                report("Ссылка обновлена")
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
                // Ограничение ширины — только в альбомной ориентации:
                // на Android 17 фиксация портрета не работает (sw600dp+ —
                // target 37 игнорирует screenOrientation), поэтому планшет
                // в ландшафте вместо этого получает колонку по центру.
                // В портрете ограничения нет — там экран и так узкий, как
                // у телефона, пусть занимает всю ширину.
                val landscape = LocalConfiguration.current.orientation ==
                    Configuration.ORIENTATION_LANDSCAPE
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
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavDisplay(
                            modifier = Modifier
                                .then(
                                    if (landscape) {
                                        Modifier.widthIn(max = ScDimens.ScreenMaxContentWidth)
                                    } else {
                                        Modifier
                                    },
                                )
                                .fillMaxHeight(),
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
                                    onRetryAuthorBase = retryAuthorBase,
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
                            // Пробный экран: поиск по встроенной базе КБЖУ.
                            entry<ProductsKey> {
                                ProductsSearchScreen(
                                    onMenuClick = openDrawer,
                                    onProductClick = { product ->
                                        backStack.add(ProductDetailKey(product.id))
                                    },
                                )
                            }
                            // Карточка продукта из базы КБЖУ (КБЖУ на 100 г).
                            entry<ProductDetailKey> { key ->
                                ProductDetailScreen(
                                    productId = key.productId,
                                    onBackClick = { backStack.removeLastOrNull() },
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
                                    // Ссылка на авторскую базу: мелкая справка в
                                    // самой карточке (видно, на каком файле сидим)
                                    // и в диалоге «Обновить ссылку» — чтобы видно
                                    // было, на что меняешь.
                                    authorBaseUrlLabel = authorBaseUrl,
                                    onAuthorBaseLink = authorBaseLink,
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
 *
 * Так же отдельно говорится про испорченные строки файла: строка без id, что
 * не похожа на ингредиент (в таблице потерялись кавычки у многострочного
 * описания), отбрасывается, а не прирастает к чужому рецепту — человек должен
 * знать, что часть файла не прочиталась.
 */
private fun mergeMessage(subject: String, result: MergeResult): String {
    val removed = if (result.removed > 0) ", удалено: ${result.removed}" else ""
    val broken = if (result.brokenRows > 0) ", испорчено строк: ${result.brokenRows}" else ""
    return if (result.added == 0 && result.changed == 0 && result.removed == 0) {
        "$subject не изменилась: ${result.unchanged} рецептов$broken"
    } else {
        buildString {
            append("$subject загружена")
            if (result.added > 0) append(", новых: ${result.added}")
            if (result.changed > 0) append(", изменённых: ${result.changed}")
            append(removed)
            append(broken)
        }
    }
}


