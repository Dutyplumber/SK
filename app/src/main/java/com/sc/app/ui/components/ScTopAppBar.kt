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
 * Shared header used by every screen: raised, rounded at the bottom, with the
 * navigation (hamburger) icon when a drawer is present.
 *
 * [onBackClick] turns the left button into a back arrow instead of a hamburger:
 * a screen pushed on top of another one (a recipe) goes back, not to the menu.
 *
 * [note] is an extra word in brackets right after the title — the recipe screen
 * puts «(пересчитан)» there. The note sits on the title's baseline, so it reads
 * as a continuation of the same line; the title keeps its [ScText.screenTitle]
 * size whatever the note says.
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
            // Baseline alignment: a smaller note hangs on the same line as the
            // title instead of sinking to its bottom edge.
            Row {
                Text(
                    text = title,
                    style = ScText.screenTitle,
                    // One line only: the actions on the right take their share of
                    // the bar, and a wrapped title would not fit its height. The
                    // title shrinks (with an ellipsis) rather than pushing the
                    // note off the bar.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline(),
                )
                if (note != null) {
                    Text(
                        text = " ($note)",
                        // The ingredient role: the note is a label next to
                        // the name, not fine print.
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
 * An icon button on the right of the top bar (delete / edit / share on
 * «Рецепт»).
 *
 * It looks exactly like the back arrow on the left: a bare black icon on the
 * bar's own surface, with no plate, no shadow and no circular ink well. It is
 * a plain clickable glyph rather than the M3 [IconButton], which would bring a
 * bounded ripple — the app has no ripple at all, so a press changes nothing
 * visually here, the same as on the back arrow.
 *
 * Use it inside [ScTopAppBar]'s `actions`: the first icon is separated from
 * the bar's right edge and the next ones from each other by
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
            // The stock 48 dp touch target of a bar icon: the box is what the
            // finger hits, the glyph inside keeps its own size.
            .size(ScDimens.TopBarTouchSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                // No ripple: a bare glyph answers a touch without painting
                // anything on the bar.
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
            // The glyph itself is the same size as the row icons — [ScDimens.TopBarIconSize],
            // the 48 dp above is only the hit area.
            modifier = Modifier.size(ScDimens.TopBarIconSize),
        )
    }
}
