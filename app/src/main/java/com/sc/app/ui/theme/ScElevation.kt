package com.sc.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One elevation scale for the whole screen. Every raised element reads the
 * same numbers so the page never looks like it came from two designs.
 */
val ScElevationRaised: Dp = 16.dp
val ScElevationPressed: Dp = 6.dp

/**
 * The app's shadow: the platform elevation shadow, one call used by every
 * raised surface so all of them cast the same.
 *
 * The colour is left to the system (it draws an elevation shadow in black
 * anyway); the only knob is the elevation itself.
 */
fun Modifier.scShadow(elevation: Dp, shape: Shape): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
)

/**
 * Shape of a chip (a filter in the category row) and of the buttons on «Опции»:
 * a rounded rectangle whose radius is smaller than a card's — [ScDimens.ChipRadius].
 * The corner has to look equally round on a small control and on a big card, so
 * the radius follows the element's size rather than copying the cards' 12 dp.
 */
val ChipShape: Shape = RoundedCornerShape(ScDimens.ChipRadius)

/**
 * Press feedback = no ripple at all. The app answers a touch by *pressing the
 * surface down* instead of painting a wave on top of it:
 *
 *  - the elevation drops from [ScElevationRaised] to [ScElevationPressed];
 *  - a pressed surface turns bright white — see [ScPressedContainer].
 *
 * A ripple was tried (white, too) and removed: it draws *over* the label and,
 * while held, washes the text out to grey. The fill already says "pressed".
 *
 * [ScRipple] is the null configuration, which is the documented way to disable
 * the ripple for everything below [ScTheme].
 */

/**
 * Fill of a surface while it is being pressed: pure white, the brightest tone
 * the palette has. Selected chips and option buttons use the same tone, so
 * "bright" always means "this is the thing the user is dealing with".
 */
val ScPressedContainer: Color = ScPressedPeach

/**
 * Composition-local override installed once by [ScTheme]: `null` removes the
 * ripple completely, so no built-in component paints one and no press state
 * layer ever lands on top of a label.
 */
val ScRipple: RippleConfiguration? = null

/**
 * Focus indication stays opacity-based (the Material default); inset focus
 * rings are not used anywhere in the app.
 */
val ScRippleTheme: RippleThemeConfiguration =
    RippleThemeConfiguration(RippleThemeConfiguration.Focus.Opacity)

/**
 * Card that is barely lighter than the page: it uses `surface` (only a step
 * above the gradient's midpoint) plus a soft shadow, so it reads as a raised
 * sheet without breaking the greyscale.
 *
 * Pass [onClick] to make the whole card tappable: it gets the app's press
 * feedback — the card sinks ([ScElevationPressed]) and turns white while the
 * finger is down. No ripple is drawn.
 */
@Composable
fun ScCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(ScDimens.CardRadius)
    val idleColor = containerColor ?: MaterialTheme.colorScheme.surface

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .scShadow(
                elevation = if (pressed) ScElevationPressed else ScElevationRaised,
                shape = shape,
            )
            .clip(shape)
            .background(
                color = if (pressed) ScPressedContainer else idleColor,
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
 * Near-white, borderless text field — the app-wide input look. The container is
 * [ScInputBackground] and the outline is transparent in every state, so the
 * field reads as a clean light rectangle on the grey page.
 */
@Composable
fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = ScInputBackground,
    unfocusedContainerColor = ScInputBackground,
    disabledContainerColor = ScInputBackground,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = Color.Transparent,
)

/**
 * Настройки клавиатуры для всех полей приложения: без системной проверки
 * орфографии и автозамены.
 *
 * Android подчёркивает слово под курсором кривым красным (или чёрным) росчерком
 * и молча правит «ошибки» — в рецептах это только мешает: названия блюд и
 * продуктов по словарю не проверить. Поэтому — на каждом поле ввода.
 */
val ScKeyboardOptions: KeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)
