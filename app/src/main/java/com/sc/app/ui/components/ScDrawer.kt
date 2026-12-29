package com.sc.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.navigation3.runtime.NavKey
import com.sc.app.R
import com.sc.app.ui.screens.OptionsKey
import com.sc.app.ui.screens.ProductsKey
import com.sc.app.ui.screens.RecipeBaseKey
import com.sc.app.ui.screens.RecipeEditorKey
import com.sc.app.ui.screens.StartKey
import com.sc.app.ui.screens.TrashKey
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScElevationRaised
import com.sc.app.ui.theme.ScGradientBottomLight
import com.sc.app.ui.theme.ScGradientTopLight
import kotlinx.coroutines.launch

/**
 * Одна строка левой шторки. `key` — это [NavKey], который кладётся в стек
 * возврата по нажатию на строку.
 *
 * [under] — экран, который должен лежать под этой записью: «Новый рецепт» —
 * не раздел, а действие, и «назад» с редактора ведёт на базу рецептов, а не на
 * старт. У разделов (`StartKey`, `RecipeBaseKey`, `OptionsKey`) `under` = null:
 * стек перед переходом очищается, разделы равны.
 */
data class DrawerEntry(
    val key: NavKey,
    val label: String,
    val hint: String,
    val under: NavKey? = null,
)

/** Записи навигационной шторки приложения (кроме «Корзины»). */
val ScDrawerEntries = listOf(
    DrawerEntry(StartKey, "Старт", "Главный экран"),
    // Разделы кладутся поверх «Старта»: тогда «назад» с них ведёт на
    // «Старт», а не в пустой стек (иначе приложение вылетало бы на рабочий
    // стол).
    DrawerEntry(RecipeBaseKey, "База рецептов", "Поиск и категории", under = StartKey),
    // «Новый рецепт» — действие с базы, поэтому кладётся на неё: «назад» с
    // редактора возвращает к списку рецептов.
    DrawerEntry(RecipeEditorKey(), "Новый рецепт", "Добавить в базу", under = RecipeBaseKey),
    // Пробный экран: поиск по базе КБЖУ (пока только названия).
    DrawerEntry(ProductsKey, "База продуктов", "Поиск по КБЖУ", under = StartKey),
    DrawerEntry(OptionsKey, "Опции", "Размер текста", under = StartKey),
)

/**
 * «Корзина» — не в общем списке: она стоит отдельно, у самого низа шторки,
 * над штампом и всегда там же. Это не раздел рядом со «Стартом» и «Опциями»,
 * а укромный уголок для удалённого: его ищешь редко, но когда он нужен — он
 * на одном и том же месте.
 */
val TrashDrawerEntry = DrawerEntry(TrashKey, "Корзина", "Удалённые рецепты", under = StartKey)

/**
 * Модальная шторка навигации **без жеста перетаскивания** — открывается и
 * закрывается только через [drawerState], поэтому оба направления используют
 * одну кастомную спецификацию анимации вместо дефолтной Material 3, которую
 * `ModalNavigationDrawer` навязывает изнутри.
 *
 * Почему не `ModalNavigationDrawer` (вариант C):
 *   - M3 рисует свой скрим и сам закрывает шторку по тапу по нему;
 *   - этот путь закрытия всегда использует внутреннюю спецификацию 256 ms,
 *     так что открытие (наша спецификация) и закрытие (M3) снова разошлись бы;
 *   - жест смахивания нам всё равно не нужен.
 *
 * Поэтому скрим, сдвиг и выход — всё здесь.
 */
