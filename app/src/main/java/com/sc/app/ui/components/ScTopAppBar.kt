package com.sc.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.sc.app.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScElevationRaised
import com.sc.app.ui.theme.ScText

/**
 * Общая шапка всех экранов: приподнятая, скруглённая снизу, с иконкой
 * навигации (гамбургер), когда есть шторка.
 *
 * [onBackClick] превращает левую кнопку в стрелку «назад» вместо гамбургера:
 * экран, положенный поверх другого (рецепт), идёт назад, а не в меню.
 *
 * [note] — лишнее слово в скобках сразу после заголовка — экран рецепта ставит
 * туда «(пересчитан)». Приписка сидит на базовой линии заголовка, поэтому
 * читается как продолжение той же строки; сам заголовок остаётся размера
 * [ScText.screenTitle], что бы ни было в приписке.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScTopAppBar(
    title: String,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    note: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            // Выравнивание по базовой линии: мелкая приписка висит на той же
            // строке, что и заголовок, а не уезжает к его нижнему краю.
            Row {
                Text(
                    text = title,
                    style = ScText.screenTitle,
                    // Только одна строка: правые действия забирают свою долю
                    // ширины, и перенесённый заголовок не влез бы в высоту.
                    // Заголовок сжимается (с многоточием), а не выдавливает
                    // приписку из шапки.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline(),
                )
                if (note != null) {
                    Text(
                        text = " ($note)",
                        // Роль ингредиента: приписка — это подпись рядом
                        // с названием, а не мелкий шрифт.
                        style = ScText.listPositions,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
        },
        navigationIcon = {
            when {
                onBackClick != null -> IconButton(onClick = onBackClick) {
                    Icon(
                        // Жирная иконка (Material Symbols wght700) в drawable.
                        painter = painterResource(R.drawable.sc_ic_arrow_back),
                        contentDescription = "Назад",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                onMenuClick != null -> IconButton(onClick = onMenuClick) {
                    Icon(
                        painter = painterResource(R.drawable.sc_ic_menu),
                        contentDescription = "Меню",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.shadow(
            elevation = ScElevationRaised,
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            clip = false,
        ),
    )
}

/**
 * Кнопка-иконка справа в верхней панели (удалить / править / поделиться
 * на «Рецепте»).
 *
 * Выглядит точно как стрелка «назад» слева: голый чёрный глиф на той же
 * поверхности панели, без плашки, без тени и без круглой заливки нажатия. Это
 * просто кликабельный глиф, а не [IconButton] из M3, который принёс бы
 * ограниченную рябь: ряби в приложении нет вообще, поэтому нажатие здесь
 * визуально ничего не меняет — как и на стрелке «назад».
 *
 * Используется внутри `actions` [ScTopAppBar]: первая иконка отделена от
 * правого края панели, а следующие — друг от друга на
 * [ScDimens.TopBarActionGap].
 */
@Composable
fun ScTopBarAction(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            // Штатная 48 dp зона касания иконки панели: коробка — то, куда
            // попадает палец, глиф внутри сохраняет свой размер.
            .size(ScDimens.TopBarTouchSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                // Без ряби: голый глиф откликается на касание, ничего
                // не рисуя на панели.
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            // Сам глиф того же размера, что и иконки строк — [ScDimens.TopBarIconSize],
            // а 48 dp выше — это только площадь касания.
            modifier = Modifier.size(ScDimens.TopBarIconSize),
        )
    }
}
