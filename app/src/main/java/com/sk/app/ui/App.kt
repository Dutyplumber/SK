package com.sk.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import com.sk.app.ui.components.SkDrawerEntries
import com.sk.app.ui.components.SkNavigationDrawer
import com.sk.app.ui.components.rememberSkDrawerState
import com.sk.app.ui.screens.OptionsDestination
import com.sk.app.ui.screens.OptionsKey
import com.sk.app.ui.screens.RecipeBaseDestination
import com.sk.app.ui.screens.RecipeBaseKey
import com.sk.app.data.SettingsRepository
import com.sk.app.ui.theme.SkBackground
import com.sk.app.ui.theme.SkTheme
import com.sk.app.ui.theme.TextScaleStep

/**
 * App root: theme, gradient backdrop, drawer and the navigation graph.
 *
 * Navigation is [NavDisplay] from Navigation 3 — the app owns the back stack
 * ([rememberNavBackStack]) and maps each key to content through
 * [entryProvider]. Adding a screen means adding a `@Serializable` key in
 * `screens/Destination.kt`, a branch to the `entryProvider` below, and (if it
 * is reachable from the menu) a drawer entry.
 *
 * `rememberViewModelStoreNavEntryDecorator()` scopes a `ViewModel` to a single
 * back-stack entry, so state is dropped when that entry is popped.
 */
@Composable
fun App() {
    // Settings live in Preferences DataStore, so the chosen text size survives
    // app restarts and process death. The stored value is the single source of
    // truth: the UI reads it as a Flow, and the option buttons write to it.
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context.applicationContext) }

    val textScale by settings.textScale.collectAsState(initial = TextScaleStep.Default)
    val scope = rememberCoroutineScope()

    // The starting destination of the back stack.
    val backStack = rememberNavBackStack(RecipeBaseKey)

    val drawerState = rememberSkDrawerState()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    SkTheme(textScale = textScale) {
        SkBackground {
            SkNavigationDrawer(
                drawerState = drawerState,
                onEntryClick = { entry ->
                    // Replace the whole stack: drawer destinations are peers,
                    // not a hierarchy, so back should not walk through them.
                    backStack.clear()
                    backStack.add(entry.key)
                },
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider {
                        entry<RecipeBaseKey> {
                            RecipeBaseDestination(onMenuClick = openDrawer)
                        }
                        entry<OptionsKey> {
                            OptionsDestination(
                                textScale = textScale,
                                onTextScaleChange = { newScale ->
                                    scope.launch { settings.setTextScale(newScale) }
                                },
                                onMenuClick = openDrawer,
                            )
                        }
                    },
                )
            }
        }
    }
}
