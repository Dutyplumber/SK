package com.sc.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme

/**
 * «Старт» — первый экран, который открывает приложение.
 *
 * Одна большая карточка занимает почти весь экран (вокруг неё остаётся тонкая
 * полоска градиента, так что она всё ещё читается как приподнятый лист, как и
 * любая другая карточка). Внутри:
 *
 *  - логотип, крупный, вверху — [R.drawable.sclogosolid], сплошной вариант
 *    на белом фоне (в меню используется прозрачный);
 *  - три кнопки чуть ниже вертикального центра: База рецептов, Рецепт,
 *    Опции;
 *  - штамп «ANVstudio.SmallyCook», приклеенный почти к нижнему краю карточки.
 *
 * Здесь никто не знает, куда ведут кнопки: приложение передаёт три колбэка,
 * поэтому экран остаётся доступным в превью, а навигация живёт в `App`.
 *
 * «Рецепт» открывает рецепт, который смотрели последним, — его название написано
 * на самой кнопке, до двух строк ([lastRecipeTitle] = null значит, что ещё
 * ничего не запомнено, и кнопка говорит «Рецепт не выбран»).
 */
@Composable
fun StartScreen(
    modifier: Modifier = Modifier,
    lastRecipeTitle: String? = null,
    onRecipeBaseClick: () -> Unit = {},
    onRecipeClick: () -> Unit = {},
    onOptionsClick: () -> Unit = {},
) {
    // Здесь карточка и есть страница, поэтому вокруг неё остаётся небольшой
    // бортик градиента. Системные панели добавляются отступом снаружи карточки:
    // сам лист идёт от края до края, и только его контент убран от панелей.
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(ScDimens.StartCardPadding),
    ) {
        ScCard(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // У логотипа своя карточка: картинка лежит на отдельном
                // приподнятом листе, будто карточка рецепта на столе. Картинка
                // заполняет карточку от края до края и обрезается по тому же
                // радиусу, поэтому серой рамки вокруг не видно: карточка —
                // ровно размер логотипа.
                Spacer(Modifier.height(ScDimens.StartLogoTop))
                ScCard(
                    modifier = Modifier.size(ScDimens.StartLogoSize),
                    // Поверх карточки — картинка логотипа на всю площадь,
                    // поэтому фаска не нужна: она всё равно исчезла бы под ней.
                    bevel = false,
                ) {
                    Image(
                        painter = painterResource(R.drawable.sclogosolid),
                        contentDescription = "Смоля кухня",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Кнопки стоят прямо под карточкой логотипа, чуть выше
                // середины экрана, а вес под ними подталкивает их вверх,
                // а не даёт сползти к подвалу.
                Spacer(Modifier.height(ScDimens.StartButtonsTop))

                StartButton(
                    label = "База рецептов",
                    onClick = onRecipeBaseClick,
                )
                Spacer(Modifier.height(ScDimens.StartButtonGap))
                StartButton(
                    // Название последнего рецепта и есть подпись; если рецепта ещё
                    // нет, сама кнопка говорит «Рецепт не выбран» и ничего не
                    // делает — открывать нечего и идти некуда.
                    label = lastRecipeTitle ?: "Рецепт не выбран",
                    onClick = onRecipeClick,
                    enabled = lastRecipeTitle != null,
                    // Название может быть длинным: на кнопке помещаются две
                    // строки, остальное обрезается многоточием.
                    maxLines = ScDimens.START_RECIPE_LABEL_MAX_LINES,
                )
                Spacer(Modifier.height(ScDimens.StartButtonGap))
                StartButton(
                    label = "Опции",
                    onClick = onOptionsClick,
                )

                Spacer(Modifier.weight(1f))

                Spacer(Modifier.height(ScDimens.StartFooterGap))

                // Штамп: мелкий шрифт у самого низа карточки, на несколько dp выше
                // её края. Фиксированный нижний отступ не даёт ему вытолкнуться
                // наружу: колонка точно равна высоте карточки, а тень нажатия
                // у кнопок выше в верстку не входит.
                Text(
                    text = "ANVstudio.SmallyCook",
                    style = ScText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = ScDimens.StartFooterPadding),
                )
                Spacer(Modifier.height(ScDimens.StartFooterBottom))
            }
        }
    }
}

/**
 * Кнопка стартового экрана: поверхность нажатия приложения — приподнятая,
 * проседающая до белого при нажатии, без ряби — с подписью по центру.
 */
@Composable
private fun StartButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxLines: Int = 1,
) {
    ScPressSurface(
        onClick = onClick,
        enabled = enabled,
        // Широкая кнопка, а не полоса: ограничена по ширине и отцентрована, чтобы
        // ни одна из трёх не тянулась от края до края карточки и все три имели
        // одну ширину независимо от подписи.
        modifier = modifier.width(ScDimens.StartButtonMaxWidth),
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.StartButtonPaddingV,
        ),
    ) {
        Text(
            text = label,
            // Та же роль, что у названия рецепта в результатах поиска: стартовые
            // кнопки читаются точно как строки, в которые они ведут.
            style = ScText.listPositions,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, name = "Start", widthDp = 420, heightDp = 900)
@Composable
private fun StartPreview() {
    ScTheme {
        StartScreen()
    }
}
