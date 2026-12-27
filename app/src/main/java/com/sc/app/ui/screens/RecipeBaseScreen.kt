package com.sc.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.components.DialogBody
import com.sc.app.ui.components.DialogText
import com.sc.app.ui.components.DialogTitle
import com.sc.app.ui.components.ScDialog
import com.sc.app.ui.components.ScListItem
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.components.ScTopBarAction
import com.sc.app.ui.model.AllCategories
import com.sc.app.ui.model.Recipe
import com.sc.app.ui.model.RecipeCategories
import com.sc.app.ui.model.displayTitle
import com.sc.app.ui.model.isAuthorRecipe
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScBevelDarkAlphaFab
import com.sc.app.ui.theme.ScBevelLightAlphaFab
import com.sc.app.ui.theme.ScBevelWidthFab
import com.sc.app.ui.theme.ScFabContainer
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.scPressArea

/**
 * «База рецептов» — главный экран приложения.
 *
 * Раскладка: одна приподнятая панель наверху — заголовок с гамбургером,
 * переключателем ASM и справкой, поиск и строка выбора категории;
 * ниже — список рецептов. Список фильтруют и текст запроса, и категория,
 * и переключатель авторских рецептов.
 *
 * [recipes] — загруженная база (см. `RecipeRepository`): сам экран ничего не
 * знает о хранилище, поэтому и превью, и экран остаются честными.
 *
 * [showAsm] — включены ли авторские рецепты (суффикс `(asm)` в названии).
 * Значение приходит из настроек и переживает перезапуск; сам экран его не
 * меняет, а отдаёт нажатие наружу через [onShowAsmChange]. Авторские рецепты —
 * *дополнение*, а не отдельный фильтр: с включённым переключателем в выдаче
 * остаются и рецепты пользователя, и авторские, с учётом выбранной категории и
 * поисковой строки.
 *
 * [newIds] / [changedIds] — метки рецептов из авторской базы: «новый» — рецепт
 * появился впервые, «изменён» — содержимое переписано. Метки снимает приложение,
 * когда рецепт открыли, — экран только показывает.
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
    showAsm: Boolean = true,
    onShowAsmChange: (Boolean) -> Unit = {},
    newIds: Set<String> = emptySet(),
    changedIds: Set<String> = emptySet(),
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AllCategories) }
    // Открыта ли справка по экрану (кнопка «и» в шапке).
    var helpOpen by remember { mutableStateOf(value = false) }

    // «Все» — первый чип и означает «без фильтра по категории».
    val categories = remember { listOf(AllCategories) + RecipeCategories }

    val visible = remember(recipes, query, category, showAsm) {
        recipes.filter { recipe ->
            // Удалённые (корзина) в выдаче не показываются — они живут на
            // отдельном экране «Корзина».
            if (recipe.isDeleted) return@filter false
            val byCategory = (category == AllCategories) || (recipe.category == category)
            // Ищем только по названию. Раньше в поиск входила ещё и категория —
            // и «че» находило всю категорию «Прочее» (Майонез, Пельменное
            // тесто, Розжиг…): категория у них одна на всех, а человек искал
            // рецепт. Категория и так есть отдельной строкой-фильтром.
            val byQuery = query.isBlank() || recipe.title.contains(query, ignoreCase = true)
            // Выключенный переключатель Оставляет только рецепты пользователя.
            val byAuthor = showAsm || !recipe.isAuthorRecipe
            byCategory && byQuery && byAuthor
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            ScTopAppBar(
                title = "База рецептов",
                onMenuClick = onMenuClick,
                // Переключатель авторских рецептов — часть названия экрана:
                // «База рецептов + ASM» (видны) или «База рецептов − ASM»
                // (только своё). Сам знак и есть состояние переключателя:
                // плюс — авторские добавлены к выдаче, минус — отняты.
                note = "ASM",
                noteIcon = painterResource(
                    if (showAsm) R.drawable.sc_ic_add else R.drawable.sc_ic_minus,
                ),
                onNoteClick = { onShowAsmChange(!showAsm) },
                actions = {
                    // Справка по экрану — единственное действие справа: «и»
                    // тем же глифом-действием, что "+" в шапке «Рецепта».
                    Spacer(Modifier.width(ScDimens.TopBarActionGap))
                    ScTopBarAction(
                        painter = painterResource(R.drawable.sc_ic_info),
                        contentDescription = "Как пользоваться базой",
                        onClick = { helpOpen = true },
                    )
                },
            ) {
                // Поиск и чипы — внутри той же панели, что и заголовок:
                // одна шапка на весь верх экрана, и тень отбрасывает она
                // (на список выдачи), а не отдельный элемент.
                Spacer(Modifier.height(ScDimens.TopGap))

                // Поиск — «поиск по вводу»
                ScTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        // Начал набирать — ищем по всей базе: выбранная
                        // категория сбрасывается на «Все». Иначе поиск шёл бы
                        // только внутри категории, и человек не понимал бы,
                        // почему рецепт не находится.
                        if (it.isNotEmpty() && category != AllCategories) {
                            category = AllCategories
                        }
                    },
                    // Набранный текст использует роль названия строки — на
                    // ступень крупнее плейсхолдера, чтобы введённое читалось
                    // первым.
                    textStyle = ScText.listPositions,
                    placeholder = "название или категория",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScDimens.ScreenPadding),
                )

                Spacer(Modifier.height(ScDimens.SectionGap))

                // Категория — строка вместо ряда чипов: подпись «Категория:»
                // и выбранное значение, по тапу которого открывается список.
                CategorySelectRow(
                    category = category,
                    categories = categories,
                    onSelect = { category = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScDimens.ScreenPadding),
                )

                Spacer(Modifier.height(ScDimens.SectionGap))
            }
        },
        floatingActionButton = {
            // «Новый рецепт» — плавающая кирпичная кнопка, как «Сброс» на
            // «Рецепте»: единственное цветное пятно экрана.
            AddRecipeFab(onClick = onAddRecipeClick)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Поиск и чипы уехали в шапку, здесь остался только список.
                .padding(padding),
        ) {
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
                    // Воздух от шапки до первой карточки: в списках шапка —
                    // целая панель, и липнуть к ней карточкой нехорошо.
                    contentPadding = PaddingValues(top = ScDimens.ListTopGap),
                    // Зазор между карточками выдачи — свой токен, не общий
                    // [ScDimens.ItemGap] (тем набраны чипы и диалоги).
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ListItemGap),
                ) {
                    items(visible, key = { it.id }) { recipe ->
                        ScListItem(
                            // Авторский рецепт помечен при показе (AuthorSuffix);
                            // в данных название остаётся чистым.
                            title = recipe.displayTitle,
                            // Тап по строке открывает рецепт; экран не знает,
                            // как именно происходит эта навигация.
                            onClick = { onRecipeClick(recipe) },
                            // Метка из авторской базы: «новый» — рецепт
                            // появился впервые, «изменён» — его переписали.
                            // Снимется при первом открытии.
                            badge = when {
                                recipe.id in newIds -> "новый"
                                recipe.id in changedIds -> "изменён"
                                else -> null
                            },
                        )
                    }
                    // Хвост списка: FAB висит над последними строками, поэтому
                    // последней строке нужно уехать от неё на её высоту.
                    item { Spacer(Modifier.height(ScDimens.FabScrollGap)) }
                }
            }
        }
    }

    // Справка по экрану. Текст живёт рядом с экраном, а не в строковых
    // ресурсах: он об'ясняет именно то, что видно на этой базе.
    if (helpOpen) {
        ScDialog(onDismissRequest = { helpOpen = false }) {
            DialogText("Как пользоваться базой", style = DialogTitle)
            // Кнопок нет: справку читают и закрывают тапом снаружи или
            // системной кнопкой «назад» — Dialog слушает оба.
            // Тело — по ширине диалога, как описание рецепта на «Рецепте»:
            // строки расплюснуты по краям (justify).
            DialogText(
                BASE_HELP,
                style = DialogBody.copy(textAlign = TextAlign.Justify),
            )
        }
    }
}

/**
 * Текст справки по экрану «База рецептов».
 *
 * Объясняет ровно то, что видно на экране, и ничего лишнего: поиск,
 * выбор категории, переключатель авторских рецептов и плавающая кнопка нового
 * рецепта. Каждый абзац — с новой строки: диалог читается без оформления.
 */
