package com.sk.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
 * Press feedback = no ripple at all. The app answers a touch by *pressing the
 * surface down* instead of painting a wave on top of it:
 *
 *  - the elevation drops from [SkElevationRaised] to [SkElevationPressed];
 *  - a pressed surface turns bright white — see [SkPressedContainer].
 *
 * Why not a ripple: on these light grey cards a white ripple is a 10 % state
 * layer, i.e. almost invisible, and material3 1.5 gives no supported way to
 * raise that alpha. A white press fill reads clearly and needs no ripple.
 *
 * [SkRippleTheme] and [SkRipple] are paired in [SkTheme] so every built-in
 * component loses its ripple and gets the fill instead.
 */

/**
 * Fill of a surface while it is being pressed: pure white, the brightest tone
 * the palette has. Selected chips and option buttons use the same tone, so
 * "bright" always means "this is the thing the user is dealing with".
 */
val SkPressedContainer: Color = SkPressedPeach

/**
 * Composition-local override installed once by [SkTheme]: the ripple colour is
 * reported as transparent *and* its press layer is switched off, so nothing is
 * ever drawn on press anywhere in the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
val SkRipple: RippleConfiguration = RippleConfiguration(color = Color.Transparent)

/**
 * Turns the ripple off for everything drawn inside [SkTheme] on material3 1.5:
 * the press indication is disabled outright, and the remaining colour/alpha
 * fallbacks are neutralised by the transparent [SkRipple].
 */
@OptIn(ExperimentalMaterial3Api::class)
val SkRippleTheme: RippleThemeConfiguration =
    RippleThemeConfiguration(RippleThemeConfiguration.Focus.Opacity)

/**
 * Card that is barely lighter than the page: it uses `surface` (only a step
 * above the gradient's midpoint) plus a soft shadow, so it reads as a raised
 * sheet without breaking the greyscale.
 *
 * Pass [onClick] to make the whole card tappable: it gets the app's press
 * feedback — the card sinks ([SkElevationPressed]) and turns white while the
 * finger is down. No ripple is drawn.
 */
@Composable
fun SkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(SkDimens.CardRadius)
    val idleColor = containerColor ?: MaterialTheme.colorScheme.surface

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .shadow(
                elevation = if (pressed) SkElevationPressed else SkElevationRaised,
                shape = shape,
                clip = false,
            )
            .clip(shape)
            .background(
                color = if (pressed) SkPressedContainer else idleColor,
                shape = shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        // No ripple: the press is expressed by elevation + fill.
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) { content() }
}

/**
 * Chips use the same elevation as the recipe cards: `SkElevationRaised` in every
 * state. Selected vs unselected is told apart by the container tone — the
 * selected chip is filled with [SkPressedContainer], the same white a pressed
 * surface shows, so that one tone means "the user's current choice" everywhere.
 *
 * There is no ripple on chips either: a press is the elevation drop below.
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
    // Selected = the same white as a pressed surface.
    selectedContainerColor = SkPressedContainer,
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
