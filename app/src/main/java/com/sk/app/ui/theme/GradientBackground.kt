package com.sk.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview

/**
 * Static vertical greyscale backdrop: near-white at the top, mid-grey at the
 * bottom. The app is light-only, so there is a single gradient.
 */
@Composable
fun SkBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SkGradientTopLight, SkGradientBottomLight))),
    ) {
        content()
    }
}

@Preview(name = "Gradient", widthDp = 420, heightDp = 900)
@Composable
private fun GradientPreview() {
    SkTheme {
        SkBackground(modifier = Modifier.fillMaxSize()) {}
    }
}