private const val BASE_HELP =
    "Поиск ищет по названию рецепта. Вводите и увидите. :)\n\n" +
        "Ниже поиска — строка «Категория:». Нажмите на неё и выберите нужный " +
        "раздел — база покажет только его рецепты. Назад — на «Все».\n\n" +
        "В шапке после «База рецептов» стоит «плюс ASM». " +
        "Сам значок - это переключатель. " +
        "Нажимайте на него и меняйте с плюса на минус. " +
        "Если стоит плюс, то в базе будут видны авторские рецепты с пометкой (asm).\n\n" +
        "Кирпичная кнопка внизу — новый рецепт."

/**
 * Строка выбора категории: подпись «Категория:» и выбранное значение,
 * по тапу — список всех категорий.
 *
 * Заменила ряд чипов: чипы горизонтально скроллились и съедали всю
 * ширину панели, а категория — одна из семи опций. Строка компактнее и
 * всегда видна целиком.
 *
 * Как устроено нажатие: тап по **всей** строке (и подписи, и значения)
 * раскрывает диалог со списком, где выбранная категория подсвечена
 * `selected` у [ScPressSurface].
 */
@Composable
private fun CategorySelectRow(
    category: String,
    categories: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(value = false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Лёгкая просадка нажатия — та же семантика, что у карточек:
            // без ряби, только фон нажатия.
            .scPressArea { open = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Категория:",
            style = ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(ScDimens.ItemGap))
        Text(
            text = category,
            style = ScText.listPositions,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }

    if (open) {
        ScDialog(onDismissRequest = { open = false }) {
            DialogText("Категория", style = DialogTitle)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
            ) {
                categories.forEach { name ->
                    ScPressSurface(
                        modifier = Modifier.fillMaxWidth(),
                        selected = name == category,
                        contentPadding = PaddingValues(
                            horizontal = ScDimens.DialogButtonPaddingH,
                            vertical = ScDimens.DialogButtonPaddingV,
                        ),
                        onClick = {
                            open = false
                            onSelect(name)
                        },
                    ) {
                        ScPressLabel(name)
                    }
                }
            }
        }
    }
}

