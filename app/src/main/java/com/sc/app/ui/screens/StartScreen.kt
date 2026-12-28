package com.sc.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sc.app.R
import com.sc.app.ui.components.ScStamp
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme

/**
 * «Старт» — первый экран, который открывает приложение.
 *
 * Общей карточки-подложки нет: элементы лежат прямо на градиенте, как и на
 * остальных экранах. На градиенте:
 *
 *  - логотип, крупный, вверху — [R.drawable.sclogosolid], сплошной вариант
 *    на белом фоне (в меню используется прозрачный); у него своя карточка,
 *    поэтому он один приподнят над фоном;
 *  - гамбургер в левом верхнем углу — тот же IconButton, что в TopAppBar
 *    остальных экранов: открывает шторку меню;
 *  - две кнопки чуть ниже вертикального центра: База рецептов, Новый рецепт;
 *  - под логотипом, до кнопок — подпись-слова: «Читай рецепт. Создай рецепт.
 *    Поделись рецептом. Попробуй авторские рецепты.»;
 *  - под кнопками — две строки статистики авторской базы (новые и изменённые
 *    рецепты), ответ на проверку, которую приложение делает на старте;
 *  - штамп «ANVstudio.SmallyCook», приклеенный почти к нижнему краю экрана.
 *
 * «Опции» на старте нет: они живут только в шторке меню.
 *
 * Здесь никто не знает, куда ведут кнопки: приложение передаёт два колбэка,
 * поэтому экран остаётся доступным в превью, а навигация живёт в `App`.
 *
 * «Новый рецепт» — то же действие, что пункт меню с тем же именем: редактор
 * кладётся поверх «Базы рецептов», и «назад» ведёт на список рецептов.
 */
