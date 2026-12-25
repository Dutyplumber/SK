package com.sk.app.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale shared by every screen.
 *
 * A new screen must not invent its own paddings: it reads these tokens, so its
 * rhythm matches the rest of the app byte for byte. Change a value here and
 * every screen follows.
 */
object SkDimens {
    /** Horizontal inset of screen content (lists, search field, chips). */
    val ScreenPadding: Dp = 8.dp

    /** Gap between the top bar and the first block of a screen. */
    val TopGap: Dp = 8.dp

    /** Vertical gap between sibling blocks: search → chips → list. */
    val SectionGap: Dp = 6.dp

    /** Gap between items of a list or between sibling chips. */
    val ItemGap: Dp = 6.dp

    /** Inner padding of a list card. */
    val CardPaddingH: Dp = 16.dp
    val CardPaddingV: Dp = 14.dp

    /** Corner radius of a list card. */
    val CardRadius: Dp = 12.dp

    /** Padding above an empty-state message. */
    val EmptyStateTop: Dp = 20.dp

    /** Bottom breathing room after the last list item. */
    val ListEndGap: Dp = 10.dp

    /**
     * Half the height of a list row — the gap between the drawer header
     * (wordmark + logo) and the first menu row.
     */
    val DrawerHeaderGap: Dp = 36.dp
}
