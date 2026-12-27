package com.sc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.components.DialogText
import com.sc.app.ui.components.DialogTitle
import com.sc.app.ui.components.ImplicitBlurOnImeHide
import com.sc.app.ui.components.ScDashedDivider
import com.sc.app.ui.components.ScDialog
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.ScTopBarAction
import com.sc.app.ui.components.rememberImeBottomPx
import com.sc.app.ui.components.rememberImeVisible
import com.sc.app.ui.components.scBringCursorIntoView
import com.sc.app.ui.components.scBringIntoViewOnFocus
import com.sc.app.ui.model.IngredientDraft
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.model.RecipeDraft
import com.sc.app.ui.model.RecipeUnits
import com.sc.app.ui.model.filterAmountInput
import com.sc.app.ui.model.parseSharedRecipe
import com.sc.app.ui.theme.ScBevelDarkAlphaFab
import kotlinx.coroutines.launch
import com.sc.app.ui.theme.ScBevelLightAlphaFab
import com.sc.app.ui.theme.ScBevelWidthFab
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScFabContainer
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScPlaceholder
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.scFieldWindow

/**
 * «Редактор» — создание нового рецепта и правка существующего.
 *
 * Форма из четырёх блоков, каждый — своя [ScCard]: название, категория
 * (чипы), ингредиенты (строки с удалением, граммовкой и единицей) и описание.
 * Внизу — фиксированная полоса с «Сохранить» и «Отмена».
 *
 * [initialRecipe] = null — новый рецепт (пустая форма, шапка «Новый рецепт»).
 * Не null — правка: форма стартует заполненной данными рецепта (шапка
 * «Редактировать рецепт»), а «изменено ли что-то» считается относительно него
 * же, поэтому «Отмена» без правок уходит без вопроса.
 *
 * [copyOfRecipe] — копия: форма тоже заполнена, но к имени дописано «(копия)»
 * ([RecipeDraft.copyOf]), а сохранение добавляет **новый** рецепт. Это не
 * правка (`isEdits = false`): шапка — «Новый рецепт», а «Отмена» спрашивает
 * подтверждение сразу, потому что форма уже полна данных.
 *
 * Состояние формы — [RecipeDraft]: сырые строки, которые пользователь набирает.
 * Рецепт собирается только при сохранении ([RecipeDraft.toRecipe]), поэтому
 * недозаполненные строки не мешают, а «Сохранить» просто не нажимается, пока
 * рецепт не готов.
 *
 * Кнопка «Сохранить» спрашивает подтверждение (рецепт пишется в базу
 * безвозвратно), затем отдаёт готовый [Recipe] в [onSave] — запись в файл и
 * возврат на базу делает приложение. Если правка меняет название на уже
 * занятое другим рецептом, приложение не сохраняет и поднимает [nameTaken] —
 * форма говорит об этом и просит выбрать другое название ([onNameTakenShown]
 * гасит сообщение).
 */
