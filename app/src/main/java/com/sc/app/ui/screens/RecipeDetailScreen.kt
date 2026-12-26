package com.sc.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sc.app.R
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.ScTopBarAction
import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeState
import com.sc.app.ui.model.amountLabel
import com.sc.app.ui.model.filterAmountInput
import com.sc.app.ui.model.formatAmount
import com.sc.app.ui.model.scaleFactorFor
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScCheckBoxIdle
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScFabContainer
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.scPressArea

/**
 * «Рецепт» — экран рецепта: список ингредиентов, граммовки которого
 * пользователь может пересчитать, описание и кнопка сброса.
 *
 * Пересчёт — забота *вида*, а не данных:
 *
 *  - тап по граммовке ингредиента открывает диалог ввода нового значения; дальше
 *    пересчитывается весь рецепт пропорционально (одно и то же отношение для всех
 *    строк), а у изменённой строки слева появляется карандаш;
 *  - у каждой строки есть чекбокс — ингредиент, который пользователь уже положил
 *    в блюдо, отмечен и зачёркнут;
 *  - «Сброс» неактивен, пока ничего не изменено, а при нажатии спрашивает
 *    подтверждение и возвращает исходные граммовки.
 *
 * [recipe] — базовый рецепт как он хранится; обратно ничего не пишется. Правки
 * живут в записи back-stack этого экрана, так что уход с него их теряет.
 *
 * Три иконки справа в шапке — собственные действия рецепта: удалить (сначала
 * спрашивает подтверждение), редактировать и поделиться. Редактирование и
 * «поделиться» пока заглушки — они вызывают [onEditClick] / [onShareClick],
 * которые приложение подключит, когда появятся те экраны.
 */
