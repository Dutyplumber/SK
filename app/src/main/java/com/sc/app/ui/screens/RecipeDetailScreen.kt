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
import androidx.compose.material3.OutlinedTextField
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
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScFabContainer
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.scPressArea
import com.sc.app.ui.theme.textFieldColors

/**
 * «Рецепт» — the recipe detail screen: the ingredient list whose amounts the
 * user can recalculate, the description and the reset button.
 *
 * Recalculation is a *view* concern, not a data one:
 *
 *  - tapping an ingredient's amount opens a dialog to type a new value; the
 *    whole recipe is then recalculated proportionally (the same ratio for every
 *    row) and the edited row gets a pencil on the left;
 *  - every row has a checkbox — an ingredient the user has already put in the
 *    dish is ticked and struck through;
 *  - «Сброс» is disabled while nothing is changed, and, once pressed, asks for
 *    confirmation and puts the original amounts back.
 *
 * [recipe] is the base recipe as stored; nothing is written back. The edits
 * live in this screen's back-stack entry, so leaving it drops them.
 *
 * The three icons on the right of the header are the recipe's own actions:
 * delete (asks for confirmation first), edit and share. Edit and share are
 * placeholders for now — they call [onEditClick] / [onShareClick], which the
 * app wires up when those screens exist.
 */