@Composable
fun RecipeEditorScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onSave: (Recipe) -> Unit = {},
    initialRecipe: Recipe? = null,
    copyOfRecipe: Recipe? = null,
    nameTaken: Boolean = false,
    onNameTakenShown: () -> Unit = {},
) {
    // Форма стартует не с пустого места, когда есть откуда её заполнить:
    //  - [initialRecipe] — режим правки: форма из его данных, сохранение
    //    обновляет этот же рецепт;
    //  - [copyOfRecipe] — копия: форма из его данных + «(копия)» к имени,
    //    а сохранение добавляет **новый** рецепт.
    val initialDraft = remember(initialRecipe, copyOfRecipe) {
        when {
            initialRecipe != null -> RecipeDraft.from(initialRecipe)
            copyOfRecipe != null -> RecipeDraft.copyOf(copyOfRecipe)
            else -> RecipeDraft()
        }
    }
    var draft by remember(initialRecipe, copyOfRecipe) { mutableStateOf(initialDraft) }
    // Правка — только когда правим существующий рецепт; копия — это новый.
    val isEdits: Boolean = initialRecipe != null
    // Что-то поменялось относительно исходного рецепта (или пустой формы).
    // Копия считается «непустой» с самого начала: форма уже заполнена
    // чужими данными, и случайный выход потеряет работу.
    val edited: Boolean = (draft != initialDraft) || (copyOfRecipe != null)
    // «Отмена» — это тоже выход; спрашиваем подтверждение, только если
    // в форме что-то уже набрано, чтобы не терять ввод случайным тапом.
    var confirmDiscard by remember { mutableStateOf(value = false) }
    // «Сохранить» тоже спрашивает: запись в базу — необратимая операция.
    var confirmSave by remember { mutableStateOf(value = false) }
    // Форма не дозаполнена — показываем вместо всего диалога «Не все поля
    // заполнены».
    var incomplete by remember { mutableStateOf(value = false) }
    // В названии остался авторский префикс (asm) — своё предупреждение:
    // сказать «не все поля заполнены» было бы неправдой, поля-то как раз есть.
    var authorMarkInTitle by remember { mutableStateOf(value = false) }
    // Не выбрана категория — тоже своё сообщение: место пустое и не всегда
    // очевидно, что без него сохранение не пройдёт.
    var categoryMissing by remember { mutableStateOf(value = false) }

    // «Отмена» — стрелка назад в шапке и системный back; оба идут через
    // одну функцию: спрашиваем подтверждение, если в форме что-то уже
    // набрано (или изменено относительно исходного рецепта), чтобы не терять ввод.
    val cancel: () -> Unit = {
        if (!edited) {
            onBackClick()
        } else {
            confirmDiscard = true
        }
    }
    // Системный back — тот же путь, что у стрелки в шапке. enabled = true
    // всегда: даже на пустой форме мы сами вызываем onBackClick, иначе
    // Navigation 3 снял бы экран со стека мимо нашей логики.
    BackHandler { cancel() }

    // Прокрутка всего экрана — держим её у себя, чтобы при вводе текста
    // доскролливать поле в зону видимости (см. описание ниже).
    val scrollState = rememberScrollState()
    // Клавиатура: пока она открыта, описание доскролливается за курсором.
    // Закрыта — поле не трогаем: можно свободно листать вверх.
    val imeVisible = rememberImeVisible()
    val focusManager = LocalFocusManager.current
    // Поле описания держим как TextFieldValue: нужно знать позицию курсора
    // (чтобы показывать именно его прямоугольник, а не всю карточку).
    // Стартовое значение — из исходного черновика (в правке это текст
    // рецепта): иначе эффект-синхронизатор ниже затёр бы префилл пустой
    // строкой раньше, чем тот успел бы переехать в поле.
    var descriptionValue by remember(initialRecipe, copyOfRecipe) {
        mutableStateOf(TextFieldValue(initialDraft.description))
    }
    var descriptionLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // В фокусе ли описание: только оно и должено крутить экран по курсору —
    // иначе при фокусе в другом поле клавиатура пересчитает [imeBottomPx] и
    // описание утянет экран к себе.
    var descriptionFocused by remember { mutableStateOf(value = false) }
    // Сколько снизу закрывает клавиатура (в px) — на столько задрать курсор.
    val imeBottomPx = rememberImeBottomPx()
    // Полная синхронизация: draft.description — источник для сохранения.
    // Оба эффекта привязаны к initialRecipe, чтобы при смене редактируемого
    // рецепта (повторное открытие редактора) поле перечиталось заново.
    LaunchedEffect(descriptionValue.text, initialRecipe, copyOfRecipe) {
        if (draft.description != descriptionValue.text) {
            draft = draft.copy(description = descriptionValue.text)
        }
    }
    // Обратно: если description меняется не из поля (например, восстановление).
    LaunchedEffect(draft.description, initialRecipe, copyOfRecipe) {
        if (descriptionValue.text != draft.description) {
            descriptionValue = descriptionValue.copy(text = draft.description)
        }
    }

    // Клавиатура ушла (смахнули, «назад») — снимаем фокус с поля: иначе
    // оставшийся в фокусе инпут держит собственный автодоскролл при каждом
    // перестроении и экран не поднимается вверх вручную.
    ImplicitBlurOnImeHide(imeVisible = imeVisible) { focusManager.clearFocus() }

    // «Вставить»: взять текст рецепта из буфера (то, что пришло через
    // «Поделиться») и разобрать его в форму. Пустой буфер — не падение и не
    // тишина: говорим «Буфер обмена пуст».
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pasteFailed by remember { mutableStateOf(value = false) }
    val pasteFromClipboard: () -> Unit = {
        scope.launch {
            val text = clipboard.getClipEntry()
                ?.clipData
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
                .orEmpty()
            if (text.isBlank()) {
                pasteFailed = true
                return@launch
            }
            // Вставка заменяет форму целиком: это «вставить рецепт», а не
            // «добавить строчку».
            val pasted = parseSharedRecipe(text)
            draft = pasted
            descriptionValue = TextFieldValue(pasted.description)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // Клавиатура: экран сжимается над ней — поле ввода и курсор всегда
        // видны; вместе с scScrollIntoView поле едет вместе с текстом.
        // Только ime: остальные системные отступы Scaffold применяет сам,
        // двойной учёт сдвигал содержимое вверх под клавиатурой.
        contentWindowInsets = WindowInsets.ime,
        topBar = {
            ScTopAppBar(
                title = if (isEdits) "Редактировать рецепт" else "Новый рецепт",
                onBackClick = cancel,
                // «Вставить» — иконка-действие справа в шапке, как карандаш /
                // копия / корзина на «Рецепте». Только у нового рецепта:
                // в правке вставка затёрла бы рецепт, который уже есть.
                actions = {
                    if (!isEdits) {
                        ScTopBarAction(
                            painter = painterResource(R.drawable.sc_ic_paste),
                            contentDescription = "Вставить рецепт",
                            onClick = pasteFromClipboard,
                        )
                    }
                },
            )
        },
        // Круглые кирпичные кнопки в нижнем углу, одна над другой:
        // «Сохранить» — основная, «плюс» — добавить ингредиент.
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(ScDimens.FabGap),
                // Как на «Рецепте»: FAB стоит над системной навигационной
                // полосой, а не под ней.
                modifier = Modifier.navigationBarsPadding(),
            ) {
                AddIngredientFab {
                    draft = draft.copy(
                        ingredients = draft.ingredients + IngredientDraft(),
                    )
                }
                SaveFab {
                    if (draft.hasAuthorSuffix) {
                        authorMarkInTitle = true
                    } else if (draft.category == null) {
                        categoryMissing = true
                    } else if (draft.canSave) {
                        confirmSave = true
                    } else {
                        incomplete = true
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState),
        ) {
            Spacer(Modifier.height(ScDimens.TopGap))

            // Название — такое же поле, как на «Базе рецептов»: белое,
            // прямо на градиенте, без карточки под ним.
            ScTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it) },
                // Название рецепта — самая крупная роль шкалы (та же, что
                // заголовок рецепта на «Рецепте»): поле с названием должно
                // читаться как заголовок, а не как обычное поле.
                textStyle = ScText.recipeTitle,
                // Плейсхолдер — обычный размер (main), как у остальных полей:
                // подсказка не должна конкурировать с набранным названием.
                placeholder = "Наименование рецепта",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding)
                    // Поле у верха экрана — при фокусе клавиатура могла бы его
                    // закрыть; просим скролл-контейнер показать его в кадре.
                    .scBringIntoViewOnFocus(),
            )

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Категория — одна карточка с подписью «Категория:» и
            // выбранным значением: тот же вид, что на «Базе рецептов»,
            // только там строка живёт в панели, а здесь — отдельной карточкой
            // между названием и ингредиентами.
            EditorCategoryCard(
                category = draft.category,
                onSelect = { draft = draft.copy(category = it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            )

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Ингредиенты: одна карточка на весь список, строки разделены
            // пунктирным разделителем, как на «Рецепте».
            ScCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = ScDimens.CardPaddingH,
                            vertical = ScDimens.CardPaddingV,
                        ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.EditorFieldGap),
                ) {
                    draft.ingredients.forEachIndexed { index, ingredient ->
                        // Тот же пунктир, что на «Рецепте»: между строками,
                        // начиная со второй.
                        if (index > 0) {
                            ScDashedDivider(
                                startInset = ScDimens.IngredientDividerStart,
                                endInset = ScDimens.IngredientDividerEnd,
                            )
                        }
                        EditorIngredientRow(
                            draft = ingredient,
                            canRemove = draft.ingredients.size > 1,
                            onChange = { updated ->
                                draft = draft.copy(
                                    ingredients = draft.ingredients.toMutableList().also {
                                        it[index] = updated
                                    },
                                )
                            },
                        ) {
                            draft = draft.copy(
                                ingredients = draft.ingredients.filterIndexed { i, _ ->
                                    i != index
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Описание — обычная карточка; экран скроллится целиком.
            // Шрифт — как у подсказки, только чёрный.
            // Курсор описания — держим в кадре по прямоугольнику курсора,
            // а не по карточке (см. scBringCursorIntoView).
            ScCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            ) {
                // BasicTextField, а не OutlinedTextField: нужен TextLayoutResult
                // (onTextLayout), а у TextFieldValue-перегрузки OutlinedTextField
                // в M3 его нет — а без layout не узнать прямоугольник курсора.
                // Перегрузка на TextFieldValue помечена deprecated, но нужна:
                // замена на TextFieldState ломает ручную работу с курсором.
                @Suppress("DEPRECATION")
                BasicTextField(
                    value = descriptionValue,
                    onValueChange = { descriptionValue = it },
                    // Описание — как на «Рецепте»: Main, по ширине,
                    // строки расплюснуты по краям (justify).
                    textStyle = ScText.main.copy(textAlign = TextAlign.Justify),
                    keyboardOptions = ScKeyboardOptions,
                    onTextLayout = { descriptionLayout = it },
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = ScDimens.CardPaddingH,
                            vertical = ScDimens.CardPaddingV,
                        )
                        // Отслеживаем фокус описания: крутить экран по курсору
                        // должно только тогда, когда пользователь реально здесь
                        // (иначе клавиатура из другого поля утягивает экран
                        // сюда).
                        .onFocusChanged { descriptionFocused = it.isFocused }
                        .scBringCursorIntoView(
                            layout = descriptionLayout,
                            selection = descriptionValue.selection,
                            bottomInset = imeBottomPx,
                            focused = descriptionFocused,
                        ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                // Окно с внутренней тенью — общий вид всех полей
                                // ввода (см. [scFieldWindow]).
                                .scFieldWindow(),
                        ) {
                            // Подсказка видна только пока поле пустое и не в
                            // фокусе — как у остальных полей (ScTextField).
                            if (descriptionValue.text.isEmpty() && !descriptionFocused) {
                                Text(
                                    text = "Описание рецепта",
                                    style = ScText.main,
                                    // Тот же тон подсказки, что у ScTextField.
                                    color = ScPlaceholder,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }

            // Место под столбик круглых кнопок («плюс» и «Сохранить»): без него
            // последние строки описания упираются в кнопки и выше не поднимаются.
            // [ScDimens.EditorFabScrollGap] считает две кнопки, зазор между ними
            // и воздух до карточки — обычный [ScDimens.FabScrollGap] рассчитан
            // на одну кнопку «Сброс».
            Spacer(Modifier.height(ScDimens.EditorFabScrollGap))
        }
    }

    if (confirmDiscard) {
        ScEditorDialog(
            title = "Отменить изменения?",
            body = "Введённые данные не сохранятся.",
            // Тап снаружи / «назад» в диалоге — то же, что «Продолжить»: остаёмся.
            onDismissRequest = { confirmDiscard = false },
            confirm = "Выйти" to {
                confirmDiscard = false
                onBackClick()
            },
            dismiss = "Продолжить" to { confirmDiscard = false },
        )
    }

    // Неполная форма: простое предупреждение вместо подтверждения сохранения.
    // Кнопка одна — «Понятно»: сообщение только информирует, второго действия
    // у него нет.
    if (incomplete) {
        ScEditorDialog(
            title = "Не все поля заполнены",
            // Описание не в списке: оно необязательно, рецепт без него
            // сохранится (см. RecipeDraft.toRecipe).
            body = "Заполните название, категорию и хотя бы один ингредиент.",
            onDismissRequest = { incomplete = false },
            confirm = "Понятно" to { incomplete = false },
        )
    }

    // В названии остался авторский префикс — говорим именно про него:
    // «не все поля заполнены» было бы неправдой.
    if (authorMarkInTitle) {
        ScEditorDialog(
            title = "Авторский префикс в названии",
            body = "Удалите из названия авторский префикс (asm), чтобы сохранить рецепт.",
            onDismissRequest = { authorMarkInTitle = false },
            confirm = "Понятно" to { authorMarkInTitle = false },
        )
    }

    // Не выбрана категория — говорим именно про неё: без неё рецепт не
    // сохранить, а поле пустое и не всегда заметно.
    if (categoryMissing) {
        ScEditorDialog(
            title = "Не выбрана категория",
            body = "Выберите категорию рецепта, чтобы его можно было сохранить.",
            onDismissRequest = { categoryMissing = false },
            confirm = "Понятно" to { categoryMissing = false },
        )
    }

    // «Сохранить» — тоже вопрос: рецепт уходит в базу без возможности
    // отменить запись.
    if (confirmSave) {
        ScEditorDialog(
            title = "Сохранить рецепт?",
            body = if (isEdits) {
                "Изменения рецепта «${draft.title.trim()}» будут записаны в базу."
            } else {
                "Рецепт «${draft.title.trim()}» будет добавлен в базу."
            },
            onDismissRequest = { confirmSave = false },
            confirm = "Сохранить" to {
                confirmSave = false
                draft.toRecipe()?.let(onSave)
            },
            dismiss = "Отмена" to { confirmSave = false },
        )
    }

    // Буфер обмена пуст или в нём не текст — «Вставить» ничего не сделает,
    // но и молчать не должно: человек должен понять, почему поле не заполнилось.
    if (pasteFailed) {
        ScEditorDialog(
            title = "Нечего вставлять",
            body = "Скопируйте текст рецепта и попробуйте снова.",
            onDismissRequest = { pasteFailed = false },
            confirm = "Понятно" to { pasteFailed = false },
        )
    }

    // Название занято другим рецептом (только в режиме правки): сохранение
    // отказано, рецепт с таким названием в базе уже есть. Появляется, когда
    // приложение вернуло отказ (nameTaken), — показываем один раз и гасим.
    if (nameTaken) {
        ScEditorDialog(
            title = "Такое название уже есть",
            body = "Рецепт с названием «${draft.title.trim()}» уже есть в базе. " +
                "Выберите другое название.",
            onDismissRequest = { onNameTakenShown() },
            confirm = "Понятно" to { onNameTakenShown() },
            dismiss = "Закрыть" to { onNameTakenShown() },
        )
    }
}

/**
 * Категория рецепта в редакторе: отдельная карточка с подписью
 * «Категория:» и выбранным значением, по тапу — список всех категорий.
 *
 * Раньше здесь был ряд чипов, как на «Базе рецептов» до тех пор, пока и там
 * не появилась такая строка: одна форма на оба экрана — вид знакомый.
 *
 * Пока категория не выбрана, вместо значения стоит плейсхолдер «Не выбрана»
 * серым — по тапу открывается тот же список, выбора нет только до сохранения.
 */
@Composable
private fun EditorCategoryCard(
    category: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(value = false) }

    ScCard(
        modifier = modifier,
        // Нажатие — на всю карточку, как у любого нажимаемого элемента
        // приложения: тень проседает, заливка белеет, без ряби.
        onClick = { open = true },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ScDimens.CardPaddingH,
                    vertical = ScDimens.CardPaddingV,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Категория:",
                style = ScText.listPositions,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(ScDimens.ItemGap))
            Text(
                text = category ?: "Не выбрана",
                style = ScText.listPositions,
                // Выбранное значение — чёрное, плейсхолдер — серый.
                color = if (category != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (open) {
        ScDialog(onDismissRequest = { open = false }) {
            DialogText("Категория", style = DialogTitle)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
            ) {
                RecipeCategories.forEach { name ->
                    ScPressSurface(
                        modifier = Modifier.fillMaxWidth(),
                        selected = name == category,
                        contentPadding = PaddingValues(
                            horizontal = ScDimens.DialogButtonPaddingH,
                            vertical = ScDimens.DialogButtonPaddingV,
                        ),
                        onClick = {
                            open = false
                            onSelect(name)
                        },
                    ) {
                        ScPressLabel(name)
                    }
                }
            }
        }
    }
}

/**
 * Одна строка ингредиента: поле названия, под ним — граммовка, единица
 * измерения и крестик удаления.
 *
 * Название занимает всю ширину строки: крестик стоит не рядом с ним, а во
 * втором ряду, после окна единицы, и поджимает именно единицу. Так длинное
 * название не режется ради кнопки удаления, а единице (короткое «г», «шт»)
 * хватает любой оставшейся ширины.
 */
@Composable
private fun EditorIngredientRow(
    draft: IngredientDraft,
    canRemove: Boolean,
    onChange: (IngredientDraft) -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScDimens.EditorChipGap),
    ) {
        // Имя ингредиента: до трёх строк, если не влезает — окно растёт
        // по высоте вместе с текстом. Во всю ширину — крестик его не теснит.
        ScTextField(
            value = draft.name,
            onValueChange = { onChange(draft.copy(name = it)) },
            placeholder = "Ингредиент",
            textStyle = ScText.listPositions,
            // Имя бывает до трёх строк: однострочным его не делаем.
            singleLine = false,
            maxLines = ScDimens.INGREDIENT_NAME_MAX_LINES,
            // Поле ингредиента легко уезжает за край (их много, и они в
            // середине экрана) — при фокусе просим показать его в кадре.
            modifier = Modifier
                .fillMaxWidth()
                .scBringIntoViewOnFocus(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScDimens.EditorChipGap),
        ) {
            ScTextField(
                value = draft.amount,
                // То же правило, что у граммовки на «Рецепте»: цифры,
                // ≤ 4 цифр, один знак после запятой, знак не принимается.
                onValueChange = {
                    onChange(draft.copy(amount = filterAmountInput(draft.amount, it)))
                },
                placeholder = "0",
                textStyle = ScText.listPositions,
                // Граммовка — число, так что и клавиатура числовая (как у
                // AmountDialog на «Рецепте»): буквенная здесь только мешала.
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier
                    .width(ScDimens.EditorAmountFieldWidth)
                    .scBringIntoViewOnFocus(),
            )
            UnitField(
                selected = draft.unit,
                options = RecipeUnits,
                onSelect = { unit -> onChange(draft.copy(unit = unit)) },
                modifier = Modifier.weight(1f),
            )
            // Крестик — в одном ряду с граммовкой и единицей: поджимает
            // единицу, а не название.
            if (canRemove) {
                RemoveButton(onRemove = onRemove)
            }
        }
    }
}

/**
 * Единица измерения в строке ингредиента: обычное белое окно поля ввода
 * (`textFieldColors()`), по тапу — наш диалог с вариантами кнопками (как
 * предупреждения: карточка поверх затемнения, [ScPressSurface] в столбик).
 *
 * Шрифт — как у граммовки рядом: это тоже значение поля, а не его
 * название, поэтому `listPositions` (одна роль с вводимым числом).
 */
@Composable
private fun UnitField(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(value = false) }

    Box(modifier = modifier) {
        ScTextField(
            value = selected,
            onValueChange = {},
            enabled = false,
            // То же, что у граммовки рядом: значение поля.
            textStyle = ScText.listPositions,
            contentDescription = "Единица измерения",
            modifier = Modifier.fillMaxWidth(),
        )
        // `readOnly` само тапы не открывает: прозрачный слой без ripple поверх поля.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { open = true },
        )
    }

    if (open) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
            ScCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    Text(
                        text = "Единица измерения",
                        style = ScText.screenTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
                    ) {
                        options.forEach { option ->
                            ScPressSurface(
                                modifier = Modifier.fillMaxWidth(),
                                selected = option == selected,
                                contentPadding = PaddingValues(
                                    horizontal = ScDimens.DialogButtonPaddingH,
                                    vertical = ScDimens.DialogButtonPaddingV,
                                ),
                                onClick = {
                                    open = false
                                    onSelect(option)
                                },
                            ) {
                                ScPressLabel(option)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Крестик удаления строки: та же голая иконка, что у действий в шапке, но
 * внутри формы — с [ScDimens.EditorIconSize] и тач-целью по размеру иконки
 * (строка и так плотная, отдельный 48 dp квадрат вытолкнул бы поля).
 */
@Composable
private fun RemoveButton(onRemove: () -> Unit) {
    ScPressSurface(
        shape = RoundedCornerShape(ScDimens.ChipRadius),
        contentPadding = PaddingValues(ScDimens.EditorDeletePadding),
        onClick = onRemove,
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_close),
            contentDescription = "Удалить ингредиент",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(min = ScDimens.EditorIconSize),
        )
    }
}

/**
 * «Сохранить» — круглая кирпичная [ScPressSurface], точно как «Сброс» на
 * «Рецепте»: [ScFabContainer], [CircleShape], иконка-галочка вместо слова.
 *
 * Кнопка всегда активна: сама решает — открыть подтверждение или сказать
 * «Не все поля заполнены» (см. [RecipeEditorScreen]).
 */
@Composable
private fun SaveFab(onClick: () -> Unit) {
    ScPressSurface(
        shape = CircleShape,
        onClick = onClick,
        containerColor = ScFabContainer,
        // Фаска кирпичной кнопки: светлая грань приглушена, тёмная усилена —
        // на насыщенной заливке обычная белая давала бы яркий нимб.
        bevelLightAlpha = ScBevelLightAlphaFab,
        bevelDarkAlpha = ScBevelDarkAlphaFab,
        bevelWidth = ScBevelWidthFab,
        contentPadding = PaddingValues(ScDimens.FabPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_check),
            contentDescription = "Сохранить",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(ScDimens.FabIconSize),
        )
    }
}

/**
 * «Плюс» — добавить строку ингредиента: та же круглая кирпичная кнопка, что и
 * «Сохранить», стоит над ней.
 */
@Composable
private fun AddIngredientFab(onClick: () -> Unit) {
    ScPressSurface(
        shape = CircleShape,
        onClick = onClick,
        containerColor = ScFabContainer,
        // Фаска кирпичной кнопки: светлая грань приглушена, тёмная усилена —
        // на насыщенной заливке обычная белая давала бы яркий нимб.
        bevelLightAlpha = ScBevelLightAlphaFab,
        bevelDarkAlpha = ScBevelDarkAlphaFab,
        bevelWidth = ScBevelWidthFab,
        contentPadding = PaddingValues(ScDimens.FabPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_add),
            contentDescription = "Добавить ингредиент",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(ScDimens.FabIconSize),
        )
    }
}