@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onDeleteRecipe: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
) {
    // Все правки локальны для экрана: база здесь только на чтение.
    var state by remember(recipe.id) { mutableStateOf(RecipeState()) }
    var editingIndex by remember(recipe.id) { mutableStateOf<Int?>(null) }
    var readingIndex by remember(recipe.id) { mutableStateOf<Int?>(null) }
    var confirmReset by remember(recipe.id) { mutableStateOf(value = false) }
    var deleteStep by remember(recipe.id) { mutableStateOf(DeleteStep.None) }
    var confirmCopy by remember(recipe.id) { mutableStateOf(value = false) }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                // Заголовок шапки — название экрана, а не рецепта: в шапке
                // оно такое же, как «База рецептов» / «Опции». Само название
                // рецепта — отдельной карточкой ниже, своим шрифтом.
                title = "Рецепт",
                onBackClick = onBackClick,
                note = if (state.isScaled) "пересчитан" else null,
                actions = {
                    // Действия рецепта справа от названия, слева направо:
                    // редактировать, копировать, шарить, удалить — от самого
                    // безопасного к самому разрушительному (удаление у края).
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_edit),
                        contentDescription = "Редактировать рецепт",
                        onClick = onEditClick,
                    )
                    TopBarGap()
                    // Копия рецепта: форма нового рецепта, заполненная этим,
                    // с «(копия)» в имени. Спрашиваем подтверждение: копия
                    // создаёт ещё один рецепт в базе.
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_copy),
                        contentDescription = "Копировать рецепт",
                        onClick = { confirmCopy = true },
                    )
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_share),
                        contentDescription = "Поделиться рецептом",
                        onClick = onShareClick,
                    )
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_delete),
                        contentDescription = "Удалить рецепт",
                        onClick = { deleteStep = DeleteStep.First },
                    )
                },
            )
        },
        // «Сброс» плавает внизу справа, круглый, и существует только пока
        // есть что откатить.
        floatingActionButton = {
            if (state.hasChanges) {
                ResetFab { confirmReset = true }
            }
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
            // Название рецепта — отдельная карточка под шапкой: в шапке теперь
            // название экрана, а имя рецепта читается здесь, своим шрифтом.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = recipe.title,
                    // Своя роль «Название рецепта»: 25 sp ExtraBold.
                    style = ScText.recipeTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                )
            }

            // Одна карточка на весь список ингредиентов: строки — части одного
            // списка, а не отдельные объекты.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    recipe.ingredients.forEachIndexed { index, ingredient ->
                        // Сплошная черта между строками — того же серого, что и
                        // граммовка, но именно черта, а не выноска: она отделяет
                        // ингредиенты друг от друга.
                        if (index > 0) {
                            IngredientDivider()
                        }
                        IngredientRow(
                            ingredient = ingredient,
                            state = state,
                            isEdited = state.editedIndex == index,
                            isChecked = index in state.checked,
                            onToggleCheck = {
                                state = state.copy(
                                    checked = if (index in state.checked) {
                                        state.checked - index
                                    } else {
                                        state.checked + index
                                    },
                                )
                            },
                            onAmountClick = { editingIndex = index },
                            onNameClick = { readingIndex = index },
                        )
                    }
                }
            }

            if (recipe.description.isNotBlank()) {
                ScCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = recipe.description,
                        // Описание — роль Main (22 sp, SemiBold); текст по
                        // ширине карточки, строки расплюснуты по краям (justify).
                        style = ScText.main.copy(textAlign = TextAlign.Justify),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = ScDimens.CardPaddingH,
                                vertical = ScDimens.CardPaddingV,
                            ),
                    )
                }
            }

            // Место под плавающий «Сброс»: список может прокрутиться за последнюю
            // строку, чтобы FAB её никогда не перекрывал.
            Spacer(Modifier.height(ScDimens.FabScrollGap))
        }
    }

    editingIndex?.let { index ->
        recipe.ingredients.getOrNull(index)?.let { ingredient ->
            AmountDialog(
                ingredient = ingredient,
                onDismiss = { editingIndex = null },
            ) { newAmount ->
                val factor = scaleFactorFor(ingredient.amount, newAmount)
                state = state.copy(
                    scale = factor,
                    // Подтверждение того же числа — не правка: карандаша нет,
                    // пока граммовка действительно не отличается от базовой.
                    editedIndex = if (factor == 1.0) null else index,
                )
                editingIndex = null
            }
        }
    }

    // Тап по имени ингредиента открывает его целиком: строка режет его
    // многоточием, а иногда имя нужно прочитать полностью.
    readingIndex?.let { readIndex ->
        recipe.ingredients.getOrNull(readIndex)?.let { ingredient ->
            NameDialog(name = ingredient.name) { readingIndex = null }
        }
    }

    if (confirmReset) {
        ScDialog(onDismissRequest = { confirmReset = false }) {
            DialogText("Сбросить изменения?", style = DialogTitle)
            DialogText(
                "Граммовки и отметки вернутся к исходным значениям рецепта.",
                style = DialogBody,
            )
            DialogButtons(
                confirm = "Сбросить" to {
                    state = RecipeState()
                    confirmReset = false
                },
                dismiss = "Отмена" to { confirmReset = false },
            )
        }
    }

    // Удаление необратимо и убирает рецепт из файла базы, поэтому оно
    // спрашивает дважды: первый диалог называет рецепт, второй повторяет
    // вопрос («Точно удалить?»), чтобы случайный тап по «Удалить» не мог его уронить.
    when (deleteStep) {
        DeleteStep.None -> Unit
        DeleteStep.First -> ScDialog(onDismissRequest = { deleteStep = DeleteStep.None }) {
            DialogText("Удалить рецепт?", style = DialogTitle)
            DialogText(
                "«${recipe.title}» будет убрана из базы без возможности вернуть.",
                style = DialogBody,
            )
            DialogButtons(
                // Не удаляет: переходит ко второму, окончательному вопросу.
                confirm = "Удалить" to { deleteStep = DeleteStep.Second },
                dismiss = "Отмена" to { deleteStep = DeleteStep.None },
            )
        }
        DeleteStep.Second -> ScDialog(onDismissRequest = { deleteStep = DeleteStep.None }) {
            DialogText("Точно удалить?", style = DialogTitle)
            DialogText(
                "Рецепт «${recipe.title}» пропадёт из базы окончательно.",
                style = DialogBody,
            )
            DialogButtons(
                confirm = "Точно удалить" to {
                    deleteStep = DeleteStep.None
                    onDeleteRecipe()
                },
                dismiss = "Отмена" to { deleteStep = DeleteStep.None },
            )
        }
    }

    // Копирование тоже спрашивает: пользователь попадает в редактор нового
    // рецепта, и в базе может появиться ещё один.
    if (confirmCopy) {
        ScDialog(onDismissRequest = { confirmCopy = false }) {
            DialogText("Копировать рецепт?", style = DialogTitle)
            DialogText(
                "Будет создана копия «${recipe.title}» — она откроется в редакторе новым рецептом.",
                style = DialogBody,
            )
            DialogButtons(
                confirm = "Копировать" to {
                    confirmCopy = false
                    onCopyClick()
                },
                dismiss = "Отмена" to { confirmCopy = false },
            )
        }
    }
}

