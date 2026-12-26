package com.sc.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sc.app.ui.theme.ScDimens

/**
 * Пунктирная черта-разделитель — одна на всё приложение.
 *
 * Короткие штрихи с пробелом длиной в штрих, цвет — `outline` (тот же тон, что
 * у текста граммовки на «Рецепте», между которым черта сидела изначально).
 * Толщина, длина штриха и шаг — токены [ScDimens.IngredientDividerThickness],
 * [ScDimens.IngredientDividerDash] и [ScDimens.IngredientDividerGap], так что
 * поменять пунктир во всех местах сразу — одна правка в `ScDimens`.
 *
 * [startInset] / [endInset] двигают концы линии внутрь: на строках ингредиентов
 * слева нужно оставить место под чекбокс ([ScDimens.IngredientDividerStart]), а
 * в карточке между кнопками черта идёт от края до края (нули по умолчанию).
 */
@Composable
fun ScDashedDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
) {
    val color = MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ScDimens.IngredientDividerThickness)
            .drawBehind {
                val dash = ScDimens.IngredientDividerDash.toPx()
                val gap = ScDimens.IngredientDividerGap.toPx()
                // Где черта начинается (слева) и где она должна закончиться (справа).
                val from = startInset.toPx()
                val to = size.width - endInset.toPx()
                val y = size.height / 2f
                var x = from
                while (x < to) {
                    drawLine(
                        color = color,
                        start = Offset(x, y),
                        end = Offset(minOf(x + dash, to), y),
                        strokeWidth = size.height,
                    )
                    x += dash + gap
                }
            },
    )
}
