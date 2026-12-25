package com.sc.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.theme.TextScaleStep

/**
 * Thin wrappers that bind a screen composable to a destination.
 *
 * Each destination owns exactly one screen file; these helpers exist so
 * [com.sc.app.ui.App] stays free of screen-specific plumbing (text scale,
 * navigation callbacks) and so adding a screen means adding one entry here
 * plus one branch in the `when`.
 */

/**
 * The landing screen: the logo card with three buttons. Each button passes
 * through its own callback — the screen knows nothing about navigation.
 */
@Composable
fun StartDestination(
    lastRecipeTitle: String?,
    onRecipeBaseClick: () -> Unit,
    onRecipeClick: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier,
) = StartScreen(
    modifier = modifier,
    lastRecipeTitle = lastRecipeTitle,
    onRecipeBaseClick = onRecipeBaseClick,
    onRecipeClick = onRecipeClick,
    onOptionsClick = onOptionsClick,
)

@Composable
fun RecipeBaseDestination(
    recipes: List<Recipe>,
    onMenuClick: () -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    modifier: Modifier = Modifier,
    onAddRecipeClick: () -> Unit = {},
) = RecipeBaseScreen(
    modifier = modifier,
    recipes = recipes,
    onMenuClick = onMenuClick,
    onRecipeClick = onRecipeClick,
    onAddRecipeClick = onAddRecipeClick,
)

/**
 * The recipe detail screen. [recipe] is looked up from the base by the key's
 * id; a missing recipe (deleted by an import while the screen was open) shows
 * the not-found state instead of crashing.
 *
 * [onDeleteRecipe] removes the recipe from the base; [onEditClick] and
 * [onShareClick] are the header's other two actions and are still placeholders.
 */
@Composable
fun RecipeDetailDestination(
    recipe: Recipe?,
    onBackClick: () -> Unit,
    onDeleteRecipe: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
) = if (recipe == null) {
    RecipeNotFoundScreen(modifier = modifier, onBackClick = onBackClick)
} else {
    RecipeDetailScreen(
        recipe = recipe,
        modifier = modifier,
        onBackClick = onBackClick,
        onDeleteRecipe = onDeleteRecipe,
        onEditClick = onEditClick,
        onShareClick = onShareClick,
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

/**
 * «Редактор» — создание нового рецепта. Обёртка нужна, чтобы
 * [com.sc.app.ui.App] не знал о форме редактора: экран отдаёт готовый рецепт
 * через [onSave], приложение пишет его в базу.
 */
@Composable
fun RecipeEditorDestination(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: (Recipe) -> Unit = {},
) = RecipeEditorScreen(
    modifier = modifier,
    onBackClick = onBackClick,
    onSave = onSave,
)
