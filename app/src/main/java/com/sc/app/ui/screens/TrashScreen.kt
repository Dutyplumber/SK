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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.ui.components.DialogBody
import com.sc.app.ui.components.DialogText
import com.sc.app.ui.components.DialogTitle
import com.sc.app.ui.components.ScDialog
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.TRASH_TTL_MILLIS
import com.sc.app.ui.model.displayTitle
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * «Корзина» — список удалённых рецептов.
 *
 * Фильтров и поиска нет намеренно: удалённых немного, и экран нужен для
 * одного — вернуть случайно удалённый рецепт. Тап по строке открывает выбор:
 * «Восстановить» (рецепт вернётся в базу) или «Удалить окончательно» (стереть
 * из файла, не дожидаясь месяца).
 *
 * «Удалён» — это пометка в самой записи (см. [Recipe.deletedAt]): рецепт
 * остаётся в базе и в выгрузке, из выдачи просто выпадает. Корзина — это
 * фильтр по пометке, `onRestore` её снимает, а `onDeleteForever` стирает запись.
 */
@Composable
fun TrashScreen(
    modifier: Modifier = Modifier,
    deletedRecipes: List<Recipe> = emptyList(),
    onBackClick: () -> Unit = {},
    onRestore: (Recipe) -> Unit = {},
    onDeleteForever: (Recipe) -> Unit = {},
) {
    // Шаг диалога по выбранному рецепту. Пока он None, рецепта нет — а
    // значит, и диалога: после восстановления или удаления рецепт из списка
    // исчезает, но card остаётся на своём месте, поэтому «что делаем» надо
    // помнить отдельно от текущей строки списка.
    var trashStep by remember { mutableStateOf<TrashStep>(TrashStep.None) }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "Корзина",
                onBackClick = onBackClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (deletedRecipes.isEmpty()) {
                Text(
                    text = "В корзине пусто",
                    style = ScText.main,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = ScDimens.ScreenPadding,
                        top = ScDimens.EmptyStateTop,
                    ),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = ScDimens.ScreenPadding),
                    // Воздух от шапки до первой карточки — тот же, что на
                    // «Базе рецептов».
                    contentPadding = PaddingValues(top = ScDimens.ListTopGap),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ListItemGap),
                ) {
                    items(deletedRecipes, key = { it.id }) { recipe ->
                        TrashListItem(
                            recipe = recipe,
                            onClick = { trashStep = TrashStep.Ask(recipe) },
                        )
                    }
                    item { Spacer(Modifier.height(ScDimens.ListEndGap)) }
                }
            }
        }
    }

    // Тап по рецепту: вернуть или стереть насовсем. Кнопки в столбик, как
    // у всех диалогов приложения.
    val asked = (trashStep as? TrashStep.Ask)?.recipe
    if (asked != null) {
        ScDialog(onDismissRequest = { trashStep = TrashStep.None }) {
            DialogText("Что сделать с рецептом?", style = DialogTitle)
            DialogText(
                "«${asked.displayTitle}» лежит в корзине. Восстановить его " +
                    "в базе или удалить окончательно?",
                style = DialogBody,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
            ) {
                // Мирное действие первым, разрушительное — в середине, отмена
                // внизу: так до последней кнопки не добраться промахом.
                TrashDialogButton("Восстановить") {
                    trashStep = TrashStep.None
                    onRestore(asked)
                }
                TrashDialogButton("Удалить окончательно") {
                    trashStep = TrashStep.Confirm(asked)
                }
                TrashDialogButton("Отмена") { trashStep = TrashStep.None }
            }
        }
    }

    // Окончательное удаление необратимо, поэтому переспрашиваем отдельным
    // диалогом — тем же приёмом, что очистка базы в «Опциях».
    val confirmed = (trashStep as? TrashStep.Confirm)?.recipe
    if (confirmed != null) {
        ScDialog(onDismissRequest = { trashStep = TrashStep.None }) {
            DialogText("Удалить окончательно?", style = DialogTitle)
            DialogText(
                "Рецепт «${confirmed.displayTitle}» исчезнет из базы насовсем — " +
                    "вернуть его будет нечем.",
                style = DialogBody,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
            ) {
                TrashDialogButton("Точно удалить") {
                    trashStep = TrashStep.None
                    onDeleteForever(confirmed)
                }
                TrashDialogButton("Отмена") { trashStep = TrashStep.None }
            }
        }
    }
}

/**
 * Где сейчас подтверждение в «Корзине».
 *
 * [Ask] — если спрашиваем, что делать с рецептом (вернуть или стереть).
 * [Confirm] — если дошли до второго вопроса «точно?». [None] — диалогов нет.
 */
private sealed interface TrashStep {
    data object None : TrashStep
    data class Ask(val recipe: Recipe) : TrashStep
    data class Confirm(val recipe: Recipe) : TrashStep
}

/**
 * Карточка рецепта в корзине: название слева и две подписи справа —
 * когда рецепт удалён и когда он удалится окончательно (через месяц).
 *
 * По [ScCard], а не `ScListItem`: у карточки корзины есть правый столбик
 * с датами, а `ScListItem` рассчитан на один заголовок (и на метку-бейдж).
 */
@Composable
private fun TrashListItem(
    recipe: Recipe,
    onClick: () -> Unit,
) {
    ScCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        bevel = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ScDimens.CardPaddingH,
                    top = ScDimens.ListItemPaddingV,
                    bottom = ScDimens.ListItemPaddingV,
                    end = ScDimens.CardPaddingH,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = recipe.displayTitle,
                style = ScText.listPositions,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Column(
                modifier = Modifier.padding(start = ScDimens.ItemGap),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "Удалён ${formatTrashDate(recipe.deletedAt)}",
                    style = ScText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
                Text(
                    text = "Удалится ${formatTrashDate(recipe.deletedAt + TRASH_TTL_MILLIS)}",
                    style = ScText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Дата удаления / окончательного удаления: «27.12.2026». */
private fun formatTrashDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date(millis))

/** Кнопка диалога корзины: та же [ScPressSurface], что у остальных диалогов. */
@Composable
private fun TrashDialogButton(
    label: String,
    onClick: () -> Unit,
) {
    ScPressSurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = ScDimens.DialogButtonPaddingH,
            vertical = ScDimens.DialogButtonPaddingV,
        ),
    ) {
        Text(
            text = label,
            style = ScText.buttons,
            color = MaterialTheme.colorScheme.onSurface,
            // По центру и при переносе на две строки: длинная подпись
            // («Удалить окончательно») в узком диалоге и на крупном
            // тексте переносится — без выравнивания вторая строка
            // прилипла бы к левому краю кнопки.
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, name = "Trash", widthDp = 420, heightDp = 900)
@Composable
private fun TrashPreview() {
    ScTheme {
        TrashScreen()
    }
}
