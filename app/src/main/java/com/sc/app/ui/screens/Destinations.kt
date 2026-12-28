package com.sc.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.theme.TextScaleStep

/**
 * Тонкие обёртки, связывающие экранный composable с точкой навигации.
 *
 * За каждым пунктом закреплён ровно один файл экрана; эти хелперы нужны, чтобы
 * [com.sc.app.ui.App] не обрастал экранной обвязкой (масштаб текста, колбэки
 * навигации) и чтобы добавление экрана означало одну запись здесь и одну ветку
 * в `when`.
 */

/**
 * Экран входа: карточка с логотипом и тремя кнопками. Каждая кнопка передаёт
 * свой колбэк — сам экран о навигации ничего не знает.
 */
@Composable
fun StartDestination(
    onRecipeBaseClick: () -> Unit,
    onNewRecipeClick: () -> Unit,
    onMenuClick: () -> Unit,
    stats: AuthorStats?,
    // «Повторить» синхронизацию авторской базы — кнопка на старте
    // (показывается, когда нет связи с сервером).
    onRetryAuthorBase: () -> Unit = {},
    modifier: Modifier = Modifier,
) = StartScreen(
    modifier = modifier,
    onRecipeBaseClick = onRecipeBaseClick,
    onNewRecipeClick = onNewRecipeClick,
    onMenuClick = onMenuClick,
    stats = stats,
    onRetryAuthorBase = onRetryAuthorBase,
)

@Composable
fun RecipeBaseDestination(
    recipes: List<Recipe>,
    onMenuClick: () -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    modifier: Modifier = Modifier,
    onAddRecipeClick: () -> Unit = {},
    showAsm: Boolean = true,
    onShowAsmChange: (Boolean) -> Unit = {},
    newIds: Set<String> = emptySet(),
    changedIds: Set<String> = emptySet(),
) = RecipeBaseScreen(
    modifier = modifier,
    recipes = recipes,
    onMenuClick = onMenuClick,
    onRecipeClick = onRecipeClick,
    onAddRecipeClick = onAddRecipeClick,
    showAsm = showAsm,
    onShowAsmChange = onShowAsmChange,
    newIds = newIds,
    changedIds = changedIds,
)

/**
 * Экран одного рецепта. [recipe] ищется в базе по id из ключа; если рецепта нет
 * (удалён загрузкой, пока экран был открыт), показывается состояние
 * «не найдено», а не падение.
 *
 * [onDeleteRecipe] удаляет рецепт из базы; [onEditClick] открывает редактор
 * с этим рецептом; [onCopyClick] открывает редактор с копией (новый рецепт,
 * к названию дописывается «(копия)»); [onShareClick] пока заглушка.
 */
@Composable
fun RecipeDetailDestination(
    recipe: Recipe?,
    onBackClick: () -> Unit,
    onDeleteRecipe: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    authorMode: Boolean = false,
) = if (recipe == null) {
    RecipeNotFoundScreen(modifier = modifier, onBackClick = onBackClick)
} else {
    RecipeDetailScreen(
        recipe = recipe,
        modifier = modifier,
        onBackClick = onBackClick,
        onDeleteRecipe = onDeleteRecipe,
        onEditClick = onEditClick,
        onCopyClick = onCopyClick,
        onShareClick = onShareClick,
        authorMode = authorMode,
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
    authorMode: Boolean = false,
    onAuthorPassword: (String) -> Unit = {},
    onAuthorLogout: () -> Unit = {},
    onClearDatabase: () -> Unit = {},
    ownCount: Int? = null,
    authorCount: Int? = null,
    // Новая ссылка на авторскую базу (кнопка «Обновить ссылку»).
    onAuthorBaseLink: (String) -> Unit = {},
    // Текущая ссылка — для справки в карточке и в диалоге.
    authorBaseUrlLabel: String? = null,
    onDatabaseStatusShown: (Long) -> Unit = {},
) = OptionsScreen(
    modifier = modifier,
    textScale = textScale,
    onTextScaleChange = onTextScaleChange,
    databaseStatus = databaseStatus,
    onDatabaseStatusShown = onDatabaseStatusShown,
    lastExportLabel = lastExportLabel,
    ownCount = ownCount,
    authorCount = authorCount,
    onExportDatabase = onExportDatabase,
    onImportDatabase = onImportDatabase,
    onAuthorBaseLink = onAuthorBaseLink,
    authorBaseUrlLabel = authorBaseUrlLabel,
    onMenuClick = onMenuClick,
    authorMode = authorMode,
    onAuthorPassword = onAuthorPassword,
    onAuthorLogout = onAuthorLogout,
    onClearDatabase = onClearDatabase,
)

/**
 * «Редактор» — создание или правка рецепта. Обёртка нужна, чтобы
 * [com.sc.app.ui.App] не знал о форме редактора: экран отдаёт готовый рецепт
 * через [onSave], приложение пишет его в базу.
 *
 * [initialRecipe] — рецепт, который правим (форма стартует заполненной); null —
 * новый рецепт. [copyOfRecipe] — рецепт, с которого делается копия: форма
 * тоже заполняется, но к имени дописывается «(копия)», а сохранение добавляет
 * новый рецепт.
 *
 * [nameTaken] — приложение отказало в сохранении, потому что такое название
 * уже есть у другого рецепта; [onNameTakenShown] гасит этот флаг после показа
 * сообщения.
 */
@Composable
fun RecipeEditorDestination(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: (Recipe) -> Unit = {},
    initialRecipe: Recipe? = null,
    copyOfRecipe: Recipe? = null,
    nameTaken: Boolean = false,
    onNameTakenShown: () -> Unit = {},
) = RecipeEditorScreen(
    modifier = modifier,
    onBackClick = onBackClick,
    onSave = onSave,
    initialRecipe = initialRecipe,
    copyOfRecipe = copyOfRecipe,
    nameTaken = nameTaken,
    onNameTakenShown = onNameTakenShown,
)

/**
 * «Корзина» — список удалённых рецептов с восстановлением и окончательным
 * удалением. Обёртка, как у остальных экранов: [com.sc.app.ui.App] не знает
 * про экран корзины, кроме этого вызова.
 */
@Composable
fun TrashDestination(
    deletedRecipes: List<Recipe>,
    onBackClick: () -> Unit,
    onRestore: (Recipe) -> Unit,
    onDeleteForever: (Recipe) -> Unit,
    modifier: Modifier = Modifier,
) = TrashScreen(
    modifier = modifier,
    deletedRecipes = deletedRecipes,
    onBackClick = onBackClick,
    onRestore = onRestore,
    onDeleteForever = onDeleteForever,
)
