package com.sc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.components.ImplicitBlurOnImeHide
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.rememberImeBottomPx
import com.sc.app.ui.components.rememberImeVisible
import com.sc.app.ui.components.scBringCursorIntoView
import com.sc.app.ui.model.IngredientDraft
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.model.RecipeDraft
import com.sc.app.ui.model.RecipeUnits
import com.sc.app.ui.model.filterAmountInput
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScFabContainer
import com.sc.app.ui.theme.ScInputBackground
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.textFieldColors

/**
 * «Редактор» — создание нового рецепта.
 *
 * Форма из четырёх блоков, каждый — своя [ScCard]: название, категория
 * (чипы), ингредиенты (строки с удалением, граммовкой и единицей) и описание.
 * Внизу — фиксированная полоса с «Сохранить» и «Отмена».
 *
 * Состояние формы — [RecipeDraft]: сырые строки, которые пользователь набирает.
 * Рецепт собирается только при сохранении ([RecipeDraft.toRecipe]), поэтому
 * недозаполненные строки не мешают, а «Сохранить» просто не нажимается, пока
 * рецепт не готов.
 *
 * Кнопка «Сохранить» спрашивает подтверждение (рецепт пишется в базу
 * безвозвратно), затем отдаёт готовый [Recipe] в [onSave] — запись в файл и
 * возврат на базу делает приложение.
 */
