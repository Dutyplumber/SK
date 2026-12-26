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
 * Стандартная строка списка: приподнятая [ScCard] с одним заголовком — без
 * подзаголовка и без значения справа (их убрали: строка показывает только
 * название).
 *
 * Все списки в приложении используют её вместо самодельных карточек, поэтому
 * строки выглядят одинаково на любом экране: тот же радиус карточки, те же
 * отступы, та же типографика.
 */
@Composable
fun ScListItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
) {
    ScCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = containerColor,
        // Бевел — только у карточек выдачи: строка немного выпуклая,
        // не плоский лист. Остальные карточки пока без него.
        bevel = true,
    ) {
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
                // Жирный: название элемента — главное, что показывает строка.
                style = ScText.listPositions,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
