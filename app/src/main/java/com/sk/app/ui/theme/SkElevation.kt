package com.sk.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One elevation scale for the whole screen. Every raised element reads the
 * same numbers so the page never looks like it came from two designs.
 */
val SkElevationRaised: Dp = 8.dp
val SkElevationPressed: Dp = 3.dp

/**
 * Card that is barely lighter than the page: it uses `surface` (only a step
 * above the gradient's midpoint) plus a soft shadow, so it reads as a raised
 * sheet without breaking the greyscale.
 *
 * Pass [onClick] to make the whole card tappable — the ripple is clipped to the
 * card shape.
 */
@Composable
fun SkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(SkDimens.CardRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = SkElevationRaised,
                shape = shape,
                clip = false,
            )
            .clip(shape)
            .background(
                color = containerColor ?: MaterialTheme.colorScheme.surface,
                shape = shape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) { content() }
}

/**
 * Chips use the same elevation as the recipe cards: `SkElevationRaised` in every
 * state. Selected vs unselected is told apart by the container tone — the
 * selected chip is filled with [SkPressedPeach], the same soft peach the ripple
 * uses, so that one colour means "the user's current choice" everywhere.
 */
@Composable
fun chipElevation(selected: Boolean): SelectableChipElevation =
    FilterChipDefaults.filterChipElevation(
        elevation = SkElevationRaised,
        pressedElevation = SkElevationPressed,
        focusedElevation = SkElevationRaised,
        hoveredElevation = SkElevationRaised,
    )

@Composable
fun chipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    // Selected = the same soft peach as the ripple / pressed state.
    selectedContainerColor = SkPressedPeach,
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
)

/**
 * Near-white, borderless text field — the app-wide input look. The container is
 * [SkInputBackground] and the outline is transparent in every state, so the
 * field reads as a clean light rectangle on the grey page.
 */
@Composable
fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SkInputBackground,
    unfocusedContainerColor = SkInputBackground,
    disabledContainerColor = SkInputBackground,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = Color.Transparent,
)