@Composable
fun ScNavigationDrawer(
    drawerState: DrawerState,
    onEntryClick: (DrawerEntry) -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()

    val isOpen = (drawerState.currentValue == DrawerValue.Open) ||
        (drawerState.targetValue == DrawerValue.Open)

    // Один прогресс управляет всем: сдвигом шторки и затуханием скрима.
    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = DrawerMotionMillis,
            easing = FastOutSlowInEasing,
        ),
        label = "drawerProgress",
    )

    // Системный «назад» закрывает шторку. Раньше это делал
    // `ModalNavigationDrawer`; свою шторку рисуем сами — значит, и BackHandler наш.
    BackHandler(enabled = isOpen) { scope.launch { drawerState.close() } }

    Box(modifier = Modifier.fillMaxSize()) {
        // Содержимое лежит под скримом и шторкой.
        content()

        if (progress > 0f) {
            // Скрим: обычный прямоугольник, перехватывающий тапы, пока шторка открыта.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = ScrimMaxAlpha * progress))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { scope.launch { drawerState.close() } }
                    .semantics { contentDescription = "Закрыть меню навигации" },
            )
        }

        // Скругление справа и сверху, и снизу — то же, что у карточек
        // ([ScDimens.CardRadius]). Раньше здесь было 20 dp; теперь одна форма
        // на все приподнятые поверхности приложения.
        val drawerShape = RoundedCornerShape(topEnd = ScDimens.CardRadius, bottomEnd = ScDimens.CardRadius)

        ModalDrawerSheet(
            // Прозрачный контейнер: шторка сама красит свой градиент сверху
            // вниз ниже — как фон любого экрана.
            drawerContainerColor = Color.Transparent,
            drawerShape = drawerShape,
            // Не шире двух третей экрана, и та же тень, что у любой другой
            // приподнятой поверхности в приложении.
            //
            // `statusBarsPadding()` делает видимым скругление справа сверху:
            // без него шторка начинается с y = 0, и статус-бар закрывает угол.
            // Он же спускает лист вниз, поэтому нижняя кромка уходила за край
            // экрана (за системную навигацию) — скругление снизу было не видно.
            // Лечится парой: сам лист поднимается на `navigationBarsPadding()`
            // (на время анимации выезда `ModalDrawerSheet` вместе с ним), а
            // внутри он всё равно тянется до самого низа — `fillMaxSize`.
            modifier = Modifier
                .fillMaxWidth(DrawerWidthFraction)
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer {
                    // Выезд от левого края: при progress 0 шторка полностью
                    // за экраном, при 1 — на месте.
                    translationX = -(1f - progress) * size.width
                }
                .shadow(
                    elevation = ScElevationRaised,
                    shape = drawerShape,
                    clip = false,
                )
                .clip(drawerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(ScGradientTopLight, ScGradientBottomLight),
                    ),
                ),
        ) {
            // Содержимое `ModalDrawerSheet` лежит в колонке, которая обнимает
            // своих детей (без `fillMaxHeight`): `weight(1f)`-спейсер внутри
            // схлопывается (подпись становится 0 × 0), а явная высота, угаданная
            // по `screenHeightDp`, не доходит до настоящего низа шторки ~40 dp.
            // Поэтому подпись ставится выравниванием бокса: `Alignment.BottomCenter`
            // прибивает её к реальному нижнему краю шторки, какой бы высота ни была.
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Шапка шторки — только логотип, у левого края: слова «Меню»
                    // нет, и логотип встал на его место, он и есть якорь панели.
                    // Чуть отступаем от самого края: вплотную к скруглённой кромке
                    // логотип сливается с ней, воздух делает его заметнее.
                    val logoStart = ScDimens.ScreenPadding + ScDimens.DrawerLogoInset
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = logoStart,
                                end = ScDimens.ScreenPadding,
                                top = ScDimens.CardPaddingV,
                                bottom = ScDimens.SectionGap,
                            ),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.sclogo),
                            contentDescription = null,
                            modifier = Modifier.size(LogoSize),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Половина строки воздуха между шапкой и первой записью,
                            // чтобы панель не начиналась сразу блоком карточек.
                            .padding(
                                start = ScDimens.ScreenPadding,
                                end = ScDimens.ScreenPadding,
                                top = ScDimens.DrawerHeaderGap,
                            ),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        ScDrawerEntries.forEach { entry ->
                            ScListItem(
                                title = entry.label,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onEntryClick(entry)
                                },
                            )
                        }
                    }
                }

                // Подпись стоит в самом низу шторки — тот же [ScStamp], что и
                // на стартовом экране: начертание и межстрочный интервал у
                // штампа свои, и выглядят они в обоих местах одинаково.
                // Над ней — «Корзина»: отдельно от разделов, всегда на одном
                // и том же месте у нижнего края шторки.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = ScDimens.ScreenPadding,
                            end = ScDimens.ScreenPadding,
                            bottom = ScDimens.StartFooterPadding,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ScDimens.SectionGap),
                ) {
                    ScListItem(
                        title = TrashDrawerEntry.label,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onEntryClick(TrashDrawerEntry)
                        },
                    )
                    ScStamp()
                }
            }
        }
    }
}

/**
 * Удобство, чтобы вызывающий код не повторял rememberDrawerState().
 * Шторку двигают вызовы open()/close() у состояния — жеста здесь нет,
 * поэтому состояние и есть единственный источник правды.
 */
@Composable
fun rememberSkDrawerState(): DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

/** Размер логотипа в шапке шторки: чуть крупнее словесного знака "SC". */
private val LogoSize = 80.dp

/** Предельная ширина шторки — доля от экрана. */
private const val DrawerWidthFraction = 0.66f

/** Сколько шторка выезжает и уезжает — одинаково в обе стороны. */
private const val DrawerMotionMillis = 300

/** Непрозрачность скрима при полном открытии. */
private const val ScrimMaxAlpha = 0.32f
