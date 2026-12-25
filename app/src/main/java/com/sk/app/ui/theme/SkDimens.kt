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
    val ItemGap: Dp = 8.dp

    /** Inner padding of a list card. */
    val CardPaddingH: Dp = 16.dp
    val CardPaddingV: Dp = 14.dp

    /**
     * Inner padding of a chip (a filter in the category row). Spacious on
     * purpose: a chip is a full-height touch target, not a label with a border,
     * and the category row is a primary navigation control.
     */
    val ChipPaddingH: Dp = 5.dp
    val ChipPaddingV: Dp = 6.dp

    /** Inner padding of a button on «Опции» — same spacious proportions as a chip. */
    val ButtonPaddingH: Dp = 16.dp
    val ButtonPaddingV: Dp = 10.dp

    /**
     * Padding inside a dialog button. Roomier than a screen button: a dialog is
     * a moment when the user is being asked, and the buttons are the only thing
     * to hit — they get more air on every side.
     */
    val DialogButtonPaddingH: Dp = 24.dp
    val DialogButtonPaddingV: Dp = 16.dp

    /** Gap between the stacked dialog buttons, bigger than the usual row gap. */
    val DialogButtonGap: Dp = 8.dp

    /** Corner radius of a list card. */
    val CardRadius: Dp = 8.dp

    /**
     * Corner radius of a chip / button. Deliberately *less* than [CardRadius]:
     * the corner must look the same amount of round on a small control and on a
     * big card, so the radius follows the control's size instead of being
     * copied off the cards.
     *
     * The chip is about 1.4× shorter than a card row, hence 12 / 1.4 ≈ 8 dp.
     */
    val ChipRadius: Dp = 8.dp

    /**
     * Corner radius of a text input (the search field on «База рецептов»).
     */
    val InputFieldRadius: Dp = 8.dp

    /** Padding above an empty-state message. */
    val EmptyStateTop: Dp = 20.dp

    /** Icon size in a recipe-detail row: the pencil and the tick. */
    val DetailIconSize: Dp = 22.dp

    /**
     * Stroke width of the drawn tick in the ingredient checkbox. The stock
     * Material check is a hairline and vanishes next to the bold ingredient
     * text, so the tick is drawn by hand and can be made as bold as needed.
     */
    val CheckTickStroke: Dp = 4.dp

    /** Thickness of the rule between two ingredient rows. */
    val IngredientDividerThickness: Dp = 3.dp

    /** Length of one dash of the rule and the gap that follows it. */
    val IngredientDividerDash: Dp = 4.dp
    val IngredientDividerGap: Dp = 8.dp

    /**
     * Inset of the rule's left end: the dashes start this far in from the card
     * padding, so the line does not begin at the checkbox.
     */
    val IngredientDividerStart: Dp = 55.dp

    /**
     * Inset of the rule's right end: the dashes stop this far before the card
     * padding, so the line does not run to the amount's edge.
     */
    val IngredientDividerEnd: Dp = 0.dp

    /**
     * How much of a recipe row an ingredient's name may take. The rest is for
     * the dotted rule and the amount; a longer name is ellipsised rather than
     * pushing the amount out of the card.
     */
    val IngredientNameMaxWidth: Dp = 180.dp

    /**
     * How many lines a long ingredient name may wrap to before it is cut with
     * an ellipsis. Two: enough to read in full for any normal name, short
     * enough to keep a row from turning into a paragraph.
     */
    const val IngredientNameMaxLines: Int = 3

    /** Inner padding of the ingredient checkbox in a recipe row. */
    val CheckBoxPadding: Dp = 2.dp

    /** Round floating «Сброс» button: its inner padding and icon size. */
    val FabPadding: Dp = 16.dp
    val FabIconSize: Dp = 28.dp

    /**
     * Extra scroll room under the last row of the recipe list, so the floating
     * «Сброс» button never hides it: the button's height plus a small margin.
     */
    val FabScrollGap: Dp = 96.dp

    /** Tap padding around the amount of an ingredient (the amount is tappable). */
    val AmountTapPaddingH: Dp = 8.dp
    val AmountTapPaddingV: Dp = 4.dp

    /** Bottom breathing room after the last list item. */
    val ListEndGap: Dp = 10.dp

    /**
     * Half the height of a list row — the gap between the drawer header
     * (wordmark + logo) and the first menu row.
     */
    val DrawerHeaderGap: Dp = 36.dp
}
