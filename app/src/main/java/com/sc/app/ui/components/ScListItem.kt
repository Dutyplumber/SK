package com.sc.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScText

/**
 * Standard list row: a raised [ScCard] with a single title — no subtitle and
 * no trailing value (их убрали: строка показывает только название).
 *
 * Every list in the app uses this instead of hand-rolling a card, so rows look
 * identical on every screen: same card radius, same paddings, same typography.
 */
@Composable
fun ScListItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
) {
    ScCard(modifier = modifier.fillMaxWidth(), onClick = onClick, containerColor = containerColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ScDimens.CardPaddingH,
                    // Свой вертикальный отступ строки списка — крутится отдельно
                    // от остальных карточек (ScDimens.ListItemPaddingV).
                    vertical = ScDimens.ListItemPaddingV,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                // Bold: the item name is the primary thing a row shows.
                style = ScText.listPositions,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
