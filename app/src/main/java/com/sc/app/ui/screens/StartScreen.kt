package com.sc.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme

/**
 * «Старт» — the first screen the app opens on.
 *
 * One large card fills almost the whole screen (a thin strip of the gradient
 * stays visible around it, so it still reads as a raised sheet like every
 * other card). Inside:
 *
 *  - the logo, large, at the top — [R.drawable.sclogosolid], the solid variant
 *    on a white background (the drawer uses the transparent one);
 *  - three buttons a bit below the vertical centre: База рецептов, Рецепт,
 *    Опции;
 *  - a stamp «ANVstudio.SmallyCook» almost glued to the card's bottom edge.
 *
 * Nothing here knows where the buttons lead: the app passes the three
 * callbacks, so the screen stays previewable and navigation lives in `App`.
 *
 * «Рецепт» opens the recipe the user looked at last — its title is written on
 * the button itself, up to two lines ([lastRecipeTitle] = null means nothing
 * is remembered yet, and the button says «Рецепт не выбран» instead).
 */
@Composable
fun StartScreen(
    modifier: Modifier = Modifier,
    lastRecipeTitle: String? = null,
    onRecipeBaseClick: () -> Unit = {},
    onRecipeClick: () -> Unit = {},
    onOptionsClick: () -> Unit = {},
) {
    // The card is the page here, so it keeps a small rim of the gradient
    // around it. System bars are padded outside the card: the sheet itself
    // runs edge to edge, only its content is kept clear of the bars.
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(ScDimens.StartCardPadding),
    ) {
        ScCard(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The logo has a card of its own: the picture sits on its own
                // raised sheet, as if the recipe card were on the table. The
                // picture fills the card edge to edge and is clipped by the
                // same radius, so no grey frame shows around it: the card is
                // exactly the logo's size.
                Spacer(Modifier.height(ScDimens.StartLogoTop))
                ScCard(modifier = Modifier.size(ScDimens.StartLogoSize)) {
                    Image(
                        painter = painterResource(R.drawable.sclogosolid),
                        contentDescription = "Смоля кухня",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // The buttons sit right under the logo card, a bit above the
                // screen's middle, and the weight below them pushes them up
                // rather than letting them slide to the footer.
                Spacer(Modifier.height(ScDimens.StartButtonsTop))

                StartButton(
                    label = "База рецептов",
                    onClick = onRecipeBaseClick,
                )
                Spacer(Modifier.height(ScDimens.StartButtonGap))
                StartButton(
                    // The last recipe's name is the label; with no recipe yet the
                    // button itself says «Рецепт не выбран» and does nothing —
                    // there is no recipe to open and nowhere to go.
                    label = lastRecipeTitle ?: "Рецепт не выбран",
                    onClick = onRecipeClick,
                    enabled = lastRecipeTitle != null,
                    // A title can be long: two lines fit on the button, the rest
                    // is ellipsised.
                    maxLines = ScDimens.StartRecipeLabelMaxLines,
                )
                Spacer(Modifier.height(ScDimens.StartButtonGap))
                StartButton(
                    label = "Опции",
                    onClick = onOptionsClick,
                )

                Spacer(Modifier.weight(1f))

                Spacer(Modifier.height(ScDimens.StartFooterGap))

                // The stamp: fine print at the very bottom of the card, a few
                // dp above its edge. The fixed bottom inset keeps it from being
                // pushed out: the column is exactly the card's height and the
                // pressed-shadow of the buttons above is not part of the layout.
                Text(
                    text = "ANVstudio.SmallyCook",
                    style = ScText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = ScDimens.StartFooterPadding),
                )
                Spacer(Modifier.height(ScDimens.StartFooterBottom))
            }
        }
    }
}

/**
 * A start-screen button: the app's press surface — raised, sinking to white
 * while pressed, no ripple — with the label centred in it.
 */
@Composable
private fun StartButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxLines: Int = 1,
) {
    ScPressSurface(
        onClick = onClick,
        enabled = enabled,
        // A wide button, not a bar: capped and centred so none of the three
        // stretches from edge to edge of the card, and all three share one
        // width whichever label is on them.
        modifier = modifier.width(ScDimens.StartButtonMaxWidth),
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.StartButtonPaddingV,
        ),
    ) {
        Text(
            text = label,
            // The same role as a recipe card title in the search results: the
            // start buttons read exactly like the rows they lead to.
            style = ScText.listPositions,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, name = "Start", widthDp = 420, heightDp = 900)
@Composable
private fun StartPreview() {
    ScTheme {
        StartScreen()
    }
}
