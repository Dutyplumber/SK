package com.sk.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.sk.app.ui.theme.SkElevationRaised
import com.sk.app.ui.theme.SkText

/**
 * Shared header used by every screen: raised, rounded at the bottom, with the
 * navigation (hamburger) icon when a drawer is present.
 *
 * [onBackClick] turns the left button into a back arrow instead of a hamburger:
 * a screen pushed on top of another one (a recipe) goes back, not to the menu.
 *
 * [note] is an extra word in brackets right after the title — the recipe screen
 * puts «(пересчитан)» there. The note sits on the title's baseline, so it reads
 * as a continuation of the same line; the title keeps its [SkText.screenTitle]
 * size whatever the note says.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkTopAppBar(
    title: String,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    note: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            // Baseline alignment: a smaller note hangs on the same line as the
            // title instead of sinking to its bottom edge.
            Row {
                Text(
                    text = title,
                    style = SkText.screenTitle,
                    modifier = Modifier.alignByBaseline(),
                )
                if (note != null) {
                    Text(
                        text = " ($note)",
                        // The ingredient role: the note is a label next to
                        // the name, not fine print.
                        style = SkText.itemTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
        },
        navigationIcon = {
            when {
                onBackClick != null -> IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Назад",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                onMenuClick != null -> IconButton(onClick = onMenuClick) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Меню",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.shadow(
            elevation = SkElevationRaised,
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            clip = false,
        ),
    )
}
