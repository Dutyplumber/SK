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
 * одного — вернуть случайно удалённый рецепт. Тап по строке спрашивает
 * подтверждение и восстанавливает рецепт.
 *
 * «Удалён» — это пометка в самой записи (см. [Recipe.deletedAt]): рецепт
 * остаётся в базе и в выгрузке, из выдачи просто выпадает. Корзина — это
 * фильтр по пометке, а `onRestore` её снимает.
 */
@Composable
fun TrashScreen(
    modifier: Modifier = Modifier,
    deletedRecipes: List<Recipe> = emptyList(),
    onBackClick: () -> Unit = {},
    onRestore: (Recipe) -> Unit = {},
) {
    // Рецепт, по которому сейчас открыт диалог «Восстановить?».
    var askRestore by remember { mutableStateOf<Recipe?>(null) }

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
                            onClick = { askRestore = recipe },
                        )
                    }
                    item { Spacer(Modifier.height(ScDimens.ListEndGap)) }
                }
            }
        }
    }

    // Тап по рецепту в корзине — спрашиваем, вернуть ли. Кнопки в столбик,
    // как у всех диалогов приложения.
    askRestore?.let { recipe ->
        ScDialog(onDismissRequest = { askRestore = null }) {
            Text(
                text = "Восстановить рецепт?",
                style = DialogTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Рецепт «${recipe.displayTitle}» вернётся в базу рецептов.",
                style = DialogBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
            ) {
                TrashDialogButton("Восстановить") {
                    askRestore = null
                    onRestore(recipe)
                }
                TrashDialogButton("Отмена") { askRestore = null }
            }
        }
    }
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
