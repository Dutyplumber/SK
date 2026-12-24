package com.sk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sk.app.ui.theme.SkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkTheme {
                // РЎРѕР·РґР°РµРј СЃРїРёСЃРѕРє СЂРµС†РµРїС‚РѕРІ
                val recipes = remember {
                    listOf(
                        Recipe(
                            id = 1,
                            title = "Р‘Р»РёРЅС‹",
                            ingredients = listOf("РњСѓРєР° вЂ” 500 Рі", "РњРѕР»РѕРєРѕ вЂ” 1 Р»", "РЇР№С†Р° вЂ” 3 С€С‚", "РЎР°С…Р°СЂ вЂ” 2 СЃС‚.Р»."),
                            instructions = "РЎРјРµС€Р°С‚СЊ РІСЃРµ РёРЅРіСЂРµРґРёРµРЅС‚С‹ Рё Р¶Р°СЂРёС‚СЊ РЅР° СЂР°Р·РѕРіСЂРµС‚РѕР№ СЃРєРѕРІРѕСЂРѕРґРµ."
                        ),
                        Recipe(
                            id = 2,
                            title = "РћРјР»РµС‚",
                            ingredients = listOf("РЇР№С†Р° вЂ” 3 С€С‚", "РњРѕР»РѕРєРѕ вЂ” 50 РјР»", "РЎРѕР»СЊ вЂ” РїРѕ РІРєСѓСЃСѓ"),
                            instructions = "Р’Р±РёС‚СЊ СЏР№С†Р° СЃ РјРѕР»РѕРєРѕРј, РІС‹Р»РёС‚СЊ РЅР° СЃРєРѕРІРѕСЂРѕРґСѓ Рё Р¶Р°СЂРёС‚СЊ РґРѕ РіРѕС‚РѕРІРЅРѕСЃС‚Рё."
                        ),
                        Recipe(
                            id = 3,
                            title = "РЎС‹СЂРЅРёРєРё",
                            ingredients = listOf("РўРІРѕСЂРѕРі вЂ” 500 Рі", "РЇР№С†Рѕ вЂ” 1 С€С‚", "РњСѓРєР° вЂ” 3 СЃС‚.Р».", "РЎР°С…Р°СЂ вЂ” 2 СЃС‚.Р»."),
                            instructions = "РЎРјРµС€Р°С‚СЊ РІСЃС‘, СЃС„РѕСЂРјРёСЂРѕРІР°С‚СЊ СЃС‹СЂРЅРёРєРё Рё РѕР±Р¶Р°СЂРёС‚СЊ СЃ РґРІСѓС… СЃС‚РѕСЂРѕРЅ."
                        ),
                        Recipe(
                            id = 4,
                            title = "РџРµР»СЊРјРµРЅРё",
                            ingredients = listOf(
                                "РњСѓРєР° вЂ” 400 Рі",
                                "Р’РѕРґР° вЂ” 150 РјР»",
                                "РЇР№С†Рѕ вЂ” 1 С€С‚",
                                "Р¤Р°СЂС€ РјСЏСЃРЅРѕР№ вЂ” 500 Рі",
                                "Р›СѓРє вЂ” 1 С€С‚",
                                "РЎРѕР»СЊ, РїРµСЂРµС† вЂ” РїРѕ РІРєСѓСЃСѓ"
                            ),
                            instructions = "Р—Р°РјРµСЃРёС‚СЊ С‚РµСЃС‚Рѕ РёР· РјСѓРєРё, РІРѕРґС‹ Рё СЏР№С†Р°, РґР°С‚СЊ РѕС‚РґРѕС…РЅСѓС‚СЊ 30 РјРёРЅСѓС‚. РЎРјРµС€Р°С‚СЊ С„Р°СЂС€ СЃ РјРµР»РєРѕ РЅР°СЂРµР·Р°РЅРЅС‹Рј Р»СѓРєРѕРј, СЃРѕР»СЊСЋ Рё РїРµСЂС†РµРј. Р Р°СЃРєР°С‚Р°С‚СЊ С‚РµСЃС‚Рѕ, РІС‹СЂРµР·Р°С‚СЊ РєСЂСѓР¶РѕС‡РєРё, РїРѕР»РѕР¶РёС‚СЊ РЅР°С‡РёРЅРєСѓ Рё СЃР»РµРїРёС‚СЊ РїРµР»СЊРјРµРЅРё. Р’Р°СЂРёС‚СЊ РІ РєРёРїСЏС‰РµР№ РїРѕРґСЃРѕР»РµРЅРЅРѕР№ РІРѕРґРµ 7вЂ“10 РјРёРЅСѓС‚."
                        )
                    )
                }

                // РҐСЂР°РЅРёРј РІС‹Р±СЂР°РЅРЅС‹Р№ СЂРµС†РµРїС‚
                var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        if (selectedRecipe == null) {
                            // Р­РєСЂР°РЅ СЃРїРёСЃРєР°
                            RecipeListScreen(
                                recipes = recipes,
                                onRecipeClick = { recipe -> selectedRecipe = recipe }
                            )
                        } else {
                            // Р­РєСЂР°РЅ РґРµС‚Р°Р»РµР№
                            RecipeDetailScreen(
                                recipe = selectedRecipe!!,
                                onBackClick = { selectedRecipe = null }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecipeListScreen(
    recipes: List<Recipe>,
    onRecipeClick: (Recipe) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(recipes) { recipe ->
            Card(
                onClick = { onRecipeClick(recipe) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = recipe.title,
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    }
}

@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Р”РµС‚Р°Р»Рё СЂРµС†РµРїС‚Р°") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "РќР°Р·Р°Рґ")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "РРЅРіСЂРµРґРёРµРЅС‚С‹:",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            recipe.ingredients.forEach { ingredient ->
                Text(text = "вЂў $ingredient", modifier = Modifier.padding(vertical = 2.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "РРЅСЃС‚СЂСѓРєС†РёСЏ:",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            Text(text = recipe.instructions)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.TopAppBar(
        title = title,
        navigationIcon = navigationIcon,
        modifier = modifier
    )
}