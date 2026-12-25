package com.sc.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScText

/**
 * Standard list row: a raised [ScCard] with a title, an optional subtitle and
 * an optional trailing value (for example "25 мин").
 *
 * Every list in the app uses this instead of hand-rolling a card, so rows look
 * identical on every screen: same card radius, same paddings, same typography.
 *
 * Без подписи строка остаётся той же высоты, что и с подписью: место под
 * вторую строку сохраняется, а заголовок центрируется по всей высоте строки.
 */
@Composable
fun ScListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
) {
    ScCard(modifier = modifier.fillMaxWidth(), onClick = onClick, containerColor = containerColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ScDimens.CardPaddingH,
                    vertical = ScDimens.CardPaddingV,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (subtitle != null) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        // Bold: the item name is the primary thing a row shows.
                        style = ScText.itemTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = ScText.itemSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                SingleLineTitle(title = title, modifier = Modifier.weight(1f))
            }
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = ScText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Заголовок без подписи: строка той же высоты, что и двустрочная карточка,
 * но текст стоит ровно по её центру, а не у верхней кромки.
 *
 * Двухстрочная строка = высота заголовка + высота подписи. Здесь заголовок
 * рисуется по центру этой суммы: сдвиг на половину разницы строк.
 */
@Composable
private fun SingleLineTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val titleLinePx = with(density) { ScText.itemTitle.lineHeight.toPx() }
    val subtitleLinePx = with(density) { ScText.itemSubtitle.lineHeight.toPx() }

    Layout(
        modifier = modifier,
        content = {
            Text(
                text = title,
                // Bold: the item name is the primary thing a row shows.
                style = ScText.itemTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(
            constraints.copy(minHeight = 0),
        )
        // Высота прежней двустрочной карточки; заголовок садится по центру.
        val total = (titleLinePx + subtitleLinePx).toInt()
        val y = ((total - placeable.height) / 2).coerceAtLeast(0)
        layout(placeable.width, maxOf(total, placeable.height)) {
            placeable.placeRelative(0, y)
        }
    }
}
