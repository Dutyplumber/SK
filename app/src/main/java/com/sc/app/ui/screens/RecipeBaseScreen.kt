package com.sc.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.sc.app.ui.components.ScListItem
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.ScTopBarAction
import com.sc.app.ui.model.AllCategories
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.textFieldColors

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
 * Every spacing value comes from [ScDimens] and every row from [ScListItem], so
 * the screen matches the rest of the app without hard-coded numbers.
 */
@Composable
fun RecipeBaseScreen(
    modifier: Modifier = Modifier,
    recipes: List<Recipe> = emptyList(),
    onMenuClick: () -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = {},
    onAddRecipeClick: () -> Unit = {},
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
            ScTopAppBar(
                title = "База рецептов",
                onMenuClick = onMenuClick,
                actions = {
                    // «Плюс» — новый рецепт. Иконка та же, что действия справа
                    // в шапке «Рецепта» (голая иконка, без подложки и рипла),
                    // и с тем же зазором до правого края.
                    Spacer(Modifier.width(ScDimens.TopBarActionGap))
                    ScTopBarAction(
                        icon = Icons.Filled.Add,
                        contentDescription = "Новый рецепт",
                        onClick = onAddRecipeClick,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Spacer(Modifier.height(ScDimens.TopGap))

            // Search — «поиск по вводу»
            val searchShape = RoundedCornerShape(ScDimens.InputFieldRadius)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                // The typed text uses the item title role — one step bigger than
                // the placeholder, so what the user has entered reads first.
                textStyle = ScText.itemTitle,
                placeholder = { Text("Поиск по названию или категории", style = ScText.itemSubtitle) },
                singleLine = true,
                shape = searchShape,
                colors = textFieldColors(),
                // Без проверки орфографии: см. ScKeyboardOptions.
                keyboardOptions = ScKeyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            )

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Categories — «поиск по категориям».
            // The row scrolls edge-to-edge, so it needs its own leading pad:
            // a scrolling container ignores the Column's horizontal padding, and
            // without this the first chip is clipped by the screen edge.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = ScDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
            ) {
                categories.forEach { name ->
                    // Same press language as every other surface in the app:
                    // the shadow sinks and the fill turns white, no ripple.
                    // A selected chip is white for the same reason.
                    ScPressSurface(
                        selected = name == category,
                        onClick = { category = name },
                    ) {
                        ScPressLabel(name)
                    }
                }
            }

            Spacer(Modifier.height(ScDimens.SectionGap))

            if (visible.isEmpty()) {
                Text(
                    text = "Ничего не найдено",
                    style = ScText.itemSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = ScDimens.ScreenPadding,
                        top = ScDimens.EmptyStateTop,
                    ),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = ScDimens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    items(visible, key = { it.id }) { recipe ->
                        ScListItem(
                            title = recipe.title,
                            subtitle = recipe.category,
                            // Tapping a row opens the recipe; the screen does
                            // not know how that navigation happens.
                            onClick = { onRecipeClick(recipe) },
                        )
                    }
                    item { Spacer(Modifier.height(ScDimens.ListEndGap)) }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Recipe base", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeBasePreview() {
    ScTheme {
        RecipeBaseScreen(onMenuClick = {})
    }
}
