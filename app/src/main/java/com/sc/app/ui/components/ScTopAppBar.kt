package com.sc.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.sc.app.R
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScElevationTopBar
import com.sc.app.ui.theme.ScShadowLayersTopBar
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.scPressArea
import com.sc.app.ui.theme.scShadow

/**
 * Общая шапка всех экранов: приподнятая, скруглённая снизу, с иконкой
 * навигации (гамбургер), когда есть шторка.
 *
 * [onBackClick] превращает левую кнопку в стрелку «назад» вместо гамбургера:
 * экран, положенный поверх другого (рецепт), идёт назад, а не в меню.
 *
 * [note] — слово сразу после заголовка, на той же базовой линии: экран рецепта
 * ставит так «(пересчитан)», «База рецептов» — «ASM». Приписка набрана тем же
 * стилем, что и заголовок ([ScText.screenTitle]), чтобы читаться продолжением
 * одного слова, а не мелкой сноской.
 *
 * [noteIcon] — глиф, который встаёт между заголовком и [note]: у переключателя
 * авторских рецептов это плюс или минус — «База рецептов + ASM» или «− ASM».
 * Знак того же роста, что и буквы, потому что это часть надписи, а не иконка
 * действия. По вертикали знак центрируется в строке: базовой линии у глифа
 * нет, и по ней он уехал бы вверх.
 *
 * [onNoteClick] делает приписку кнопкой. На «Базе рецептов» так устроен
 * переключатель авторских рецептов. Нажатие отдаётся без рипла, одной
 * просадкой текста ([scPressArea]) — как граммовка ингредиента.
 *
 * [content] — дополнительный блок внутри **той же** панели, под заголовком.
 * На «Базе рецептов» там живут поиск и чипы категорий: `Scaffold` кладёт и
 * их, и заголовок в одну область, поэтому тень отбрасывается от всей панели
 * сразу, а не от одного её верха.
 */
@Composable
fun ScTopAppBar(
    title: String,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    note: String? = null,
    noteIcon: Painter? = null,
    onNoteClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = Modifier
            // Тень — на всей панели: и заголовок, и добавленный [content]
            // под ним. Скругление только снизу: панель прилегает к верху
            // экрана. Радиус — как у карточек ([ScDimens.CardRadius]).
            .scShadow(
                elevation = ScElevationTopBar,
                shape = RoundedCornerShape(
                    bottomStart = ScDimens.CardRadius,
                    bottomEnd = ScDimens.CardRadius,
                ),
                layers = ScShadowLayersTopBar,
            )
            // Заливка `surface` — тоже на всю панель, а не только на
            // строку заголовка.
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(
                    bottomStart = ScDimens.CardRadius,
                    bottomEnd = ScDimens.CardRadius,
                ),
            ),
    ) {
        TopAppBar(
        title = {
            // Выравнивание по базовой линии: приписка висит на той же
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
                    // Приписка — всё вместе (глиф и слово) одна кнопка:
                    // тап по любой её части переключатель.
                    Row(
                        modifier = Modifier
                            .alignByBaseline()
                            .scPressAreaIf(onNoteClick),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (noteIcon != null) {
                            Icon(
                                painter = noteIcon,
                                contentDescription = null,
                                // Тон тот же, что у слова: знак — часть
                                // надписи, а не отдельная иконка.
                                tint = MaterialTheme.colorScheme.onSurface,
                                // Рост глифа равен высоте слова; по вертикали
                                // знак центрируется в строке (у глифа нет
                                // собственной базовой линии, и по ней он
                                // уехал бы вверх).
                                modifier = Modifier.size(ScDimens.TopBarNoteIconSize),
                            )
                            Spacer(Modifier.width(ScDimens.TopBarNoteIconGap))
                        }
                        Text(
                            text = note,
                            // Та же роль, что у заголовка: приписка читается
                            // его продолжением, а не сноской.
                            style = ScText.screenTitle,
                            // Чёрный, как и сам заголовок: «+ ASM» — часть
                            // названия экрана, а не серая сноска.
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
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
            // Тон несёт `Column` под всей панелью — самой панели заливка не
            // нужна, иначе она бы перекрыла собой слой.
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier,
    )
        // Добавленный блок (поиск, чипы) — внутри той же панели, на том же
        // фоне и с той же тенью.
        content()
    }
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

/**
 * То же, что [scPressArea], но только когда кнопка есть: `null` в параметре
 * означал бы нежащуюся приписку, а не отдельный вид нажатия.
 */
@Composable
private fun Modifier.scPressAreaIf(onClick: (() -> Unit)?): Modifier =
    onClick?.let { scPressArea(it) } ?: this
