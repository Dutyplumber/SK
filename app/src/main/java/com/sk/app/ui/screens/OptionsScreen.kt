package com.sk.app.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sk.app.ui.components.SkTopAppBar
import com.sk.app.ui.theme.SkCard
import com.sk.app.ui.theme.SkDimens
import com.sk.app.ui.theme.SkElevationPressed
import com.sk.app.ui.theme.SkElevationRaised
import com.sk.app.ui.theme.SkPressedContainer
import com.sk.app.ui.theme.SkText
import com.sk.app.ui.theme.SkTheme
import com.sk.app.ui.theme.TextScaleStep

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
    onMenuClick: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            SkTopAppBar(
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
                    horizontal = SkDimens.ScreenPadding,
                    vertical = SkDimens.TopGap,
                ),
            verticalArrangement = Arrangement.spacedBy(SkDimens.SectionGap),
        ) {
            SkCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = SkDimens.CardPaddingH,
                        vertical = SkDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(SkDimens.ItemGap),
                ) {
                    Text("Размер текста", style = SkText.heading)

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SkDimens.ItemGap),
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

            Spacer(Modifier.height(SkDimens.ListEndGap))
        }
    }
}

/**
 * One option button: the same elevated look as every other button in the app.
 *
 * The selected one is filled with [SkPressedContainer] — the same white a
 * pressed surface shows — so "selected" and "being pressed" share one
 * vocabulary: white means the option the user is dealing with right now.
 *
 * There is no ripple: a press sinks the button ([SkElevationPressed]) and, for
 * an unselected option, flashes it white.
 */
@Composable
private fun OptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    ElevatedButton(
        onClick = onClick,
        modifier = modifier,
        interactionSource = interactionSource,
        elevation = ButtonDefaults.elevatedButtonElevation(
            defaultElevation = SkElevationRaised,
            pressedElevation = SkElevationPressed,
        ),
        colors = ButtonDefaults.elevatedButtonColors(
            // While pressed the button is white whether or not it is selected.
            containerColor = if (selected || pressed) {
                SkPressedContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Text(label) }
}

@Preview(showBackground = true, name = "Options", widthDp = 420, heightDp = 900)
@Composable
private fun OptionsPreview() {
    SkTheme {
        OptionsScreen()
    }
}