/**
 * Диалог редактора: тот же вид, что у диалогов «Рецепта» — карточка поверх
 * затемнения, кнопки друг под другом. Локальная копия (а не ссылка на
 * приватные из RecipeDetailScreen), чтобы экран оставался самодостаточным.
 *
 * [dismiss] необязателен: у сообщения об ошибке (недозаполненная форма) кнопка
 * одна — «Понятно»; там, где нужно два действия (Подтвердить/Отмена), передают
 * пару.
 */
@Composable
private fun ScEditorDialog(
    title: String,
    body: String,
    onDismissRequest: () -> Unit,
    confirm: Pair<String, () -> Unit>,
    dismiss: Pair<String, () -> Unit>? = null,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        ScCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScDimens.ScreenPadding),
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = ScDimens.CardPaddingH,
                    vertical = ScDimens.CardPaddingV,
                ),
                verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
            ) {
                Text(
                    text = title,
                    style = ScText.screenTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = ScText.main,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
                ) {
                    DialogButton(confirm, Modifier.fillMaxWidth())
                    dismiss?.let { DialogButton(it, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

@Composable
private fun DialogButton(pair: Pair<String, () -> Unit>, modifier: Modifier = Modifier) {
    ScPressSurface(
        onClick = pair.second,
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = ScDimens.DialogButtonPaddingH,
            vertical = ScDimens.DialogButtonPaddingV,
        ),
    ) {
        Text(
            pair.first,
            style = ScText.buttons,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true, name = "Recipe editor", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeEditorPreview() {
    ScTheme {
        RecipeEditorScreen()
    }
}
