package com.sk.app.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview

/**
 * Slowly "breathing" milky backdrop.
 *
 * Four huge, very soft radial blobs drift across the surface on irregular
 * paths — each one sums two sines with different periods and an irrational
 * phase offset, so the loops never repeat exactly and the motion feels random
 * rather than circular.
 *
 * The animation state is read *inside* the Canvas lambda, so a new frame only
 * invalidates the drawing of this one Canvas and never recomposes the content
 * sitting on top of it.
 */
@Composable
fun SkBreathingBackground(
    modifier: Modifier = Modifier,
    periodMillis: Int = 20_000,
    intensity: Float = 1f
) {
    val isPreview = LocalInspectionMode.current

    // Time driver: 0f -> 1f over the full cycle. On preview it is frozen at 0.25f
    // so screenshot-style renders stay deterministic and cheap.
    val phase: State<Float> = if (isPreview) {
        remember { mutableFloatStateOf(0.25f) }
    } else {
        rememberInfiniteTransition(label = "breathing").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = periodMillis, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    }

    val scheme = MaterialTheme.colorScheme

    // Light scheme is low-contrast: its accent roles sit close to the surface, so
    // it borrows the darker on-container roles and a higher alpha, while the dark
    // scheme keeps the accent roles that already read well.
    val isDark = scheme.surface.luminance() < 0.5f
    val (warm, neutral, shadow) = if (isDark) {
        Triple(scheme.primary, scheme.secondary, scheme.surfaceDim)
    } else {
        Triple(scheme.onPrimaryContainer, scheme.onSurfaceVariant, scheme.outline)
    }
    val alphaBoost = if (isDark) 1f else 1.7f

    // Vertical wash. In the light scheme the top is pulled up to almost pure
    // white (the milky surface alone was too close to the bottom) and the bottom
    // is darkened with the on-surface role at a higher alpha.
    val topTint = if (isDark) scheme.surface else Color.White
    val bottomTint = if (isDark) scheme.surfaceDim else scheme.onSurface
    val bottomAlpha = if (isDark) 1f else 0.6f

    val blobs = remember(isDark) { blobSeeds() }

    Canvas(modifier = modifier) {
        // Reading the state here (inside the draw lambda) is what makes this
        // Canvas depend on it: every animation tick invalidates the drawing of
        // this node only, without recomposing the content above it.
        val currentPhase = phase.value

        val w = size.width
        val h = size.height

        // Flat base first; the vertical wash is painted *after* the blobs so
        // they cannot wash it out (they used to raise the bottom back to the
        // surface tone, which is why the gradient read as flat).
        drawRect(color = topTint)

        val a = intensity * alphaBoost

        blobs.forEach { blob ->
            // Irregular drift: two sines with incommensurate frequencies. Their sum
            // produces a Lissajous-like path that never settles into a circle.
            val t = currentPhase * 2f * Math.PI.toFloat()

            // Amplitude is a fraction of the screen dimension, so it must be
            // scaled by w / h — otherwise it would be a sub-pixel shake.
            val dx = w * blob.ampX * (
                0.7f * kotlin.math.sin(t * blob.fx1 + blob.px) +
                    0.5f * kotlin.math.sin(t * blob.fx2 + blob.px * 1.7f)
                )
            val dy = h * blob.ampY * (
                0.7f * kotlin.math.cos(t * blob.fy1 + blob.py) +
                    0.5f * kotlin.math.cos(t * blob.fy2 + blob.py * 1.7f)
                )

            val centre = Offset(blob.baseX * w + dx, blob.baseY * h + dy)

            // Very large radius: the gradient never reaches its zero stop inside
            // the screen, so no blob can show a hard edge.
            val radius = maxOf(w, h) * blob.radiusScale

            drawBlob(
                centre = centre,
                radius = radius,
                color = when (blob.tone) {
                    0 -> warm
                    1 -> neutral
                    2 -> shadow
                    else -> shadow
                },
                alpha = (blob.alpha * a).coerceAtMost(0.85f)
            )
        }

        // Vertical wash on top of the blobs. In the light scheme the top gets a
        // near-white veil (so it reaches almost pure white despite the blobs
        // underneath) and the bottom gets the darker tint.
        val topVeil = if (isDark) 0f else 0.72f
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to topTint.copy(alpha = topVeil),
                    0.45f to topTint.copy(alpha = 0f),
                    1f to bottomTint.copy(alpha = bottomAlpha)
                )
            )
        )
    }
}