@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onDeleteRecipe: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
) {
    // All edits are local to the screen: the base is read-only here.
    var state by remember(recipe.id) { mutableStateOf(RecipeState()) }
    var editingIndex by remember(recipe.id) { mutableStateOf<Int?>(null) }
    var readingIndex by remember(recipe.id) { mutableStateOf<Int?>(null) }
    var confirmReset by remember(recipe.id) { mutableStateOf(false) }
    var deleteStep by remember(recipe.id) { mutableStateOf(DeleteStep.None) }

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
                    // The recipe's own actions, right-aligned opposite the name:
                    // delete first, then edit, then share — the order grows from
                    // "the most destructive" to "the most harmless".
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_delete),
                        contentDescription = "Удалить рецепт",
                        onClick = { deleteStep = DeleteStep.First },
                    )
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_edit),
                        contentDescription = "Редактировать рецепт",
                        onClick = onEditClick,
                    )
                    TopBarGap()
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_share),
                        contentDescription = "Поделиться рецептом",
                        onClick = onShareClick,
                    )
                },
            )
        },
        // «Сброс» floats at the bottom right, round, and only exists while
        // there is something to undo.
        floatingActionButton = {
            if (state.hasChanges) {
                ResetFab(onClick = { confirmReset = true })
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

            // One card for the whole ingredient list: the rows are parts of one
            // list, not separate objects.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    recipe.ingredients.forEachIndexed { index, ingredient ->
                        // A solid rule between the rows — the same grey the amount
                        // uses, but a rule rather than a leader: it separates the
                        // ingredients from each other.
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

            // Room for the floating «Сброс»: the list can scroll past the last
            // row so the FAB never covers it.
            Spacer(Modifier.height(ScDimens.FabScrollGap))
        }
    }

    val index = editingIndex
    if (index != null) {
        val ingredient = recipe.ingredients.getOrNull(index)
        if (ingredient != null) {
            AmountDialog(
                ingredient = ingredient,
                state = state,
                onDismiss = { editingIndex = null },
                onConfirm = { newAmount ->
                    val factor = scaleFactorFor(ingredient.amount, newAmount)
                    state = state.copy(
                        scale = factor,
                        // Confirming the same number is not an edit: no pencil
                        // until the amount really differs from the base one.
                        editedIndex = if (factor == 1.0) null else index,
                    )
                    editingIndex = null
                },
            )
        }
    }

    // Tapping an ingredient's name opens it in full: the row cuts it with an
    // ellipsis, and sometimes the whole name has to be readable.
    val readIndex = readingIndex
    if (readIndex != null) {
        val ingredient = recipe.ingredients.getOrNull(readIndex)
        if (ingredient != null) {
            NameDialog(name = ingredient.name, onDismiss = { readingIndex = null })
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

    // Deleting is not undoable and takes the recipe out of the base file, so
    // it asks twice: the first dialog names the recipe, the second repeats the
    // question («Точно удалить?») so a stray tap on «Удалить» cannot drop it.
    when (deleteStep) {
        DeleteStep.None -> Unit
        DeleteStep.First -> ScDialog(onDismissRequest = { deleteStep = DeleteStep.None }) {
            DialogText("Удалить рецепт?", style = DialogTitle)
            DialogText(
                "«${recipe.title}» будет убрана из базы без возможности вернуть.",
                style = DialogBody,
            )
            DialogButtons(
                // Does not delete: moves on to the second, final question.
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
}

/**
 * How far the delete confirmation has got: the first question names the
 * recipe, the second one repeats it in a plain «Точно удалить?». Both dialogs
 * are dismissed by [DeleteStep.None].
 */
private enum class DeleteStep { None, First, Second }

/**
 * The air between two actions on the right of the top bar: the first gap also
 * separates the actions from the bar's right edge.
 */
@Composable
private fun TopBarGap() {
    Spacer(Modifier.width(ScDimens.TopBarActionGap))
}

/** The title of a dialog: the screen title's size and weight. */
private val DialogTitle: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.screenTitle

/** Сообщение в диалоге-предупреждении — роль «Основной». */
private val DialogBody: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.main

/** Dialog buttons: своя роль «Кнопки» — параметры как у «Позиций». */
private val DialogAction: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.buttons

/**
 * Dialog buttons are the darkest text on the surface — the M3 default
 * `primary` is a mid-grey that reads as a hint next to the near-black body.
 */
private val DialogActionColor: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

/**
 * A dialog in the app's own vocabulary: not an M3 `AlertDialog` but a raised
 * [ScCard] floating over a scrim, with the same radius and elevation as every
 * other card.
 *
 * M3's dialog has its own shape (28 dp), its own tonal surface and its own
 * buttons — a second design system inside the app. This one is a card, so it
 * looks like the rest of the screen, and tapping outside or «Отмена» closes it.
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

/** One line of a dialog body — the styles are the caller's choice. */
@Composable
private fun DialogText(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(text = text, style = style, color = color)
}

/**
 * The two buttons at the bottom of a dialog, stacked one above the other.
 *
 * They use the same press language as the rest of the app — a raised surface
 * that sinks and turns white while pressed — and take the full width of the
 * dialog, so both are equally easy to hit whatever the label's length is.
 *
 * [confirmEnabled] = false keeps the confirm surface idle and swallows the
 * press, the way a disabled button behaves.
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
        // Confirm first: it is the action the dialog is about, the way a
        // spreadsheet's dialogs put the primary button on top.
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
 * «Сброс» as a floating round button in the bottom-right corner.
 *
 * It is the same surface as every other control (raised, white when pressed,
 * no ripple) with a circle shape and an icon instead of a word — it appears
 * only when the recipe has been changed.
 *
 * The fill is the muted brick accent ([ScFabContainer]) — the only place in
 * the app that is not grey, and the reason it reads as a button that floats
 * over the page rather than as part of the list.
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
 * Shown when the recipe behind a back-stack entry is gone — an import can drop
 * it while the screen is open.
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
 * One ingredient row inside the list card: checkbox (added or not), the name,
 * the dotted rule, the recalculated amount and, for the row the user typed
 * into, a pencil after the name.
 *
 * The name, the amount and the unit are one text role — the amount reads as
 * part of the ingredient, not as a caption.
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
        // Centred on the row's full height: a two-line name makes the row
        // taller, and the checkbox, the dotted rule and the amount sit in the
        // middle of that height rather than riding the last line.
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
    ) {
        CheckBoxButton(checked = isChecked, onClick = onToggleCheck)

        // The name is capped by width and by lines: at most
        // [ScDimens.IngredientNameMaxWidth] wide, at most
        // [ScDimens.IngredientNameMaxLines] lines, and ellipsised beyond that —
        // one long word never pushes the amount out of the card. Tapping the
        // name opens it in full, since the card cannot show it whole.
        Text(
            text = ingredient.name,
            style = ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
            maxLines = ScDimens.IngredientNameMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = ScDimens.IngredientNameMaxWidth)
                .scPressArea(onClick = onNameClick),
        )

        // The pencil follows the name it belongs to, so the eye reads
        // «name ✎  400 г» — no leader dots: the rows are separated by a rule
        // now, and the amount is pinned to the right edge by the spacer below.
        if (isEdited) {
            Icon(
                painter = painterResource(R.drawable.sc_ic_edit),
                contentDescription = "Граммовка изменена",
                // The same brick as the floating «Сброс»: both are the app's
                // "something was changed here" marks.
                tint = ScFabContainer,
                modifier = Modifier.size(ScDimens.DetailIconSize),
            )
        }

        // Pushes the amount to the right edge of the card.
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
 * The rule between two ingredient rows.
 *
 * A dotted rule: short dashes with a gap as long as a dash, the same colour as
 * the amount text it sits between.
 *
 * The line is inset from both ends by [ScDimens.IngredientDividerStart] and
 * [ScDimens.IngredientDividerEnd] — change those two tokens to move it.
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
                // Where the rule starts (left) and where it has to stop (right).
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
 * Square checkbox in the app's press language: white when ticked.
 *
 * The tick is not the stock Material icon — that one is a hairline stroke and
 * disappears next to the bold ingredient text. It is drawn here as a polyline
 * with a stroke width of its own, so it reads as bold as the row it belongs
 * to. The two arms are given in fractions of the box, so the tick scales with
 * [ScDimens.DetailIconSize].
 */
@Composable
private fun CheckBoxButton(checked: Boolean, onClick: () -> Unit) {
    ScPressSurface(
        selected = checked,
        shape = RoundedCornerShape(ScDimens.ChipRadius),
        onClick = onClick,
        contentPadding = PaddingValues(ScDimens.CheckBoxPadding),
    ) {
        if (checked) {
            val color = MaterialTheme.colorScheme.onSurface
            Canvas(
                modifier = Modifier
                    .size(ScDimens.DetailIconSize)
                    // The tick is content: say it so screen readers announce it.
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
            // An empty box keeps the same size as a ticked one.
            Spacer(Modifier.size(ScDimens.DetailIconSize))
        }
    }
}

/**
 * Shows an ingredient's name in full.
 *
 * A recipe row cuts a long name with an ellipsis, so there has to be a way to
 * read it whole. This is not a form and not a question — just the name, so it
 * has no buttons: a tap outside of it closes it.
 */
@Composable
private fun NameDialog(name: String, onDismiss: () -> Unit) {
    ScDialog(onDismissRequest = onDismiss) {
        DialogText(name, style = DialogTitle)
    }
}

/**
 * Asks for the new amount of one ingredient and shows what the recipe has
 * right now, so the user edits from a known value.
 */
@Composable
private fun AmountDialog(
    ingredient: Ingredient,
    state: RecipeState,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var text by remember(ingredient) {
        mutableStateOf(formatAmount(ingredient.amount))
    }
    // The field is pre-filled with the current amount, but the moment the user
    // taps it the number goes away — so typing a new weight starts from an
    // empty field instead of having to delete the old value first.
    var hadFocus by remember(ingredient) { mutableStateOf(false) }
    val parsed = text.replace(',', '.').trim().toDoubleOrNull()
    val valid = parsed != null && parsed > 0.0

    ScDialog(onDismissRequest = onDismiss) {
        DialogText(ingredient.name, style = DialogTitle)
        DialogText(
            "Сейчас в рецепте: ${ingredient.amountLabel(state.scale)}",
            style = DialogBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DialogText(
            "Сколько ${ingredient.unit} нужно?",
            style = DialogBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = text,
            // The field takes only what a weight can be: digits, at most four of
            // them, one decimal digit, no sign.
            onValueChange = { text = filterAmountInput(text, it) },
            singleLine = true,
            textStyle = DialogBody,
            shape = RoundedCornerShape(ScDimens.InputFieldRadius),
            colors = textFieldColors(),
            // Без проверки орфографии: см. ScKeyboardOptions.
            keyboardOptions = ScKeyboardOptions.copy(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !hadFocus) {
                        hadFocus = true
                        text = ""
                    }
                },
        )
        // The confirm button is dead while the number is not a number.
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
