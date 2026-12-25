package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScTheme

/**
 * «Редактор» — создание нового рецепта.
 *
 * Экран пустой: пока это только шапка с кнопкой «назад», содержимое
 * появится следующим шагом. Открывается из меню («Новый рецепт») и с базы
 * рецептов (иконка «плюс» в шапке).
 *
 * Шапка — та же [ScTopAppBar] с `onBackClick`, что у «Рецепта»: экран
 * кладётся поверх предыдущего, поэтому слева стрелка, а не гамбургер.
 */
@Composable
fun RecipeEditorScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "Новый рецепт",
                onBackClick = onBackClick,
            )
        },
    ) { padding ->
        // Заглушка до появления формы: контейнер под шапкой уже на месте,
        // чтобы следующий шаг просто положил в него поля.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }
}

@Preview(showBackground = true, name = "Recipe editor", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeEditorPreview() {
    ScTheme {
        RecipeEditorScreen()
    }
}
