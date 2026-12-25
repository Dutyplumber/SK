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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.components.ScListItem
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.ScTopBarAction
import com.sc.app.ui.model.AllCategories
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme

/**
 * «База рецептов» — главный экран приложения.
 *
 * Раскладка: приподнятая шапка с гамбургером, поле поиска, горизонтальный ряд
 * чипов категорий и список рецептов. Список фильтруют и текст запроса,
 * и категория.
 *
 * [recipes] — загруженная база (см. `RecipeRepository`): сам экран ничего не
 * знает о хранилище, поэтому и превью, и экран остаются честными.
 *
 * Каждый отступ берётся из [ScDimens], а каждая строка — из [ScListItem], так
 * что экран совпадает с остальным приложением без зашитых чисел.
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

    // «Все» — первый чип и означает «без фильтра по категории».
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
                        painter = painterResource(R.drawable.sc_ic_add),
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

            // Поиск — «поиск по вводу»
            ScTextField(
                value = query,
                onValueChange = { query = it },
                // Набранный текст использует роль названия строки — на ступень
                // крупнее плейсхолдера, чтобы введённое читалось первым.
                textStyle = ScText.listPositions,
                placeholder = "название или категория",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScDimens.ScreenPadding),
            )

            Spacer(Modifier.height(ScDimens.SectionGap))

            // Категории — «поиск по категориям».
            // Ряд скроллится от края до края, поэтому ему нужен свой отступ
            // слева: скроллящийся контейнер игнорирует горизонтальный padding
            // Column, и без этого первый чип срезался бы краем экрана.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = ScDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
            ) {
                categories.forEach { name ->
                    // То же поведение нажатия, что у всех поверхностей в приложении:
                    // тень проседает, заливка белеет, без рипла.
                    // Выбранный чип белый по той же причине.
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
                    style = ScText.main,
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
                            // Тап по строке открывает рецепт; экран не знает,
                            // как именно происходит эта навигация.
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
