package com.sc.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import com.sc.app.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.sc.app.ui.screens.OptionsKey
import com.sc.app.ui.screens.RecipeBaseKey
import com.sc.app.ui.screens.RecipeEditorKey
import com.sc.app.ui.screens.StartKey
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScElevationRaised
import com.sc.app.ui.theme.ScGradientBottomLight
import com.sc.app.ui.theme.ScGradientTopLight
import com.sc.app.ui.theme.ScText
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

/** Записи навигационной шторки приложения. */
val ScDrawerEntries = listOf(
    DrawerEntry(StartKey, "Старт", "Главный экран"),
    DrawerEntry(RecipeBaseKey, "База рецептов", "Поиск и категории"),
    // «Новый рецепт» — действие с базы, поэтому кладётся на неё: «назад» с
    // редактора возвращает к списку рецептов.
    DrawerEntry(RecipeEditorKey(), "Новый рецепт", "Добавить в базу", under = RecipeBaseKey),
    DrawerEntry(OptionsKey, "Опции", "Размер текста"),
)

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

        ModalDrawerSheet(
            // Прозрачный контейнер: шторка сама красит свой градиент сверху
            // вниз ниже — как фон любого экрана.
            drawerContainerColor = Color.Transparent,
            // Скругление на обоих концах: дефолтная форма M3 скругляет только
            // правые углы, из-за чего шторка упиралась в край экрана
            // сверху и снизу.
            drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
            // Не шире двух третей экрана, и та же тень, что у любой другой
            // приподнятой поверхности в приложении.
            //
            // Именно `statusBarsPadding()` делает видимым скругление справа
            // сверху: без него шторка начинается с y = 0, и статус-бар
            // полностью закрывает угол.
            modifier = Modifier
                .fillMaxWidth(DrawerWidthFraction)
                .statusBarsPadding()
                .graphicsLayer {
                    // Выезд от левого края: при progress 0 шторка полностью
                    // за экраном, при 1 — на месте.
                    translationX = -(1f - progress) * size.width
                }
                .shadow(
                    elevation = ScElevationRaised,
                    shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
                    clip = false,
                )
                .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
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
                    // Шапка шторки: заголовок прибит к левому краю, логотип
                    // выдавлен к правому — логотип и есть визуальный якорь
                    // панели.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = ScDimens.ScreenPadding,
                                end = ScDimens.ScreenPadding,
                                top = ScDimens.CardPaddingV,
                                bottom = ScDimens.SectionGap,
                            ),
                    ) {
                        Text(
                            text = "     Меню",
                            style = ScText.screenTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        // Выдавливает логотип до самого правого края шторки.
                        Spacer(Modifier.weight(1f))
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

                // Подпись стоит в самом низу шторки — та же мелкая строка, что и
                // на стартовом экране. Межстрочный интервал сжат до размера шрифта
                // (только здесь): строка роли caption с множителем 1.4 оставляет
                // ~3 dp пустого шага под глифами, а выглядит как куда больший
                // отступ, чем говорит токен.
                val caption = ScText.caption
                Text(
                    text = "ANVstudio.SmallyCook",
                    style = caption.copy(lineHeight = caption.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = ScDimens.StartFooterPadding),
                )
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
