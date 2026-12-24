package com.sk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sk.app.data.model.Recipe
import com.sk.app.data.model.SampleRecipes
import com.sk.app.ui.recipe.RecipeDetailScreen
import com.sk.app.ui.recipe.RecipeListScreen
import com.sk.app.ui.theme.SkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkTheme {
                var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        val recipe = selectedRecipe
                        if (recipe == null) {
                            RecipeListScreen(
                                recipes = SampleRecipes.all,
                                onRecipeClick = { selectedRecipe = it }
                            )
                        } else {
                            RecipeDetailScreen(
                                recipe = recipe,
                                onBackClick = { selectedRecipe = null }
                            )
                        }
                    }
                }
            }
        }
    }
}
