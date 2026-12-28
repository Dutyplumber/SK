package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sc.app.R
import com.sc.app.ui.components.DialogBody
import com.sc.app.ui.components.DialogButtons
import com.sc.app.ui.components.DialogText
import com.sc.app.ui.components.DialogTitle
import com.sc.app.ui.components.ScDialog
import com.sc.app.ui.components.ScNoticeDialog
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.TextScaleStep

/**
 * Разовое сообщение от кнопок базы.
 *
 * [id] делает каждое событие уникальным: один и тот же текст дважды подряд
 * («База выгружена», потом снова «База выгружена») должен показаться дважды,
 * а `LaunchedEffect`, привязанный только к тексту, проглотил бы второе.
 */
data class DatabaseStatus(val id: Long, val message: String)

/**
 * Насколько далеко зашло подтверждение очистки базы: первый вопрос называет
 * последствия, второй переспрашивает коротким «Точно очистить?» — как у
 * удаления рецепта на «Рецепте». Оба диалога закрываются через [None].
 */
private enum class ClearStep { None, First, Second }

/**
 * Шаг подтверждения выхода из авторского режима: два вопроса, как у
 * очистки базы. Первый называет последствия, второй переспрашивает.
 * Всё закрывается через [None].
 */
private enum class LogoutStep { None, First, Second }

/**
 * «Опции» — настройки приложения.
 *
 * Верстка повторяет экран базы рецептов: та же шапка, та же карточка, те же
 * токены отступов, та же приподнятая кнопка.
 */
