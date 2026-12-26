package com.sc.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

/**
 * Единственный отклик на нажатие в приложении, общий для всего нажимаемого,
 * что не является [ScCard] — чипы, кнопки и всё, что добавится позже:
 *
 *  - поверхность *тонет*: тень падает с [ScElevationRaised] до
 *    [ScElevationPressed];
 *  - пока палец зажат, она становится **белой** — [ScPressedContainer],
 *    тот же тон, что у выбранного чипа;
 *  - ряби и слоя нажатия нет, поэтому подпись никогда не вымывается
 *    оверлеем, пока её держат.
 *
 * [selected] насильно включает белую заливку для состояния «текущий выбор»,
 * чтобы выбранное и нажатое делили один тон и пользователю не приходилось их
 * различать.
 *
 * Используйте это вместо `ElevatedButton` / `FilterChip`, когда важен вид
 * нажатия: M3-компоненты приносят свою машинерию высот и индикации — именно
 * из-за неё чипы вели себя иначе, чем карточки.
 *
 * [contentPadding] — расстояние от подписи до края элемента. Оно применяется
 * *внутри* поверхности, поэтому чип растёт вокруг подписи, не съедая зазор
 * между соседями ([ScDimens.ItemGap]): зазор между двумя чипами всегда ровно
 * этот токен, каким бы ни был отступ.
 *
 * [enabled] = false держит поверхность в спокойном состоянии и глотает
 * нажатия: отключённый элемент не должен ни загораться, ни тонуть.
 *
 * [containerColor] переопределяет заливку в покое — плавающая кнопка «Сброс»
 * единственный не серый элемент. Нажатая поверхность всё равно белеет: это
 * тон приложения «вы это трогаете».
 *
 * [elevationRaised] / [elevationPressed] — высота поверхности в покое и в
 * момент нажатия/выбора. Дефолты — общие токены [ScElevationRaised] и
 * [ScElevationPressed] (одна шкала на весь экран); переопределять их стоит
 * точечно, когда у элемента своя роль — например у чекбокса.
 */
@Composable
fun ScPressSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ChipShape,
    selected: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    role: Role = Role.Button,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ScDimens.ChipPaddingH,
        vertical = ScDimens.ChipPaddingV,
    ),
    elevationRaised: Dp = ScElevationRaised,
    elevationPressed: Dp = ScElevationPressed,
    bevel: Boolean = true,
    bevelLightAlpha: Float = ScBevelLightAlpha,
    bevelDarkAlpha: Float = ScBevelDarkAlpha,
    bevelWidth: Dp = ScBevelWidth,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lit = enabled && (pressed || selected)

    Box(
        modifier = modifier
            .scShadow(
                elevation = if (lit) elevationPressed else elevationRaised,
                shape = shape,
            )
            .clip(shape)
            .background(
                color = if (lit) ScPressedContainer else containerColor,
                shape = shape,
            )
            // Бевел — ПОСЛЕ фона, как у карточки: та же выпуклая фаска
            // у чипов, кнопок, FAB и чекбоксов. Отключают точечно там, где
            // поверхность — голая плашка маленького размера (чекбокс).
            .then(
                if (bevel) {
                    Modifier.scBevel(
                        shape = shape,
                        lightAlpha = bevelLightAlpha,
                        darkAlpha = bevelDarkAlpha,
                        width = bevelWidth,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                // Без ряби: нажатие выражается высотой + заливкой.
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Нажимаемая область *внутри* уже существующей поверхности (карточки): без тени,
 * без заливки — только увеличенная цель нажатия вокруг маленького куска текста.
 *
 * Граммовка ингредиента живёт внутри своей карточки, поэтому своей поверхности
 * у неё быть не может — здесь добавляются только отступы, чтобы в число было
 * легко попасть.
 */
@Composable
fun Modifier.scPressArea(onClick: () -> Unit): Modifier = this
    .clickable(
        interactionSource = remember { MutableInteractionSource() },
        // Без ряби: нажатие выражается высотой + заливкой.
        indication = null,
        onClick = onClick,
    )
    .padding(
        horizontal = ScDimens.AmountTapPaddingH,
        vertical = ScDimens.AmountTapPaddingV,
    )

/**
 * Текст чипа или кнопки: onSurface, его никогда не подкрашивает слой нажатия,
 * потому что слоя нажатия нет.
 * [enabled] = false приглушает текст (`onSurfaceVariant`):
 * недоступная кнопка должна отличаться от живой хотя бы цветом — сама
 * поверхность при этом на нажатие не реагирует (см. [ScPressSurface]).
 */
@Composable
fun ScPressLabel(text: String, enabled: Boolean = true) {
    Text(
        text = text,
        style = ScText.main,
        color = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}