/**
 * «Новый рецепт» — круглая плавающая кнопка внизу списка.
 *
 * Повторяет «Сброс» и кнопки редактора: [ScFabContainer] (единственный не
 * серый тон приложения), круглая, с плюсом Material Symbols. Прежний «+» в
 * шапке отменён — место в шапке занял переключатель авторских рецептов.
 */
@Composable
private fun AddRecipeFab(onClick: () -> Unit) {
    ScPressSurface(
        shape = CircleShape,
        onClick = onClick,
        containerColor = ScFabContainer,
        // Фаска кирпичной кнопки: светлая грань приглушена, тёмная усилена —
        // на насыщенной заливке обычная белая давала бы яркий нимб.
        bevelLightAlpha = ScBevelLightAlphaFab,
        bevelDarkAlpha = ScBevelDarkAlphaFab,
        bevelWidth = ScBevelWidthFab,
        contentPadding = PaddingValues(ScDimens.FabPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_add),
            contentDescription = "Новый рецепт",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(ScDimens.FabIconSize),
        )
    }
}

@Preview(showBackground = true, name = "Recipe base", widthDp = 420, heightDp = 900)
@Composable
private fun RecipeBasePreview() {
    ScTheme {
        RecipeBaseScreen(onMenuClick = {})
    }
}