@Composable
fun OptionsScreen(
    modifier: Modifier = Modifier,
    textScale: TextScaleStep = TextScaleStep.Default,
    onTextScaleChange: (TextScaleStep) -> Unit = {},
    // Уведомление о том, что сейчас происходит с базой: «База выгружена»,
    // «Ошибка файла…». Показывается диалогом с одной кнопкой «OK».
    databaseStatus: DatabaseStatus? = null,
    // Уведомление прочитано (кнопка «OK» или тап снаружи): App гасит статус,
    // иначе при возврате на «Опции» (экран пересоздаётся) оно всплыло бы снова.
    // id — чтобы гасился ровно тот статус, который показали: новое событие
    // могло уже перезаписать его.
    onDatabaseStatusShown: (Long) -> Unit = {},
    lastExportLabel: String? = null,
    // Сколько в базе своих и сколько авторских рецептов — счётчики под
    // заголовком карточки. null — счётчика нет (превью, экран без данных).
    ownCount: Int? = null,
    authorCount: Int? = null,
    onExportDatabase: () -> Unit = {},
    onImportDatabase: () -> Unit = {},
    // Пользователь ввёл новую ссылку на авторскую базу (кнопка «Обновить
    // ссылку»): App разбирает её в id, сохраняет и дальше качает по ней.
    // Синхронизация авторской базы — тихая и идёт при запуске, поэтому
    // кнопок «Проверить новые» / «Загрузить авторскую базу» здесь больше нет.
    onAuthorBaseLink: (String) -> Unit = {},
    // Текущая ссылка на авторскую базу — показывается в карточке и в
    // диалоге «Обновить ссылку», чтобы видно было, на что меняешь.
    authorBaseUrlLabel: String? = null,
    onMenuClick: () -> Unit = {},
    authorMode: Boolean = false,
    onAuthorPassword: (String) -> Unit = {},
    // Выйти из авторского режима (после подтверждения) — App снимает
    // authorMode в настройках.
    onAuthorLogout: () -> Unit = {},
    onClearDatabase: () -> Unit = {},
) {
    // Что ввёл пользователь в поле «Авторский».
    var password by remember { mutableStateOf("") }
    // Режим включился (пароль принят) — поле чистится: пароль больше не
    // нужен, а держать его в поле нельзя — после выхода из режима он стоял
    // бы там готовым к повторному входу в один тап.
    LaunchedEffect(authorMode) {
        if (authorMode) password = ""
    }
    // Очистка базы необратима, поэтому спрашивает дважды — как удаление
    // рецепта на «Рецепте»: первый вопрос называет последствия, второй
    // переспрашивает. Здесь только шаг диалога: саму очистку делает App,
    // экран о хранилище ничего не знает.
    var clearStep by remember { mutableStateOf(ClearStep.None) }
    // Выход из авторского режима тоже спрашивает дважды: без пароля
    // авторские рецепты снова становятся неприкосновенными — правки,
    // удаление и создание авторских рецептов отключаются.
    var logoutStep by remember { mutableStateOf(LogoutStep.None) }

    // Диалог «Обновить ссылку»: открыт ли, что в поле ввода. Отдельного шага
    // подтверждения нет — ввод ссылки сам является подтверждением, а о
    // результате скажет App (уведомлением).
    var linkDialogOpen by remember { mutableStateOf(value = false) }
    var linkValue by remember { mutableStateOf(value = "") }
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "Опции",
                onMenuClick = onMenuClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScDimens.ScreenPadding,
                    vertical = ScDimens.TopGap,
                ),
            verticalArrangement = Arrangement.spacedBy(ScDimens.SectionGap),
        ) {
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Размер текста")

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        TextScaleStep.entries.forEach { step ->
                            OptionButton(
                                // Глиф тот же, а размер — свой у каждой ступени: так
                                // кнопка сама показывает «маленький / средний / большой»
                                // текст (см. TextScaleStep.iconSize).
                                iconSize = step.iconSize,
                                selected = step == textScale,
                                onClick = { onTextScaleChange(step) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Шуточная карточка: тёмной темы в приложении нет и не будет.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Тёмная тема")

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "А нет никакой тёмной темы в приложении - нефиг лазить на кухне по ночам!",
                        style = ScText.main,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "База рецептов")

                    Spacer(Modifier.height(2.dp))

                    // Счётчики базы стоят сразу под заголовком: это справка о том,
                    // что в базе сейчас лежит, а не итог действий с файлом.
                    // Сначала общее число рецептов, потом разбивка на своих
                    // и авторских.
                    if ((ownCount != null) && (authorCount != null)) {
                        CounterLine(text = "Всего рецептов: ${ownCount + authorCount}")
                    }
                    if (ownCount != null) {
                        CounterLine(text = "Своих рецептов: $ownCount")
                    }
                    if (authorCount != null) {
                        CounterLine(text = "Авторских рецептов: $authorCount")
                    }

                    // Две команды базы стоят друг под другом, каждая на всю ширину
                    // карточки: это не выбор из равных вариантов (такой ряд —
                    // размер текста выше), а разные действия, и поверхность
                    // во всю ширину — самое простое, куда попасть пальцем.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        DatabaseButton(
                            label = "Выгрузить базу",
                            onClick = onExportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DatabaseButton(
                            label = "Загрузить базу",
                            onClick = onImportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (lastExportLabel != null) {
                            Text(
                                text = lastExportLabel,
                                // Та же роль, что у подписи кнопки, поэтому строка
                                // читается как часть ряда кнопок, а не мелкий шрифт.
                                style = ScText.main,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Авторские рецепты — отдельная карточка: это другая база и другое
            // место (сеть, а не файл на устройстве), и команды у неё свои.
            // «Проверить новые» только сверяет и ничего не пишет — загрузку
            // человек запускает сам, когда увидит, что есть смысл.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Авторские рецепты")

                    Spacer(Modifier.height(2.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        // Авторская база качается сама при запуске — кнопок
                        // «Проверить новые» и «Загрузить авторскую базу»
                        // больше нет. Осталась одна аварийная: если автор
                        // перезалил файл на Диск (новый id) — вставить новую
                        // ссылку, без обновления приложения.
                        DatabaseButton(
                            label = "Обновить ссылку",
                            onClick = {
                                // Поле каждый раз чистое: старая ссылка уже
                                // отработала или не нужна — вставлять новую.
                                linkValue = ""
                                linkDialogOpen = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Какая ссылка стоит сейчас — мелкой справкой под
                        // кнопкой: видно, что подменить. Сокращаем до домена и
                        // конца адреса: полная строка в карточку не влезет.
                        if (authorBaseUrlLabel != null) {
                            Text(
                                text = "Сейчас: " + shortenUrl(authorBaseUrlLabel),
                                style = ScText.main,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Авторский режим: тот, кто знает пароль, становится автором —
            // все его новые рецепты получают метку автора. Остальные видят
            // просто поле ввода без подписей.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Авторский режим")

                    Spacer(Modifier.height(0.dp))

                    if (authorMode) {
                        // Режим включён: та же строка и кнопка «Выйти» —
                        // на случай проверок и неполадок: выйти из режима
                        // обратно в обычного пользователя.
                        Text(
                            text = "Режим автора включён",
                            style = ScText.main,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        DatabaseButton(
                            label = "Выйти",
                            onClick = { logoutStep = LogoutStep.First },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        ScTextField(
                            value = password,
                            onValueChange = { password = it },
                            textStyle = ScText.main,
                            placeholder = "пароль",
                            keyboardType = KeyboardType.Password,
                            contentDescription = "Авторский пароль",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DatabaseButton(
                            label = "Войти",
                            onClick = {
                                // Пустой пароль не отправляем: тогда ошибка —
                                // не про неверный пароль, а про пустое поле.
                                if (password.isNotEmpty()) onAuthorPassword(password)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Очистка базы — последняя карточка: действие необратимое и редкое,
            // ему место в самом низу, подальше от пальца, жмущего «Загрузить».
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Очистка базы")

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "Все рецепты будут удалены из базы.",
                        style = ScText.main,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    DatabaseButton(
                        label = "Очистить базу",
                        onClick = { clearStep = ClearStep.First },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(ScDimens.ListEndGap))
        }
    }

    // Подтверждение очистки — тот же ScDialog, что у удаления рецепта:
    // заголовок-вопрос, тело-предупреждение и две кнопки столбиком.
    // Два шага: сначала говорим, что именно пропадёт, потом переспрашиваем —
    // одним тапом базу не потерять.
    when (clearStep) {
        ClearStep.None -> Unit
        ClearStep.First -> ScDialog(onDismissRequest = { clearStep = ClearStep.None }) {
            DialogText("Очистить базу?", style = DialogTitle)
            DialogText(
                "Все рецепты будут удалены из базы. Вернуть их можно будет " +
                    "только загрузкой из файла или с сервера.",
                style = DialogBody,
            )
            DialogButtons(
                // Не очищает: переходит ко второму, окончательному вопросу.
                confirm = "Очистить" to { clearStep = ClearStep.Second },
                dismiss = "Отмена" to { clearStep = ClearStep.None },
            )
        }
        ClearStep.Second -> ScDialog(onDismissRequest = { clearStep = ClearStep.None }) {
            DialogText("Точно очистить?", style = DialogTitle)
            DialogText(
                "База будет очищена окончательно: все рецепты пропадут.",
                style = DialogBody,
            )
            DialogButtons(
                confirm = "Точно очистить" to {
                    clearStep = ClearStep.None
                    onClearDatabase()
                },
                dismiss = "Отмена" to { clearStep = ClearStep.None },
            )
        }
    }

    // Выход из авторского режима — тоже два вопроса: сначала говорим,
    // что изменится, потом переспрашиваем — одним тапом авторский пароль
    // не потерять.
    when (logoutStep) {
        LogoutStep.None -> Unit
        LogoutStep.First -> ScDialog(onDismissRequest = { logoutStep = LogoutStep.None }) {
            DialogText("Выйти из авторского режима?", style = DialogTitle)
            DialogText(
                "Вы больше не сможете править и удалять авторские рецепты, " +
                    "а новые рецепты будут сохраняться как ваши собственные.",
                style = DialogBody,
            )
            DialogButtons(
                // Не выходит: переходит ко второму, окончательному вопросу.
                confirm = "Выйти" to { logoutStep = LogoutStep.Second },
                dismiss = "Отмена" to { logoutStep = LogoutStep.None },
            )
        }
        LogoutStep.Second -> ScDialog(onDismissRequest = { logoutStep = LogoutStep.None }) {
            DialogText("Точно не автор?", style = DialogTitle)
            DialogText(
                "Авторский режим выключится. Вернуть его можно будет только " +
                    "повторным вводом пароля.",
                style = DialogBody,
            )
            DialogButtons(
                confirm = "Точно выйти" to {
                    logoutStep = LogoutStep.None
                    // Пароль в поле больше не нужен: человек вышел из
                    // режима — иначе при следующем заходе на «Опции»
                    // поле стояло бы заполненным, готовым к повторному
                    // входу в один тап.
                    password = ""
                    onAuthorLogout()
                },
                dismiss = "Отмена" to { logoutStep = LogoutStep.None },
            )
        }
    }

    // Диалог «Обновить ссылку» на авторскую базу. Поле одно, без
    // подтверждения второго шага: вставка новой ссылки и есть подтверждение.
    // Что ссылка распознана и что база переключилась — скажет App.
    if (linkDialogOpen) {
        ScDialog(onDismissRequest = { linkDialogOpen = false }) {
            DialogText("Новая ссылка на базу", style = DialogTitle)
            // Строка «сейчас: …» — чтобы видно было, на что меняешь. Стоит
            // до поля, а не после: потом человек видит уже то, что ввёл.
            if (authorBaseUrlLabel != null) {
                Text(
                    text = "Сейчас: " + shortenUrl(authorBaseUrlLabel),
                    style = ScText.main,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScTextField(
                value = linkValue,
                onValueChange = { linkValue = it },
                textStyle = ScText.main,
                placeholder = "https://drive.google.com/file/d/…",
                contentDescription = "Ссылка на авторскую базу",
                modifier = Modifier.fillMaxWidth(),
            )
            DialogButtons(
                // Пустую ссылку не отправляем: без неё и разбирать нечего.
                confirmEnabled = linkValue.isNotBlank(),
                confirm = "Обновить" to {
                    linkDialogOpen = false
                    onAuthorBaseLink(linkValue.trim())
                },
                dismiss = "Отмена" to { linkDialogOpen = false },
            )
        }
    }

    // Сообщение о судьбе базы — не снекбар внизу между кнопок (его легко не
    // заметить), а такое же предупреждение, как остальные в приложении: одно
    // сообщение и кнопка «OK». Пока висит, затемняет экран; статус живёт в App
    // и гасится этой же кнопкой, чтобы при возврате на «Опции» не всплыл снова.
    databaseStatus?.let { status ->
        ScNoticeDialog(
            text = status.message,
            onClose = { onDatabaseStatusShown(status.id) },
        )
    }
}

/**
 * Заголовок раздела в карточке — та же роль и размер, что у заголовка экрана
 * в шапке, поэтому заголовок карточки читается как раздел экрана, а не как
 * строка списка.
 */
@Composable
private fun CardHeading(text: String) {
    Text(text = text, style = ScText.screenTitle)
}

/**
 * Строка-справка в карточке: «Своих рецептов: 5». Та же роль и тон, что у
 * подписей с датами («Посл. сохр.»), — это такая же справка, а не действие.
 */
@Composable
private fun CounterLine(text: String) {
    Text(
        text = text,
        style = ScText.main,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Одно из действий с базой. Выглядит как [OptionButton], но всегда
 * в «идле»: это команда, а не выбор, поэтому она никогда не остаётся белой
 * после поднятого пальца — белым только вспыхивает, пока нажата.
 *
 * [enabled] = false — команда занята (идёт загрузка авторской базы): подпись
 * приглушается, нажатия глотаются.
 */
@Composable
private fun DatabaseButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ScPressSurface(
        modifier = modifier,
        enabled = enabled,
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.ButtonPaddingV,
        ),
        onClick = onClick,
    ) {
        ScPressLabel(label, enabled = enabled)
    }
}

/**
 * Кнопка выбора размера текста: та же [ScPressSurface], что и у любой нажимаемой
 * поверхности, но вместо подписи — глиф `sc_ic_format_size`, и **размер глифа**
 * разный у трёх ступеней (см. [TextScaleStep.iconSize]) — так кнопка сама
 * обозначает «маленький / средний / большой», без слов.
 *
 * Высота у всех трёх кнопок **одинаковая** ([ScDimens.OptionButtonHeight]) —
 * разной бывает только иконка внутри; иначе ряд плясал бы по высоте.
 *
 * Выбранная — акцентная (тот же тон, что у нажатой поверхности), так что
 * «выбрано» и «нажато» говорят на одном языке.
 */
@Composable
private fun OptionButton(
    iconSize: Dp,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScPressSurface(
        // Высота одна у всех трёх кнопок (по средней ступени), сама иконка —
        // разного размера; поэтому вертикальные отступы — без `ButtonPaddingV`
        // (крупная 30 dp иконка иначе не влезла бы в эту высоту).
        modifier = modifier.height(ScDimens.OptionButtonHeight),
        selected = selected,
        contentPadding = PaddingValues(horizontal = ScDimens.ButtonPaddingH),
        onClick = onClick,
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_format_size),
            // Подпись озвучивается для скринридеров; размер — по ступени.
            contentDescription = "Размер текста",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Сокращает ссылку до читаемой справки: ``drive.google.com/…/1fkZzgNZ…``.
 *
 * Полный URL в карточку не влезет, а видеть надо ровно две вещи: чей это
 * хост и какой файл. Если строка короткая — отдаём как есть.
 */
private fun shortenUrl(url: String): String {
    val noScheme = url.removePrefix("https://").removePrefix("http://")
    if (noScheme.length <= 48) return noScheme
    val host = noScheme.substringBefore('/')
    val tail = noScheme.substringAfterLast('/').substringBefore('?')
    return if (tail.isEmpty()) {
        host + "…"
    } else {
        host + "/…/" + tail.take(12) + if (tail.length > 12) "…" else ""
    }
}

@Preview(showBackground = true, name = "Options", widthDp = 420, heightDp = 900)
@Composable
private fun OptionsPreview() {
    ScTheme {
        OptionsScreen()
    }
}