/**
 * Насколько далеко зашло подтверждение удаления: первый вопрос называет рецепт,
 * второй повторяет его простым «Точно удалить?». Оба диалога закрываются
 * через [DeleteStep.None].
 */
private enum class DeleteStep { None, First, Second }

/**
 * Воздух между двумя действиями справа в шапке: первый зазор заодно
 * отделяет действия от правого края шапки.
 */
@Composable
private fun TopBarGap() {
    Spacer(Modifier.width(ScDimens.TopBarActionGap))
}

/** Заголовок диалога: размер и насыщенность заголовка экрана. */
private val DialogTitle: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.screenTitle

/** Сообщение в диалоге-предупреждении — роль «Основной». */
private val DialogBody: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.main

/** Кнопки диалога: своя роль «Кнопки» — параметры как у «Позиций». */
private val DialogAction: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.buttons

/**
 * Кнопки диалога — самый тёмный текст на поверхности: M3-шный `primary` по
 * умолчанию — средний серый, который рядом с почти чёрным телом читается как подсказка.
 */
private val DialogActionColor: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

/**
 * Диалог на собственном языке приложения: не M3-шный `AlertDialog`, а приподнятая
 * [ScCard], плавающая над затемнением, с тем же радиусом и тенью, что у
 * любой другой карточки.
 *
 * У диалога M3 своя форма (28 dp), своя тональная поверхность и свои кнопки -
 * вторая дизайн-система внутри приложения. Этот — карточка, поэтому выглядит
 * как остальной экран, а тап снаружи или «Отмена» его закрывает.
 */
@Composable
private fun ScDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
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
                content()
            }
        }
    }
}

/** Одна строка тела диалога — стили выбирает вызывающая сторона. */
@Composable
private fun DialogText(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(text = text, style = style, color = color)
}

/**
 * Две кнопки внизу диалога, поставленные одна над другой.
 *
 * Они используют то же поведение нажатия, что и всё приложение, — приподнятая
 * поверхность, которая проседает и белеет при нажатии — и занимают всю ширину
 * диалога, чтобы обе были одинаково легко нажимаемыми при любой длине подписи.
 *
 * [confirmEnabled] = false оставляет поверхность подтверждения в покое и
 * проглатывает нажатие, как ведёт себя выключенная кнопка.
 */
@Composable
private fun DialogButtons(
    confirm: Pair<String, () -> Unit>,
    dismiss: Pair<String, () -> Unit>,
    confirmEnabled: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
    ) {
        // Подтверждение первым: это то действие, ради которого диалог и открыт, —
        // как в диалогах таблиц основная кнопка ставится сверху.
        ScPressSurface(
            onClick = confirm.second,
            enabled = confirmEnabled,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = ScDimens.DialogButtonPaddingH,
                vertical = ScDimens.DialogButtonPaddingV,
            ),
        ) {
            Text(
                confirm.first,
                style = DialogAction,
                color = if (confirmEnabled) {
                    DialogActionColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        ScPressSurface(
            onClick = dismiss.second,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = ScDimens.DialogButtonPaddingH,
                vertical = ScDimens.DialogButtonPaddingV,
            ),
        ) {
            Text(dismiss.first, style = DialogAction, color = DialogActionColor)
        }
    }
}

/**
 * «Сброс» как плавающая круглая кнопка в правом нижнем углу.
 *
 * Это та же поверхность, что и любой другой контрол (приподнятая, белая при
 * нажатии, без рипла), но с круглой формой и иконкой вместо слова — она появляется
 * только когда рецепт изменён.
 *
 * Заливка — приглушённый кирпичный акцент ([ScFabContainer]) — единственное
 * место в приложении, которое не серое, и причина, по которой кнопка читается как
 * плавающая над страницей, а не как часть списка.
 */
@Composable
private fun ResetFab(onClick: () -> Unit) {
    ScPressSurface(
        shape = CircleShape,
        onClick = onClick,
        containerColor = ScFabContainer,
        contentPadding = PaddingValues(ScDimens.FabPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_refresh),
            contentDescription = "Сброс",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(ScDimens.FabIconSize),
        )
    }
}

/**
 * Показывается, когда рецепт за этой записью back-stack исчез — импорт может
 * убрать его, пока экран открыт.
 */
