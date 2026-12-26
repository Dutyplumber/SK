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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sc.app.R
import com.sc.app.ui.components.ScTextField
import com.sc.app.ui.components.ScTopAppBar
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressLabel
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText
import com.sc.app.ui.theme.ScTheme
import com.sc.app.ui.theme.TextScaleStep

/**
 * Разовое сообщение от кнопок базы.
 *
 * [id] делает каждое событие уникальным: один и тот же текст дважды подряд
 * («База выгружена», потом снова «База выгружена») должен показаться дважды,
 * а `LaunchedEffect`, привязанный только к тексту, проглотил бы второе.
 */
data class DatabaseStatus(val id: Long, val message: String)

/**
 * «Опции» — настройки приложения.
 *
 * Верстка повторяет экран базы рецептов: та же шапка, та же карточка, те же
 * токены отступов, та же приподнятая кнопка.
 */
@Composable
fun OptionsScreen(
    modifier: Modifier = Modifier,
    textScale: TextScaleStep = TextScaleStep.Default,
    onTextScaleChange: (TextScaleStep) -> Unit = {},
    databaseStatus: DatabaseStatus? = null,
    lastExportLabel: String? = null,
    onExportDatabase: () -> Unit = {},
    onImportDatabase: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    authorMode: Boolean = false,
    onAuthorPassword: (String) -> Unit = {},
) {
    // Что ввёл пользователь в поле «Авторский».
    var password by remember { mutableStateOf("") }
    // Результаты выгрузки/загрузки всплывают сообщением внизу экрана вместо
    // строки текста на карточке.
    //
    // Ключ — id события, а не текст: две выгрузки подряд говорят одно и то же,
    // и неизменный ключ проглотил бы второе сообщение.
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(databaseStatus?.id) {
        val message = databaseStatus?.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // Сообщение — уведомление, а не часть страницы: используется вид карточки
        // приложения (серый фон, приподнятая тень), а не тёмная инверсная
        // поверхность M3, которая была бы самым тёмным на экране.
        snackbarHost = { SnackbarHost(snackbarHostState, snackbar = { ScSnackbar(it) }) },
        topBar = {
            ScTopAppBar(
                title = "Опции",
                onMenuClick = onMenuClick,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScDimens.ScreenPadding,
                    vertical = ScDimens.TopGap,
                ),
            verticalArrangement = Arrangement.spacedBy(ScDimens.SectionGap),
        ) {
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Размер текста")

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        TextScaleStep.entries.forEach { step ->
                            OptionButton(
                                // Глиф тот же, а размер — свой у каждой ступени: так
                                // кнопка сама показывает «маленький / средний / большой»
                                // текст (см. TextScaleStep.iconSize).
                                iconSize = step.iconSize,
                                selected = step == textScale,
                                onClick = { onTextScaleChange(step) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Шуточная карточка: тёмной темы в приложении нет и не будет.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Тёмная тема")

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "А нет никакой тёмной темы в приложении - нефиг лазить на кухне по ночам!",
                        style = ScText.main,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "База рецептов")

                    Spacer(Modifier.height(2.dp))

                    // Две команды базы стоят друг под другом, каждая на всю ширину
                    // карточки: это не выбор из двух равных вариантов (такой ряд —
                    // размер текста выше), а два разных действия, и поверхность
                    // во всю ширину — самое простое, куда попасть пальцем.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                    ) {
                        DatabaseButton(
                            label = "Выгрузить базу",
                            onClick = onExportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DatabaseButton(
                            label = "Загрузить базу",
                            onClick = onImportDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (lastExportLabel != null) {
                        Text(
                            text = lastExportLabel,
                            // Та же роль, что у подписи кнопки, поэтому строка
                            // читается как часть ряда кнопок, а не мелкий шрифт.
                            style = ScText.main,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Авторский режим: тот, кто знает пароль, становится автором —
            // все его новые рецепты получают метку автора. Остальные видят
            // просто поле ввода без подписей.
            ScCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScDimens.CardPaddingH,
                        vertical = ScDimens.CardPaddingV,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
                ) {
                    CardHeading(text = "Авторский режим")

                    Spacer(Modifier.height(0.dp))

                    if (authorMode) {
                        // Режим уже включён и не выключается (до переустановки).
                        Text(
                            text = "Режим автора включён",
                            style = ScText.main,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        ScTextField(
                            value = password,
                            onValueChange = { password = it },
                            textStyle = ScText.main,
                            placeholder = "пароль",
                            keyboardType = KeyboardType.Password,
                            contentDescription = "Авторский пароль",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DatabaseButton(
                            label = "Войти",
                            onClick = {
                                // Пустой пароль не отправляем: тогда ошибка —
                                // не про неверный пароль, а про пустое поле.
                                if (password.isNotEmpty()) onAuthorPassword(password)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(ScDimens.ListEndGap))
        }
    }
}

/**
 * Заголовок раздела в карточке — та же роль и размер, что у заголовка экрана
 * в шапке, поэтому заголовок карточки читается как раздел экрана, а не как
 * строка списка.
 */
@Composable
private fun CardHeading(text: String) {
    Text(text = text, style = ScText.screenTitle)
}

/**
 * Короткое сообщение, всплывающее поверх экрана и уходящее само.
 *
 * Нейтрально-серое, как любая [ScCard]: стандартный снекбар M3 — тёмная
 * инверсная поверхность, самая тёмная вещь в полностью светлом приложении.
 */
@Composable
private fun ScSnackbar(data: SnackbarData) {
    ScCard(modifier = Modifier.fillMaxWidth().padding(ScDimens.ScreenPadding)) {
        Text(
            text = data.visuals.message,
            style = ScText.main,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                horizontal = ScDimens.CardPaddingH,
                vertical = ScDimens.CardPaddingV,
            ),
        )
    }
}

/**
 * Одно из двух действий с базой. Выглядит как [OptionButton], но всегда
 * в «идле»: это команда, а не выбор, поэтому она никогда не остаётся белой
 * после поднятого пальца — белым только вспыхивает, пока нажата.
 */
@Composable
private fun DatabaseButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScPressSurface(
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = ScDimens.ButtonPaddingH,
            vertical = ScDimens.ButtonPaddingV,
        ),
        onClick = onClick,
    ) {
        ScPressLabel(label)
    }
}

/**
 * Кнопка выбора размера текста: та же [ScPressSurface], что и у любой нажимаемой
 * поверхности, но вместо подписи — глиф `sc_ic_format_size`, и **размер глифа**
 * разный у трёх ступеней (см. [TextScaleStep.iconSize]) — так кнопка сама
 * обозначает «маленький / средний / большой», без слов.
 *
 * Высота у всех трёх кнопок **одинаковая** ([ScDimens.OptionButtonHeight]) —
 * разной бывает только иконка внутри; иначе ряд плясал бы по высоте.
 *
 * Выбранная — акцентная (тот же тон, что у нажатой поверхности), так что
 * «выбрано» и «нажато» говорят на одном языке.
 */
@Composable
private fun OptionButton(
    iconSize: Dp,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScPressSurface(
        // Высота одна у всех трёх кнопок (по средней ступени), сама иконка —
        // разного размера; поэтому вертикальные отступы — без `ButtonPaddingV`
        // (крупная 30 dp иконка иначе не влезла бы в эту высоту).
        modifier = modifier.height(ScDimens.OptionButtonHeight),
        selected = selected,
        contentPadding = PaddingValues(horizontal = ScDimens.ButtonPaddingH),
        onClick = onClick,
    ) {
        Icon(
            painter = painterResource(R.drawable.sc_ic_format_size),
            // Подпись озвучивается для скринридеров; размер — по ступени.
            contentDescription = "Размер текста",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Preview(showBackground = true, name = "Options", widthDp = 420, heightDp = 900)
@Composable
private fun OptionsPreview() {
    ScTheme {
        OptionsScreen()
    }
}