@Composable
fun RecipeEditorScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onSave: (Recipe) -> Unit = {},
) {
    var draft by remember { mutableStateOf(RecipeDraft()) }
    // «Отмена» — это тоже выход; спрашиваем подтверждение, только если
    // в форме что-то уже набрано, чтобы не терять ввод случайным тапом.
    var confirmDiscard by remember { mutableStateOf(false) }
    // «Сохранить» тоже спрашивает: запись в базу — необратимая операция.
    var confirmSave by remember { mutableStateOf(false) }
    // Форма не дозаполнена — показываем вместо всего диалога «Не все поля
    // заполнены».
    var incomplete by remember { mutableStateOf(false) }

    // «Отмена» — стрелка назад в шапке и системный back; оба идут через
    // одну функцию: спрашиваем подтверждение, если в форме что-то уже
    // набрано, чтобы не терять ввод.
    val cancel: () -> Unit = {
        if (draft.isPristine) onBackClick() else confirmDiscard = true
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
    var descriptionValue by remember { mutableStateOf(TextFieldValue("")) }
    var descriptionLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // Сколько снизу закрывает клавиатура (в px) — на столько задрать курсор.
    val imeBottomPx = rememberImeBottomPx()
    // Полная синхронизация: draft.description — источник для сохранения.
    LaunchedEffect(descriptionValue.text) {
        if (draft.description != descriptionValue.text) {
            draft = draft.copy(description = descriptionValue.text)
        }
    }
    // Обратно: если description меняется не из поля (например, восстановление).
    LaunchedEffect(draft.description) {
        if (descriptionValue.text != draft.description) {
            descriptionValue = descriptionValue.copy(text = draft.description)
        }
    }

    // Клавиатура ушла (смахнули, «назад») — снимаем фокус с поля: иначе
    // оставшийся в фокусе инпут держит собственный автодоскролл при каждом
    // перестроении и экран не поднимается вверх вручную.
    ImplicitBlurOnImeHide(imeVisible = imeVisible) { focusManager.clearFocus() }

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
                title = "Новый рецепт",
                onBackClick = cancel,
            )
        },
        // Две круглые кирпичные кнопки в нижнем углу, одна над другой:
        // «Сохранить» — основная, «плюс» — добавить ингредиент.
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(ScDimens.FabGap),
                // Как на «Рецепте»: FAB стоит над системной навигационной
                // полосой, а не под ней.
                modifier = Modifier.navigationBarsPadding(),
            ) {
                AddIngredientFab(
                    onClick = {
                        draft = draft.copy(
                            ingredients = draft.ingredients + IngredientDraft(),
                        )
                    },
                )
                SaveFab(
                    onClick = {
                        if (draft.canSave) confirmSave = true else incomplete = true
                    },
                )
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
            OutlinedTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it) },
                singleLine = true,
                textStyle = ScText.listPositions,
                placeholder = { Text("Наименование рецепта", style = ScText.main) },
                shape = RoundedCornerShape(ScDimens.InputFieldRadius),
                colors = textFieldColors(),
                // Без проверки орфографии: см. ScKeyboardOptions.
                keyboardOptions = ScKeyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            )

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Категория — ряд чипов в точности как на «Базе рецептов»:
            // скролл тянется во всю ширину до краёв экрана (поэтому
            // инсет у него свой, а не от Column), иначе чипы при
            // прокрутке упираются в границу, а не в сам край экрана.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = ScDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
            ) {
                RecipeCategories.forEach { name ->
                    ScPressSurface(
                        selected = name == draft.category,
                        onClick = {
                            // Повторный тап по выбранному чипу снимает
                            // выбор: категория необязательна, пока
                            // рецепт не сохраняется.
                            draft = draft.copy(
                                category = if (draft.category == name) null else name,
                            )
                        },
                    ) {
                        ScPressLabel(name)
                    }
                }
            }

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
                            EditorIngredientDivider()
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
                            onRemove = {
                                draft = draft.copy(
                                    ingredients = draft.ingredients.filterIndexed { i, _ ->
                                        i != index
                                    },
                                )
                            },
                        )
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
                BasicTextField(
                    value = descriptionValue,
                    onValueChange = { descriptionValue = it },
                    textStyle = ScText.main,
                    keyboardOptions = ScKeyboardOptions,
                    onTextLayout = { descriptionLayout = it },
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = ScDimens.CardPaddingH,
                            vertical = ScDimens.CardPaddingV,
                        )
                        .scBringCursorIntoView(
                            layout = descriptionLayout,
                            selection = descriptionValue.selection,
                            bottomInset = imeBottomPx,
                        ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = ScInputBackground,
                                    shape = RoundedCornerShape(ScDimens.InputFieldRadius),
                                )
                                .padding(
                                    horizontal = ScDimens.FieldInnerPaddingH,
                                    vertical = ScDimens.FieldInnerPaddingV,
                                ),
                        ) {
                            if (descriptionValue.text.isEmpty()) {
                                Text(
                                    text = "Описание рецепта",
                                    style = ScText.main,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }

            // Место под круглую кнопку «Сохранить»: последний блок не должен
            // уплывать под неё.
            Spacer(Modifier.height(ScDimens.FabScrollGap))
        }
    }

    if (confirmDiscard) {
        ScEditorDialog(
            title = "Отменить изменения?",
            body = "Введённые данные не сохранятся.",
            onDismissRequest = { confirmDiscard = false },
            confirm = "Выйти" to {
                confirmDiscard = false
                onBackClick()
            },
            dismiss = "Продолжить" to { confirmDiscard = false },
        )
    }

    // Неполная форма: простое предупреждение вместо подтверждения сохранения.
    if (incomplete) {
        ScEditorDialog(
            title = "Не все поля заполнены",
            body = "Заполните название, категорию, описание и все ингредиенты.",
            onDismissRequest = { incomplete = false },
            confirm = "Понятно" to { incomplete = false },
            dismiss = "Закрыть" to { incomplete = false },
        )
    }

    // «Сохранить» — тоже вопрос: рецепт уходит в базу без возможности
    // отменить запись.
    if (confirmSave) {
        ScEditorDialog(
            title = "Сохранить рецепт?",
            body = "Рецепт «${draft.title.trim()}» будет добавлен в базу.",
            onDismissRequest = { confirmSave = false },
            confirm = "Сохранить" to {
                confirmSave = false
                draft.toRecipe()?.let(onSave)
            },
            dismiss = "Отмена" to { confirmSave = false },
        )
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
        OutlinedTextField(
            value = draft.name,
            onValueChange = { onChange(draft.copy(name = it)) },
            placeholder = { Text("Ингредиент", style = ScText.main) },
            textStyle = ScText.listPositions,
            shape = RoundedCornerShape(ScDimens.InputFieldRadius),
            colors = textFieldColors(),
            // Без проверки орфографии: см. ScKeyboardOptions.
            keyboardOptions = ScKeyboardOptions,
            maxLines = ScDimens.IngredientNameMaxLines,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScDimens.EditorChipGap),
        ) {
            OutlinedTextField(
                value = draft.amount,
                // То же правило, что у граммовки на «Рецепте»: цифры,
                // ≤ 4 цифр, один знак после запятой, знак не принимается.
                onValueChange = {
                    onChange(draft.copy(amount = filterAmountInput(draft.amount, it)))
                },
                placeholder = { Text("0", style = ScText.main) },
                singleLine = true,
                textStyle = ScText.listPositions,
                shape = RoundedCornerShape(ScDimens.InputFieldRadius),
                colors = textFieldColors(),
                // Без проверки орфографии: см. ScKeyboardOptions.
                keyboardOptions = ScKeyboardOptions.copy(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .width(ScDimens.EditorAmountFieldWidth)
                    // Та же высота, что у окна единицы: оба поля — одна строка.
                    .height(ScDimens.EditorFieldHeight),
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
 * Шрифт не жирный: выбранная единица — это значение поля, а не его название.
 */
@Composable
private fun UnitField(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            // Не жирный: значение поля, а не заголовок.
            // Тот же стиль, что у подсказки «Ингредиент»: размер подписи,
            // обычный (не Bold).
            textStyle = ScText.main,
            shape = RoundedCornerShape(ScDimens.InputFieldRadius),
            colors = textFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                // Точная высота поля граммовки — окно единицы той же черты.
                .height(ScDimens.EditorFieldHeight)
                .semantics { contentDescription = "Единица измерения" },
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
 * Пунктир между строками ингредиентов — копия [IngredientDivider] с экрана
 * «Рецепта»: те же токены (толщина, штрих, шаг, отступы).
 */
@Composable
private fun EditorIngredientDivider() {
    val color = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ScDimens.IngredientDividerThickness)
            .drawBehind {
                val dash = ScDimens.IngredientDividerDash.toPx()
                val gap = ScDimens.IngredientDividerGap.toPx()
                val from = ScDimens.IngredientDividerStart.toPx()
                val to = size.width - ScDimens.IngredientDividerEnd.toPx()
                val y = size.height / 2f
                var x = from
                while (x < to) {
                    drawLine(
                        color = color,
                        start = Offset(x, y),
                        end = Offset(minOf(x + dash, to), y),
                        strokeWidth = size.height,
                    )
                    x += dash + gap
                }
            },
    )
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
 */
@Composable
private fun ScEditorDialog(
    title: String,
    body: String,
    onDismissRequest: () -> Unit,
    confirm: Pair<String, () -> Unit>,
    dismiss: Pair<String, () -> Unit>,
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
                    DialogButton(dismiss, Modifier.fillMaxWidth())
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
