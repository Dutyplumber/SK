package com.sk.app.ui.components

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
import androidx.compose.ui.text.style.TextOverflow
import com.sk.app.ui.theme.SkCard
import com.sk.app.ui.theme.SkDimens
import com.sk.app.ui.theme.SkText

/**
 * Standard list row: a raised [SkCard] with a title, an optional subtitle and
 * an optional trailing value (for example "25 мин").
 *
 * Every list in the app uses this instead of hand-rolling a card, so rows look
 * identical on every screen: same card radius, same paddings, same typography.
 */
@Composable
fun SkListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
) {
    SkCard(modifier = modifier.fillMaxWidth(), onClick = onClick, containerColor = containerColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = SkDimens.CardPaddingH,
                    vertical = SkDimens.CardPaddingV,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    // Bold: the item name is the primary thing a row shows.
                    style = SkText.itemTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = SkText.itemSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = SkText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