@Composable
fun RecipeNotFoundScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "Рецепт не найден",
                onBackClick = onBackClick,
            )
        },
    ) { padding ->
        Text(
            text = "Рецепт больше нет в базе",
            style = ScText.main,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(padding).padding(
                start = ScDimens.ScreenPadding,
                top = ScDimens.EmptyStateTop,
            ),
        )
    }
}

/**
 * Строка ингредиента внутри карточки списка: чекбокс (добавлен или нет), имя,
 * пунктирная черта, пересчитанная граммовка и, для строки, в которую пользователь
 * ввёл значение, карандаш после имени.
 *
 * Имя, граммовка и единица — одна текстовая роль: граммовка читается как
 * часть ингредиента, а не как подпись.
 */
@Composable
private fun IngredientRow(
    ingredient: Ingredient,
    state: RecipeState,
    isEdited: Boolean,
    isChecked: Boolean,
    onToggleCheck: () -> Unit,
    onNameClick: () -> Unit,
    onAmountClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        // По центру полной высоты строки: имя в две строки делает строку выше, и
        // чекбокс, пунктирная черта и граммовка сидят в середине этой высоты,
        // а не прилеплены к последней строке.
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
    ) {
        CheckBoxButton(checked = isChecked, onClick = onToggleCheck)

        // Имя ограничено по ширине и по числу строк: не шире
        // [ScDimens.IngredientNameMaxWidth], не более
        // [ScDimens.INGREDIENT_NAME_MAX_LINES] строк, а дальше обрезается многоточием —
        // одно длинное слово никогда не вытолкнет граммовку из карточки. Тап по
        // имени открывает его целиком, раз уж карточка не может показать его полностью.
        Text(
            text = ingredient.name,
            style = ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
            maxLines = ScDimens.INGREDIENT_NAME_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = ScDimens.IngredientNameMaxWidth)
                .scPressArea(onClick = onNameClick),
        )

        // Карандаш идёт за именем, которому принадлежит, чтобы глаз читал
        // «имя ✎  400 г» — без выносок точками: строки теперь разделяет черта,
        // а граммовку прижимает к правому краю спейсер ниже.
        if (isEdited) {
            Icon(
                painter = painterResource(R.drawable.sc_ic_edit),
                contentDescription = "Граммовка изменена",
                // Тот же кирпич, что у плавающего «Сброса»: оба — отметки
                // «здесь что-то изменили» в приложении.
                tint = ScFabContainer,
                modifier = Modifier.size(ScDimens.DetailIconSize),
            )
        }

        // Прижимает граммовку к правому краю карточки.
        Spacer(Modifier.weight(1f))

        Text(
            text = ingredient.amountLabel(state.scale),
            style = ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
            modifier = Modifier.scPressArea(onClick = onAmountClick),
        )
    }
}

/**
 * Черта между двумя строками ингредиентов.
 *
 * Пунктирная черта: короткие штрихи с пробелом длиной в штрих, того же цвета,
 * что и текст граммовки, между которым она сидит.
 *
 * Линия отступает от обоих концов на [ScDimens.IngredientDividerStart] и
 * [ScDimens.IngredientDividerEnd] — поменяйте эти два токена, чтобы её сдвинуть.
 */