/** Immutable description of one drifting blob — keeps the draw lambda allocation-free. */
private data class BlobSeed(
    val baseX: Float,
    val baseY: Float,
    val ampX: Float,
    val ampY: Float,
    val fx1: Float,
    val fx2: Float,
    val fy1: Float,
    val fy2: Float,
    val px: Float,
    val py: Float,
    val radiusScale: Float,
    val alpha: Float,
    val tone: Int
)

/**
 * Irrational phase offsets and incommensurate frequency pairs give every blob a
 * path that never repeats within the animation cycle.
 */
private fun blobSeeds(): List<BlobSeed> = listOf(
    // Frequencies MUST be integers: phase wraps 0 -> 1 -> 0, and only with
    // integer multipliers is sin(2π·0·f) == sin(2π·1·f), so the path closes and
    // the loop has no visible jump. Different integer pairs per blob keep the
    // trajectories from syncing up.
    BlobSeed(
        baseX = 0.18f, baseY = 0.22f,
        ampX = 0.38f, ampY = 0.26f,
        fx1 = 1f, fx2 = 3f, fy1 = 2f, fy2 = 5f,
        px = 0.4f, py = 1.9f,
        radiusScale = 0.72f, alpha = 0.42f, tone = 0
    ),
    BlobSeed(
        baseX = 0.84f, baseY = 0.66f,
        ampX = 0.33f, ampY = 0.29f,
        fx1 = 2f, fx2 = 5f, fy1 = 1f, fy2 = 4f,
        px = 2.6f, py = 0.7f,
        radiusScale = 0.78f, alpha = 0.38f, tone = 1
    ),
    BlobSeed(
        baseX = 0.50f, baseY = 0.95f,
        ampX = 0.35f, ampY = 0.22f,
        fx1 = 3f, fx2 = 7f, fy1 = 2f, fy2 = 3f,
        px = 4.1f, py = 3.2f,
        radiusScale = 0.65f, alpha = 0.5f, tone = 2
    ),
    BlobSeed(
        baseX = 0.72f, baseY = 0.10f,
        ampX = 0.30f, ampY = 0.20f,
        fx1 = 4f, fx2 = 1f, fy1 = 3f, fy2 = 2f,
        px = 1.2f, py = 4.6f,
        radiusScale = 0.70f, alpha = 0.3f, tone = 1
    )
)

/** Draws one soft radial blob. */
private fun DrawScope.drawBlob(
    centre: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = centre,
            radius = radius
        ),
        radius = radius,
        center = centre
    )
}

/**
 * Convenience wrapper: fills the parent and draws the breathing backdrop behind
 * [content]. Use it instead of `Modifier.background(surface)` for screens.
 */
@Composable
fun SkBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        SkBreathingBackground(modifier = Modifier.matchParentSize())
        content()
    }
}

@Preview(showBackground = true, name = "Breathing (light)", widthDp = 420, heightDp = 900)
@Composable
private fun BreathingLightPreview() {
    SkTheme(darkTheme = false) {
        SkBreathingBackground(modifier = Modifier.fillMaxSize())
    }
}

@Preview(showBackground = true, name = "Breathing (dark)", widthDp = 420, heightDp = 900)
@Composable
private fun BreathingDarkPreview() {
    SkTheme(darkTheme = true) {
        SkBreathingBackground(modifier = Modifier.fillMaxSize())
    }
}
