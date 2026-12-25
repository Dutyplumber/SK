package com.sk.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.sk.app.ui.components.SkListItem
import com.sk.app.ui.components.SkTopAppBar
import com.sk.app.ui.model.AllCategories
import com.sk.app.ui.model.Recipe
import com.sk.app.ui.model.RecipeCategories
import com.sk.app.ui.theme.SkDimens
import com.sk.app.ui.theme.SkPressLabel
import com.sk.app.ui.theme.SkPressSurface
import com.sk.app.ui.theme.SkText
import com.sk.app.ui.theme.SkTheme
import com.sk.app.ui.theme.textFieldColors

/**
 * «База рецептов» — the app's main screen.
 *
 * Layout: raised top bar with a hamburger, a search field, a horizontal row of
 * category chips, and the recipe list. Both the text query and the category
 * filter the list.
 *
 * [recipes] is the loaded base (see `RecipeRepository`): the screen itself
 * knows nothing about storage, which keeps the preview and the screen honest.
 *
 * Every spacing value comes from [SkDimens] and every row from [SkListItem], so
 * the screen matches the rest of the app without hard-coded numbers.
 */
@Composable
fun RecipeBaseScreen(
    modifier: Modifier = Modifier,
    recipes: List<Recipe> = emptyList(),
    onMenuClick: () -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AllCategories) }

    // «Все» is the first chip and means "no category filter".
    val categories = remember { listOf(AllCategories) + RecipeCategories }

    val visible = remember(recipes, query, category) {
        recipes.filter { recipe ->
            val byCategory = (category == AllCategories) || (recipe.category == category)
            val byQuery = query.isBlank() ||
                recipe.title.contains(query, ignoreCase = true) ||
                recipe.category.contains(query, ignoreCase = true)
            byCategory && byQuery
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            SkTopAppBar(
                title = "База рецептов",
                onMenuClick = onMenuClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Spacer(Modifier.height(SkDimens.TopGap))

            // Search — «поиск по вводу»
            val searchShape = RoundedCornerShape(SkDimens.InputFieldRadius)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                // The typed text uses the item title role — one step bigger than
                // the placeholder, so what the user has entered reads first.
                textStyle = SkText.itemTitle,
                placeholder = { Text("Поиск по названию или категории", style = SkText.itemSubtitle) },
                singleLine = true,
                shape = searchShape,
                colors = textFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SkDimens.ScreenPadding),
            )

            Spacer(Modifier.height(SkDimens.SectionGap))

            // Categories — «поиск по категориям».
            // The row scrolls edge-to-edge, so it needs its own leading pad:
            // a scrolling container ignores the Column's horizontal padding, and
            // without this the first chip is clipped by the screen edge.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SkDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(SkDimens.ItemGap),
            ) {
                categories.forEach { name ->
                    // Same press language as every other surface in the app:
                    // the shadow sinks and the fill turns white, no ripple.
                    // A selected chip is white for the same reason.
                    SkPressSurface(
                        selected = name == category,
                        onClick = { category = name },
                    ) {
                        SkPressLabel(name)
                    }
                }
            }

            Spacer(Modifier.height(SkDimens.SectionGap))

            if (visible.isEmpty()) {
                Text(
                    text = "Ничего не найдено",
                    style = SkText.itemSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = SkDimens.ScreenPadding,
                        top = SkDimens.EmptyStateTop,
                    ),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = SkDimens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(SkDimens.ItemGap),
                ) {
                    items(visible, key = { it.id }) { recipe ->
                        SkListItem(
                            title = recipe.title,
                            subtitle = recipe.category,
                            trailing = ingredientsLabel(recipe.ingredients.size),
                            // Tapping a row opens the recipe; the screen does
                            // not know how that navigation happens.
                            onClick = { onRecipeClick(recipe) },
                        )
                    }
                    item { Spacer(Modifier.height(SkDimens.ListEndGap)) }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Recipe base", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeBasePreview() {
    SkTheme {
        RecipeBaseScreen(onMenuClick = {})
    }
}

/** Russian plural for the ingredient counter shown on the right of a row. */
private fun ingredientsLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    val word = when {
        mod10 == 1 && mod100 != 11 -> "ингредиент"
        mod10 in 2..4 && mod100 !in 12..14 -> "ингредиента"
        else -> "ингредиентов"
    }
    return "$count $word"
}
