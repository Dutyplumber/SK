package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import java.util.Locale

/**
 * «Продукт» — карточка одного продукта из базы КБЖУ.
 *
 * Показывает название, бренд/категорию (подписи под названием) и КБЖУ на 100 г.
 * Ничего не редактирует — только смотрит.
 *
 * Продукт берётся по [productId] из [ProductsDb] (база ассетная, в памяти
 * ничего не держим). Пока грузится — пусто; если id не нашёлся — говорим об этом.
 */
@Composable
fun ProductDetailScreen(
    productId: Long,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var product by remember { mutableStateOf<ProductsDb.Product?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(productId) {
        product = ProductsDb.byId(context, productId)
        loaded = true
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "Продукт",
                onBackClick = onBackClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScDimens.ScreenPadding,
                    vertical = ScDimens.TopGap,
                ),
            verticalArrangement = Arrangement.spacedBy(ScDimens.SectionGap),
        ) {
            val p = product
            if (p == null) {
                if (loaded) {
                    Text(
                        text = "Продукт не найден",
                        style = ScText.main,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = ScDimens.EmptyStateTop),
                    )
                }
                return@Column
            }

            // Название — отдельной карточкой под шапкой, как на «Рецепте».
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    Text(
                        text = p.name,
                        style = ScText.recipeTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val caption = listOf(p.brand, p.category)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (caption.isNotBlank()) {
                        Text(
                            text = caption,
                            style = ScText.main,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // КБЖУ одной карточкой: четыре колонки, как на этикетке.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    Text(
                        text = "На 100 г",
                        style = ScText.main,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        MacroCell("Ккал", p.kcal, bold = true, modifier = Modifier.weight(1f))
                        MacroCell("Белки", p.protein, modifier = Modifier.weight(1f))
                        MacroCell("Жиры", p.fat, modifier = Modifier.weight(1f))
                        MacroCell("Углеводы", p.carb, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Ячейка КБЖУ: подпись сверху, число снизу. */
@Composable
private fun MacroCell(
    label: String,
    value: Double,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScDimens.StartStatsLineGap),
    ) {
        Text(
            text = label,
            style = ScText.main,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatNumber(value),
            style = if (bold) ScText.buttons else ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** «313.0» → «313», «12.6» → «12,6» — как на этикетке. */
private fun formatNumber(value: Double): String =
    if (value == value.toInt().toDouble()) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value).replace('.', ',')
    }

@Preview(showBackground = true, name = "Product", widthDp = 420, heightDp = 900)
@Composable
private fun ProductDetailPreview() {
    ScTheme {
        ProductDetailScreen(productId = 0)
    }
}
