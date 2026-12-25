package com.sc.app.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale shared by every screen.
 *
 * A new screen must not invent its own paddings: it reads these tokens, so its
 * rhythm matches the rest of the app byte for byte. Change a value here and
 * every screen follows.
 */
object ScDimens {
    /** Horizontal inset of screen content (lists, search field, chips). */
    val ScreenPadding: Dp = 8.dp

    /** Gap between the top bar and the first block of a screen. */
    val TopGap: Dp = 8.dp

    /** Vertical gap between sibling blocks: search → chips → list. */
    val SectionGap: Dp = 6.dp

    /** Gap between items of a list or between sibling chips. */
    val ItemGap: Dp = 8.dp

    /** Inner padding of a list card. */
    val CardPaddingH: Dp = 25.dp
    val CardPaddingV: Dp = 14.dp

    /**
     * Внутренний отступ по вертикали именно у карточки выдачи (ScListItem).
     * Отдельно от [CardPaddingV], чтобы крутить высоту строки в списке,
     * не задевая остальные карточки приложения.
     */
    val ListItemPaddingV: Dp = 22.dp

    /**
     * Inner padding of a chip (a filter in the category row). Spacious on
     * purpose: a chip is a full-height touch target, not a label with a border,
     * and the category row is a primary navigation control.
     */
    val ChipPaddingH: Dp = 15.dp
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

    /** Icon size of an action in the top bar (delete / edit / share on «Рецепт»). */
    val TopBarIconSize: Dp = 22.dp

    /**
     * Touch target of a top-bar action: a 48 dp square around the glyph, the
     * same target the back arrow has on the other side of the bar.
     */
    val TopBarTouchSize: Dp = 48.dp

    /**
     * Gap between neighbouring actions on the right of the top bar. The first
     * gap also separates the actions from the bar's right edge.
     */
    val TopBarActionGap: Dp = 12.dp

    /**
     * Stroke width of the drawn tick in the ingredient checkbox. The stock
     * Material check is a hairline and vanishes next to the bold ingredient
     * text, so the tick is drawn by hand and can be made as bold as needed.
     */
    val CheckTickStroke: Dp = 3.dp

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

    /** Зазор между двумя круглыми кнопками в столбике (редактор). */
    val FabGap: Dp = 12.dp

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

    /** Ширина строки ингредиента в редакторе: имя + граммовка + единица + удалить. */
    val EditorIngredientNameMaxWidth: Dp = 120.dp

    /** Размер иконки «удалить» в строке ингредиента редактора. */
    val EditorIconSize: Dp = 22.dp

    /** Внутренний отступ кнопки-крестика удаления ингредиента. */
    val EditorDeletePadding: Dp = 4.dp

    /** Зазор между полями в карточке редактора. */
    val EditorFieldGap: Dp = 8.dp

    /** Зазор между карточками в редакторе. */
    val EditorCardGap: Dp = 6.dp

    /** Ширина поля граммовки в строке ингредиента (было 72 — стало вдвое шире). */
    val EditorAmountFieldWidth: Dp = 144.dp

    /** Ширина чипа единицы измерения в строке ингредиента. */
    val EditorUnitChipPaddingH: Dp = 14.dp

    /** Зазор между чипами единиц в одной строке. */
    val EditorChipGap: Dp = 4.dp

    /** Внутренний отступ текста внутри белого окна поля ввода. */
    val FieldInnerPaddingH: Dp = 16.dp
    val FieldInnerPaddingV: Dp = 14.dp

    /**
     * Высота полей граммовки и единицы измерения в строке ингредиента:
     * стандартная высота M3-поля — единая для обоих.
     */
    val EditorFieldHeight: Dp = 56.dp

    // --------------------------------------------------------------- старт

    /**
     * Gap between the start card and the screen edges. The start card is the
     * whole page here: no top bar, no list, so it breathes away from the
     * gradient on all four sides.
     */
    val StartCardPadding: Dp = 6.dp

    /**
     * Size of the logo inside its own card — +20 % over the previous 190 dp,
     * so it is the first thing the app shows (the drawer logo is 80).
     */
    val StartLogoSize: Dp = 228.dp

    /** Air between the start card's top edge and the logo card. */
    val StartLogoTop: Dp = 48.dp

    /** Air between the logo card and the first button. */
    val StartButtonsTop: Dp = 104.dp

    /** Gap between the stacked start buttons. */
    val StartButtonGap: Dp = 10.dp

    /** Inner padding of a start button: a bit roomier than the usual button. */
    val StartButtonPaddingV: Dp = 16.dp

    /**
     * A start button is not full-width: it is a wide button, not a bar, so it
     * is capped at this width and centred. A narrower screen still takes the
     * button at its own width.
     */
    val StartButtonMaxWidth: Dp = 280.dp

    /**
     * How many lines the last-recipe title may take on the start button: two
     * lines fit a normal name, a longer one is ellipsised.
     */
    const val StartRecipeLabelMaxLines: Int = 2

    /** Gap between the last start button and the «ANVstudio» caption. */
    val StartFooterGap: Dp = 12.dp

    /**
     * How close the «ANVstudio.SmallyCook» caption comes to the card's bottom:
     * almost touching it, so the caption reads as a stamp on the card rather
     * than a row of the list.
     */
    val StartFooterPadding: Dp = 4.dp

    /** Fixed bottom inset under the caption so it stays visible on any screen. */
    val StartFooterBottom: Dp = 4.dp
}