@Composable
private fun IngredientDivider() {
    val color = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ScDimens.IngredientDividerThickness)
            .drawBehind {
                val dash = ScDimens.IngredientDividerDash.toPx()
                val gap = ScDimens.IngredientDividerGap.toPx()
                // Где черта начинается (слева) и где она должна закончиться (справа).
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
 * Квадратный чекбокс в языке нажатия приложения: белый, когда отмечен.
 *
 * Галочка — не стандартная иконка Material: у той штрих волосяной и теряется рядом
 * с жирным текстом ингредиента. Здесь она нарисована полилинией со своей
 * толщиной штриха, поэтому читается такой же жирной, как и строка, к которой
 * она относится. Два плеча заданы долями от бокса, так что галочка
 * масштабируется вместе с [ScDimens.DetailIconSize].
 */
@Composable
private fun CheckBoxButton(checked: Boolean, onClick: () -> Unit) {
    ScPressSurface(
        selected = checked,
        // Скругление чекбокса своё, не общий ChipShape (см. CheckBoxRadius).
        shape = RoundedCornerShape(ScDimens.CheckBoxRadius),
        onClick = onClick,
        contentPadding = PaddingValues(ScDimens.CheckBoxPadding),
        // Заливка ненажатого чекбокса своя: маленькая квадратная плашка в
        // строке рецепта, ей не обязательно быть в тон общей `surface`.
        containerColor = ScCheckBoxIdle,
        // Тень у чекбокса своя — не как у чипов и кнопок (см. CheckBoxElevation*).
        elevationRaised = ScDimens.CheckBoxElevationRaised,
        elevationPressed = ScDimens.CheckBoxElevationPressed,
    ) {
        if (checked) {
            val color = MaterialTheme.colorScheme.onSurface
            Canvas(
                modifier = Modifier
                    .size(ScDimens.CheckBoxSize)
                    // Галочка — это контент: скажем об этом, чтобы скринридеры о неё объявили.
                    .semantics { contentDescription = "Добавлено" },
            ) {
                val w = size.width
                val h = size.height
                // Плюсик: горизонтальная и вертикальная перекладины по центру.
                // Крылышки короче, чем у стандартного плюса: 0.28..0.72 вместо
                // 0.14..0.86 — тот же штрих, но компактнее.
                val path = Path().apply {
                    // Вертикальная.
                    moveTo(w * 0.5f, h * 0.28f)
                    lineTo(w * 0.5f, h * 0.72f)
                    // Горизонтальная.
                    moveTo(w * 0.28f, h * 0.5f)
                    lineTo(w * 0.72f, h * 0.5f)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = ScDimens.CheckTickStroke.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        } else {
            // Пустой бокс сохраняет тот же размер, что и отмеченный.
            Spacer(Modifier.size(ScDimens.CheckBoxSize))
        }
    }
}

/**
 * Показывает имя ингредиента целиком.
 *
 * Строка рецепта режет длинное имя многоточием, поэтому должен быть способ
 * прочитать его полностью. Это не форма и не вопрос — только имя, поэтому
 * кнопок здесь нет: тап снаружи его закрывает.
 */
@Composable
private fun NameDialog(name: String, onDismiss: () -> Unit) {
    ScDialog(onDismissRequest = onDismiss) {
        DialogText(name, style = DialogTitle)
    }
}

/**
 * Спрашивает новую граммовку одного ингредиента. Старое значение
 * подсказывается прямо в поле ввода (подсказка), чтобы пользователь правил
 * от известного числа.
 */
@Composable
private fun AmountDialog(
    ingredient: Ingredient,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var text by remember(ingredient) {
        mutableStateOf(formatAmount(ingredient.amount))
    }
    // Поле предзаполнено текущей граммовкой, но как только пользователь по нему
    // тапнет — число исчезает, чтобы набор нового веса начинался с пустого
    // поля, а не с удаления старого значения.
    var hadFocus by remember(ingredient) { mutableStateOf(value = false) }
    val parsed = text.replace(',', '.').trim().toDoubleOrNull()
    val valid = (parsed != null) && (parsed > 0.0)

    ScDialog(onDismissRequest = onDismiss) {
        DialogText(ingredient.name, style = DialogTitle)
        DialogText(
            "Введите новое количество:",
            style = DialogBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ScTextField(
            value = text,
            // Поле принимает только то, чем может быть вес: цифры, не больше четырёх,
            // один десятичный знак, без знака.
            onValueChange = { text = filterAmountInput(text, it) },
            // Одна роль на всё поле, как в поиске на «Базе рецептов»:
            // подсказка и вводимое число набраны одним стилем (Позиции).
            textStyle = ScText.listPositions,
            // Пока поле пустое (после фокуса), подсказкой светится старое
            // значение — чёрным.
            placeholder = formatAmount(ingredient.amount),
            placeholderColor = MaterialTheme.colorScheme.onSurface,
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !hadFocus) {
                        hadFocus = true
                        text = ""
                    }
                },
        )
        // Кнопка подтверждения мертва, пока число не число.
        DialogButtons(
            confirm = "Пересчитать" to {
                parsed?.takeIf { valid }?.let(onConfirm)
            },
            dismiss = "Отмена" to onDismiss,
            confirmEnabled = valid,
        )
    }
}

@Preview(showBackground = true, name = "Recipe detail", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeDetailPreview() {
    ScTheme {
        RecipeDetailScreen(
            recipe = Recipe(
                id = "Блины",
                title = "Блины",
                category = "Завтраки",
                ingredients = listOf(
                    Ingredient("Молоко", 500.0, "мл"),
                    Ingredient("Мука", 250.0, "г"),
                    Ingredient("Яйцо", 2.0, "шт"),
                ),
                description = "Взбить яйца с молоком и сахаром, всыпать муку и перемешать.",
            ),
        )
    }
}
