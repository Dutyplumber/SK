package com.sk.app.ui.theme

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

/**
 * The app's one and only press feedback, shared by every tappable thing that
 * is not a [SkCard] — chips, buttons, and anything added later:
 *
 *  - a surface *sinks*: the shadow drops from [SkElevationRaised] to
 *    [SkElevationPressed];
 *  - it turns **white** while the finger is down — [SkPressedContainer], the
 *    same tone a selected chip uses;
 *  - there is no ripple and no press layer, so a label never gets washed out
 *    by an overlay while it is held.
 *
 * [selected] forces the white fill for the "current choice" state, so selected
 * and pressed share one tone and the user never has to tell them apart.
 *
 * Use this instead of `ElevatedButton` / `FilterChip` when a control's press
 * look matters: the M3 components bring their own elevation and indication
 * machinery, which is what made the chips behave differently from the cards.
 *
 * [contentPadding] is the space from the label to the control's edge. It is
 * applied *inside* the surface, so a chip grows around its label without
 * eating into the gap between siblings ([SkDimens.ItemGap]): the gap between
 * two chips is always exactly that token, whatever the padding.
 *
 * [enabled] = false keeps the surface in its idle state and swallows presses:
 * a disabled control must neither light up nor sink.
 *
 * [containerColor] overrides the idle fill — the floating «Сброс» button is the
 * one control that is not grey. A pressed surface still turns white: that is
 * the app's "you are touching this" tone.
 */
@Composable
fun SkPressSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ChipShape,
    selected: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    role: Role = Role.Button,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = SkDimens.ChipPaddingH,
        vertical = SkDimens.ChipPaddingV,
    ),
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lit = enabled && (pressed || selected)

    Box(
        modifier = modifier
            .skShadow(
                elevation = if (lit) SkElevationPressed else SkElevationRaised,
                shape = shape,
            )
            .clip(shape)
            .background(
                color = if (lit) SkPressedContainer else containerColor,
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                // No ripple: the press is expressed by elevation + fill.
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
 * A tappable area *inside* an existing surface (a card): no shadow, no fill,
 * just a larger hit target around a small piece of text.
 *
 * The amount of an ingredient lives inside its card, so it cannot have its own
 * surface — this adds only the padding that makes the number easy to hit.
 */
@Composable
fun Modifier.skPressArea(onClick: () -> Unit): Modifier = this
    .clickable(
        interactionSource = remember { MutableInteractionSource() },
        // No ripple: the press is expressed by elevation + fill.
        indication = null,
        onClick = onClick,
    )
    .padding(
        horizontal = SkDimens.AmountTapPaddingH,
        vertical = SkDimens.AmountTapPaddingV,
    )

/**
 * The text of a chip or a button: onSurface, never tinted by a press layer
 * because there is no press layer.
 */
@Composable
fun SkPressLabel(text: String) {
    Text(
        text = text,
        style = SkText.itemSubtitle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