@Composable
fun StartScreen(
    modifier: Modifier = Modifier,
    onRecipeBaseClick: () -> Unit = {},
    onNewRecipeClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    stats: AuthorStats? = null,
    // «Повторить» синхронизацию авторской базы — круглая стрелка рядом с
    // «Нет связи с сервером». Бьёт в сервер ещё раз, не перезапуская
    // приложение.
    onRetryAuthorBase: () -> Unit = {},
) {
    // Карточки-подложки на старте нет: элементы лежат прямо на градиенте,
    // как и на всех остальных экранах. Системные панели отступаются у самой
    // колонки: фон идёт от края до края, контент убран от панелей.
    Box(modifier = modifier.fillMaxSize()) {
        // Гамбургер меню — в левом верхнем углу, поверх градиента: тот же
        // M3 IconButton, что в TopAppBar остальных экранов (шапки на старте
        // нет, а меню нужно), поэтому размер и отступы — как там.
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding(),
        ) {
            Icon(
                painter = painterResource(R.drawable.sc_ic_menu),
                contentDescription = "Меню",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        // Колонка с содержимым: у неё свои системные отступы — фон идёт от края до края.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ScDimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // У логотипа своя карточка: картинка лежит на отдельном приподнятом
            // листе, будто карточка рецепта на столе. Картинка заполняет карточку
            // от края до края и обрезается по тому же радиусу, поэтому серой
            // рамки вокруг не видно: карточка — ровно размер логотипа.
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
            // Слова под логотипом, до кнопок: что вообще можно делать в
            // приложении. Каждое слово — своя строка, чтобы перенос на узком
            // экране не разрывал фразу посередине.
            Spacer(Modifier.height(ScDimens.StartTaglineTop))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StartTagline.forEachIndexed { index, line ->
                    if (index > 0) Spacer(Modifier.height(ScDimens.StartTaglineLineGap))
                    Text(
                        text = line,
                        style = ScText.screenTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(ScDimens.StartTaglineBottom))

            StartButton(
                label = "База рецептов",
                onClick = onRecipeBaseClick,
            )
            Spacer(Modifier.height(ScDimens.StartButtonGap))
            StartButton(
                // Та же кнопка, что пункт «Новый рецепт» в шторке меню:
                // открывает пустой редактор поверх базы рецептов.
                label = "Новый рецепт",
                onClick = onNewRecipeClick,
            )
            Spacer(Modifier.height(ScDimens.StartButtonGap))

            // Статистика авторской базы — до двух строк под кнопками: приложение
            // само спросило сервер на старте и говорит, что оно там нашло.
            // Пока идёт проверка (stats = null) — строка «Проверяю авторскую базу…»:
            // человек видит, что программа работает, а не молчит.
            Spacer(Modifier.height(ScDimens.StartStatsTop))
            StartStatsLines(stats, onRetryAuthorBase)

            Spacer(Modifier.weight(1f))

            Spacer(Modifier.height(ScDimens.StartFooterGap))

            // Штамп: у самого низа экрана, почти касаясь системной панели.
            // Сам вид надписи — в [ScStamp], общий со шторкой меню.
            ScStamp(
                modifier = Modifier.padding(bottom = ScDimens.StartFooterPadding),
            )
            Spacer(Modifier.height(ScDimens.StartFooterBottom))
        }
    }
}

/**
 * Слова под логотипом: что можно делать в приложении. Каждое — с точкой
 * в конце, строкой ниже; на экране они идут одна под одной, без общего
 * абзаца.
 */
private val StartTagline: List<String> = listOf(
    "Твоя кухня -",
    "твои правила",
)

/**
 * Что приложение узнало об авторской базе на старте — и что об этом скажет
 * стартовый экран.
 *
 * Три состояния — три вида подписи; пока проверка идёт, экран показывает
 * свою строку «Проверяю авторскую базу…» (`stats = null`).
 *
 *  - [AuthorStats.Fresh] — проверка нашла новости: строки с цифрами (новые,
 *    изменённые и удалённые авторские рецепты — каждая только если не ноль);
 *  - [AuthorStats.Unchanged] — проверка прошла, новостей нет: строка
 *    с числом всех рецептов в базе — «Всего рецептов: N» и «Авторская база актуальна»;
 *  - [AuthorStats.NoConnection] — с сервером связаться не вышло: одна строка
 *    «Нет связи с сервером» (молчать об этом нельзя — иначе на старте
 *    выглядит так, будто всё проверилось и новостей нет);
 *  - [AuthorStats.NotFound] — сервер ответил 404: файла по ссылке нет
 *    (автор перезалил базу — у файла новый id). Сеть при этом работает, поэтому
 *    это не «нет связи», а своя строка.
 */
sealed interface AuthorStats {
    /** Проверка нашла новости: сколько новых, изменённых и удалённых. */
    data class Fresh(
        val newCount: Int,
        val changedCount: Int,
        val removedCount: Int = 0,
    ) : AuthorStats

    /** Проверка прошла, новостей нет: столько рецептов всего в базе. */
    data class Unchanged(val totalCount: Int) : AuthorStats

    /** Связаться с сервером не удалось — по любой причине. */
    data object NoConnection : AuthorStats

    /** Сервер ответил 404: адрес верный, но файла по нему нет. */
    data object NotFound : AuthorStats
}

/**
 * Подпись статистики: одна или две строки, в зависимости от [stats].
 * Роль [ScText.main] и цвет `onSurfaceVariant` — та же подпись-справка, что
 * и строки «Посл. сохр.» в «Опциях».
 */
@Composable
private fun StartStatsLines(stats: AuthorStats?, onRetryAuthorBase: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when (stats) {
            null -> StatsLine("Проверяю авторскую базу…")
            is AuthorStats.Fresh -> {
                // Заголовок статичный: по нему видно, что цифры ниже —
                // именно про авторскую базу, а не про свою.
                StatsLine("Авторская база:")
                Spacer(Modifier.height(ScDimens.StartStatsLineGap))
                StatsLine("Новых  ${stats.newCount}")
                Spacer(Modifier.height(ScDimens.StartStatsLineGap))
                StatsLine("Изменённых  ${stats.changedCount}")
                // Удалённые — тоже новость: рецепты, которые автор
                // убрал у себя, уже выпали из базы при проверке.
                // Строка — только если они есть.
                if (stats.removedCount > 0) {
                    Spacer(Modifier.height(ScDimens.StartStatsLineGap))
                    StatsLine("Удалённых  ${stats.removedCount}")
                }
            }
            is AuthorStats.Unchanged -> {
            StatsLine("Всего рецептов: ${stats.totalCount}")
            Spacer(Modifier.height(ScDimens.StartStatsLineGap))
            // Проверка прошла и новостей не нашла — это и есть
            // ответ, ради которого она запускалась: база не отстала
            // от авторской.
            StatsLine("Авторская база актуальна")
        }
            // Связи нет — рядом с надписью кнопка «повторить»: вдруг сеть
            // уже появилась, незачем перезапускать приложение.
            AuthorStats.NoConnection -> StatusLineWithRetry(
                text = "Нет связи с сервером",
                onRetryAuthorBase = onRetryAuthorBase,
            )
            // Сервер ответил 404: файла по ссылке нет. Сеть работает, но
            // повтор не поможет — пока автор не пришлёт новую ссылку.
            // Кнопка «повторить» всё равно рядом: адрес могли починить.
            AuthorStats.NotFound -> StatusLineWithRetry(
                text = "Файл не найден",
                onRetryAuthorBase = onRetryAuthorBase,
            )
        }
    }
}

/**
 * Строка статуса с кнопкой «повторить» — одна на «Нет связи с сервером» и
 * «Файл не найден»: в обоих случаях есть смысл стукнуться в сервер ещё раз.
 */
@Composable
private fun StatusLineWithRetry(text: String, onRetryAuthorBase: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScDimens.StartRetryGap),
    ) {
        StatsLine(text)
        ScPressSurface(
            onClick = onRetryAuthorBase,
            shape = RoundedCornerShape(ScDimens.StartRetryRadius),
            contentPadding = PaddingValues(ScDimens.StartRetryPadding),
        ) {
            Icon(
                painter = painterResource(R.drawable.sc_ic_refresh),
                contentDescription = "Повторить",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(ScDimens.StartRetryIcon),
            )
        }
    }
}

@Composable
private fun StatsLine(text: String) {
    Text(
        text = text,
        style = ScText.main,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Кнопка стартового экрана: поверхность нажатия приложения — приподнятая, * проседающая до белого при нажатии, без ряби — с подписью по центру.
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
