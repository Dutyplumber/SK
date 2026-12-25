package com.sk.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sk.app.ui.model.Recipe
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
    recipes: List<Recipe>,
    onMenuClick: () -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    modifier: Modifier = Modifier,
) = RecipeBaseScreen(
    modifier = modifier,
    recipes = recipes,
    onMenuClick = onMenuClick,
    onRecipeClick = onRecipeClick,
)

/**
 * The recipe detail screen. [recipe] is looked up from the base by the key's
 * id; a missing recipe (deleted by an import while the screen was open) shows
 * the not-found state instead of crashing.
 */
@Composable
fun RecipeDetailDestination(
    recipe: Recipe?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) = if (recipe == null) {
    RecipeNotFoundScreen(modifier = modifier, onBackClick = onBackClick)
} else {
    RecipeDetailScreen(
        recipe = recipe,
        modifier = modifier,
        onBackClick = onBackClick,
    )
}

@Composable
fun OptionsDestination(
    textScale: TextScaleStep,
    onTextScaleChange: (TextScaleStep) -> Unit,
    databaseStatus: DatabaseStatus?,
    lastExportLabel: String?,
    onExportDatabase: () -> Unit,
    onImportDatabase: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) = OptionsScreen(
    modifier = modifier,
    textScale = textScale,
    onTextScaleChange = onTextScaleChange,
    databaseStatus = databaseStatus,
    lastExportLabel = lastExportLabel,
    onExportDatabase = onExportDatabase,
    onImportDatabase = onImportDatabase,
    onMenuClick = onMenuClick,
)
