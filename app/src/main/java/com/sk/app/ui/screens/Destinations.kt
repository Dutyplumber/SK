package com.sk.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sk.app.ui.theme.TextScaleStep

/**
 * Thin wrappers that bind a screen composable to a destination.
 *
 * Each destination owns exactly one screen file; these helpers exist so
 * [com.sk.app.ui.App] stays free of screen-specific plumbing (text scale,
 * navigation callbacks) and so adding a screen means adding one entry here
 * plus one branch in the `when`.
 */

@Composable
fun RecipeBaseDestination(
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) = RecipeBaseScreen(modifier = modifier, onMenuClick = onMenuClick)

@Composable
fun OptionsDestination(
    textScale: TextScaleStep,
    onTextScaleChange: (TextScaleStep) -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) = OptionsScreen(
    modifier = modifier,
    textScale = textScale,
    onTextScaleChange = onTextScaleChange,
    onMenuClick = onMenuClick,
)
