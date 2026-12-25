package com.sk.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import com.sk.app.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.sk.app.ui.screens.OptionsKey
import com.sk.app.ui.screens.RecipeBaseKey
import com.sk.app.ui.theme.SkDimens
import com.sk.app.ui.theme.SkElevationRaised
import com.sk.app.ui.theme.SkGradientBottomLight
import com.sk.app.ui.theme.SkGradientTopLight
import com.sk.app.ui.theme.SkText
import kotlinx.coroutines.launch

/**
 * One row in the left drawer. `key` is the [NavKey] pushed onto the back stack
 * when the row is tapped.
 */
data class DrawerEntry(
    val key: NavKey,
    val label: String,
    val hint: String,
)

/** The app's navigation drawer entries. */
val SkDrawerEntries = listOf(
    DrawerEntry(RecipeBaseKey, "База рецептов", "Поиск и категории"),
    DrawerEntry(OptionsKey, "Опции", "Размер текста"),
)

/**
 * Modal navigation drawer with **no drag gesture** — it opens and closes only
 * through [drawerState], so both directions share one custom animation spec
 * instead of the Material 3 default that `ModalNavigationDrawer` installs
 * internally.
 *
 * Why not `ModalNavigationDrawer` (variant C):
 *   - M3 draws its own scrim and closes the drawer itself on scrim tap;
 *   - that close path always uses the internal 256 ms spec, so open (our own
 *     spec) and close (M3's) would differ again;
 *   - we do not need the swipe gesture anyway.
 *
 * So the scrim, the sliding and the exit are all driven from here.
 */
@Composable
fun SkNavigationDrawer(
    drawerState: DrawerState,
    onEntryClick: (DrawerEntry) -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()

    val isOpen = drawerState.currentValue == DrawerValue.Open ||
        drawerState.targetValue == DrawerValue.Open

    // One progress value drives everything: the sheet slide and the scrim fade.
    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = DrawerMotionMillis,
            easing = FastOutSlowInEasing,
        ),
        label = "drawerProgress",
    )

    // System back closes the drawer. `ModalNavigationDrawer` used to do this;
    // we drew our own drawer, so we own the BackHandler too.
    BackHandler(enabled = isOpen) { scope.launch { drawerState.close() } }

    Box(modifier = Modifier.fillMaxSize()) {
        // Content is behind the scrim and the sheet.
        content()

        if (progress > 0f) {
            // Scrim: a plain box that consumes taps while the drawer is open.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = ScrimMaxAlpha * progress))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { scope.launch { drawerState.close() } }
                    .semantics { contentDescription = "Закрыть меню навигации" },
            )
        }

        ModalDrawerSheet(
            // Transparent container: the sheet paints its own top-to-bottom
            // gradient below, same as every screen's backdrop.
            drawerContainerColor = Color.Transparent,
            // Rounded at both ends: the M3 default shape is rounded only at the
            // trailing (right) corners, which left the sheet flush with the
            // screen edge at the top and bottom.
            drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
            // Never wider than two thirds of the screen, and cast the same
            // shadow as every other raised surface in the app.
            //
            // `statusBarsPadding()` is what makes the top-right rounding
            // visible: without it the sheet starts at y = 0 and the status bar
            // covers the corner completely.
            modifier = Modifier
                .fillMaxWidth(DrawerWidthFraction)
                .statusBarsPadding()
                .graphicsLayer {
                    // Slide from the left edge: at progress 0 the sheet is fully
                    // off-screen, at 1 it is in place.
                    translationX = -(1f - progress) * size.width
                }
                .shadow(
                    elevation = SkElevationRaised,
                    shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
                    clip = false,
                )
                .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(SkGradientTopLight, SkGradientBottomLight),
                    ),
                ),
        ) {
            // Drawer header: the title pinned to the left, the logo pushed to
            // the right edge — the logo is the visual anchor of the panel.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SkDimens.ScreenPadding,
                        end = SkDimens.ScreenPadding,
                        top = SkDimens.CardPaddingV,
                        bottom = SkDimens.SectionGap,
                    ),
            ) {
                Text(
                    text = "     Меню",
                    style = SkText.heading,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                // Pushes the logo all the way to the right edge of the sheet.
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.drawable.sklogo),
                    contentDescription = null,
                    modifier = Modifier.size(LogoSize),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Half a row of air between the header and the first entry,
                    // so the panel does not start with a block of cards.
                    .padding(
                        start = SkDimens.ScreenPadding,
                        end = SkDimens.ScreenPadding,
                        top = SkDimens.DrawerHeaderGap,
                    ),
                verticalArrangement = Arrangement.spacedBy(SkDimens.ItemGap),
            ) {
                SkDrawerEntries.forEach { entry ->
                    SkListItem(
                        title = entry.label,
                        subtitle = entry.hint,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onEntryClick(entry)
                        },
                    )
                }
            }
            Spacer(Modifier.height(SkDimens.ListEndGap))
        }
    }
}

/**
 * Convenience so callers don't repeat rememberDrawerState().
 * Calling open()/close() on the state is what drives this drawer — there is no
 * gesture, so the state is the single source of truth.
 */
@Composable
fun rememberSkDrawerState(): DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

/** Size of the drawer header logo: a bit larger than the "SK" wordmark. */
private val LogoSize = 80.dp

/** Upper bound of the drawer width, as a fraction of the screen. */
private const val DrawerWidthFraction = 0.66f

/** How long the drawer takes to slide in and out — same in both directions. */
private const val DrawerMotionMillis = 300

/** Scrim opacity at full open. */
private const val ScrimMaxAlpha = 0.32f
