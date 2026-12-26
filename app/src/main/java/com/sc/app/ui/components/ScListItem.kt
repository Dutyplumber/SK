package com.sc.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
 *
 * [badge] — короткая метка в правом верхнем углу карточки («новый»,
 * «изменён»). null — метки нет. Заголовок при этом отнимает справа ровно
 * ширину метки (она измеряется, ведь метки бывают разной длины) плюс
 * [ScDimens.ListItemBadgeGap], чтобы не заезжать под неё.
 */
@Composable
fun ScListItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    badge: String? = null,
) {
    // Ширину метки не зашиваем токеном: «новый» и «изменён» — разной длины,
    // а размер текста у пользователя может быть любым (TextScaleStep).
    // Измеряем тем же стилем, которым потом и рисуем.
    val badgeStyle = ScText.caption
    val dens = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val badgeReserve = remember(badge, badgeStyle, dens) {
        if (badge == null) {
            null
        } else {
            val widthPx = measurer.measure(
                text = badge,
                style = badgeStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width
            with(dens) { widthPx.toDp() } + ScDimens.ListItemBadgeGap
        }
    }

    ScCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = containerColor,
        // Бевел — только у карточек выдачи: строка немного выпуклая,
        // не плоский лист. Остальные карточки пока без него.
        bevel = true,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = ScDimens.CardPaddingH,
                        top = ScDimens.ListItemPaddingV,
                        bottom = ScDimens.ListItemPaddingV,
                        // Под метку справа оставляем ровно её ширину: иначе
                        // заголовок в две строки заедет под неё.
                        end = ScDimens.CardPaddingH + (badgeReserve ?: 0.dp),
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

            if (badge != null) {
                Text(
                    text = badge,
                    style = badgeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            end = ScDimens.ListItemBadgePaddingEnd,
                            top = ScDimens.ListItemBadgePaddingTop,
                        ),
                )
            }
        }
    }
}
