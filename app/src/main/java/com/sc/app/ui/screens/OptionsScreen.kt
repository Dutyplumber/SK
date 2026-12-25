package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.TextScaleStep

/**
 * A one-off message from the database buttons.
 *
 * [id] makes each event unique: the same text said twice in a row ("База
 * выгружена", then again "База выгружена") has to show twice, and a
 * `LaunchedEffect` keyed by the text alone would swallow the second one.
 */
data class DatabaseStatus(val id: Long, val message: String)

/**
 * «Опции» — app settings.
 *
 * Layout follows the recipe base screen: same top bar, same card, same
 * spacing tokens, same raised button style.
 */
@Composable
fun OptionsScreen(
    modifier: Modifier = Modifier,
    textScale: TextScaleStep = TextScaleStep.Default,
    onTextScaleChange: (TextScaleStep) -> Unit = {},
    databaseStatus: DatabaseStatus? = null,
    lastExportLabel: String? = null,
    onExportDatabase: () -> Unit = {},
    onImportDatabase: () -> Unit = {},
    onMenuClick: () -> Unit = {},
) {
    // Export/import results pop up as a message at the bottom of the screen
    // instead of leaving a line of text on the card.
    //
    // Keyed by the event id, not by the text: two exports in a row say the same
    // thing, and a key that does not change would swallow the second message.
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(databaseStatus?.id) {
        val message = databaseStatus?.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // A message is a notification, not part of the page: it uses the
        // app's card look (grey surface, raised shadow) rather than M3's
        // dark inverse surface, which would be the darkest thing on screen.
        snackbarHost = { SnackbarHost(snackbarHostState, snackbar = { ScSnackbar(it) }) },
        topBar = {
            ScTopAppBar(
                title = "Опции",
                onMenuClick = onMenuClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScDimens.ScreenPadding,
                    vertical = ScDimens.TopGap,
                ),
            verticalArrangement = Arrangement.spacedBy(ScDimens.SectionGap),
        ) {
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Размер текста")

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        TextScaleStep.entries.forEach { step ->
                            OptionButton(
                                label = step.label,
                                selected = step == textScale,
                                onClick = { onTextScaleChange(step) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "База рецептов")

                    Spacer(Modifier.height(2.dp))

                    // The two database commands are stacked, each one taking
                    // the full width of the card: they are not a choice between
                    // two equal options (that row is the text size above), they
                    // are two separate actions, and a full-width surface is the
                    // easiest thing to hit.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        DatabaseButton(
                            label = "Выгрузить базу",
                            onClick = onExportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DatabaseButton(
                            label = "Загрузить базу",
                            onClick = onImportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (lastExportLabel != null) {
                        Text(
                            text = lastExportLabel,
                            // The same role as the button label, so the line
                            // reads as part of the button row, not as fine print.
                            style = ScText.itemSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(ScDimens.ListEndGap))
        }
    }
}

/**
 * Card section heading — same role and size as the screen title in the top bar,
 * so a card heading reads as a section of this screen, not as a list item.
 */
@Composable
private fun CardHeading(text: String) {
    Text(text = text, style = ScText.screenTitle)
}

/**
 * A short message that appears over the screen and goes away by itself.
 *
 * Neutral gray like every [ScCard] — M3's default snackbar is a dark inverse
 * surface, which would be the darkest element in a purely light app.
 */
@Composable
private fun ScSnackbar(data: SnackbarData) {
    ScCard(modifier = Modifier.fillMaxWidth().padding(ScDimens.ScreenPadding)) {
        Text(
            text = data.visuals.message,
            style = ScText.itemSubtitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                horizontal = ScDimens.CardPaddingH,
                vertical = ScDimens.CardPaddingV,
            ),
        )
    }
}

/**
 * One of the two database actions. Same look as [OptionButton] but permanently
 * in its "idle" state: it is a command, not a choice, so it never stays white
 * after the finger is lifted — it only flashes white while pressed.
 */
@Composable
private fun DatabaseButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScPressSurface(
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.ButtonPaddingV,
        ),
        onClick = onClick,
    ) {
        ScPressLabel(label)
    }
}

/**
 * One option button: the same [ScPressSurface] as every other tappable surface
 * in the app.
 *
 * The selected one is white — the same tone a pressed surface shows — so
 * "selected" and "being pressed" share one vocabulary: white means "the option
 * the user is dealing with right now".
 */
@Composable
private fun OptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScPressSurface(
        modifier = modifier,
        selected = selected,
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.ButtonPaddingV,
        ),
        onClick = onClick,
    ) {
        ScPressLabel(label)
    }
}

@Preview(showBackground = true, name = "Options", widthDp = 420, heightDp = 900)
@Composable
private fun OptionsPreview() {
    ScTheme {
        OptionsScreen()
    }
}
