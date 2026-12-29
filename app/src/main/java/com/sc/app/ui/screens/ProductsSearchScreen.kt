package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.data.ProductsDb
import com.sc.app.ui.components.ScListItem
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme

/**
 * «База продуктов» — пробный экран: поиск по базе КБЖУ.
 *
 * Пока показывает только названия: цель — глазами оценить, стоит ли база
 * того (что находится, что нет). КБЖУ и связь с рецептами — следующим шагом.
 *
 * Поиск идёт по набранному тексту с задержкой (запрос по sqlite на каждую
 * букву не нужен), на пустом поле выдачи нет — всю базу не показываем.
 */
@Composable
fun ProductsSearchScreen(
    modifier: Modifier = Modifier,
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    // Тап по продукту — открыть его карточку (или просто показать КБЖУ).
    onProductClick: (ProductsDb.Product) -> Unit = {},
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ProductsDb.Product>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }

    // Ищем, когда меняется запрос. Пустая строка — сразу пусто, без запроса.
    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            searched = false
        } else {
            results = ProductsDb.search(context, query)
            searched = true
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "База продуктов",
                onMenuClick = onMenuClick,
                onBackClick = onBackClick,
            ) {
                Spacer(Modifier.height(ScDimens.TopGap))
                ScTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = ScText.listPositions,
                    placeholder = "название продукта",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScDimens.ScreenPadding),
                )
                Spacer(Modifier.height(ScDimens.SectionGap))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                query.isBlank() -> Text(
                    text = "Начните вводить название продукта",
                    style = ScText.main,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = ScDimens.ScreenPadding,
                        top = ScDimens.EmptyStateTop,
                    ),
                )
                results.isEmpty() && searched -> Text(
                    text = "Ничего не найдено",
                    style = ScText.main,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = ScDimens.ScreenPadding,
                        top = ScDimens.EmptyStateTop,
                    ),
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = ScDimens.ScreenPadding),
                    contentPadding = PaddingValues(top = ScDimens.ListTopGap),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ListItemGap),
                ) {
                    items(results, key = { it.id }) { product ->
                        ScListItem(
                            title = product.name,
                            onClick = { onProductClick(product) },
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Products search", widthDp = 420, heightDp = 900)
@Composable
private fun ProductsSearchPreview() {
    ScTheme {
        ProductsSearchScreen()
    }
}
