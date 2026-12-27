package com.sc.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScPressSurface
import com.sc.app.ui.theme.ScText

/**
 * Диалог на собственном языке приложения: не M3-шный `AlertDialog`, а приподнятая
 * [ScCard], плавающая над затемнением, с тем же радиусом и тенью, что у
 * любой другой карточки.
 *
 * У диалога M3 своя форма (28 dp), своя тональная поверхность и свои кнопки —
 * вторая дизайн-система внутри приложения. Этот — карточка, поэтому выглядит
 * как остальной экран, а тап снаружи или «Отмена» его закрывает.
 *
 * Общий для всех экранов: подтверждения на «Рецепте», справка в «Базе
 * рецептов», предупреждения редактора — все они собраны из одних и тех же
 * [DialogText] и [DialogButtons].
 */
@Composable
fun ScDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        ScCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScDimens.ScreenPadding),
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = ScDimens.CardPaddingH,
                    vertical = ScDimens.CardPaddingV,
                ),
                verticalArrangement = Arrangement.spacedBy(ScDimens.ItemGap),
            ) {
                content()
            }
        }
    }
}

/** Одна строка тела диалога — стили выбирает вызывающая сторона. */
@Composable
fun DialogText(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(text = text, style = style, color = color)
}

/**
 * Две кнопки внизу диалога, поставленные одна над другой.
 *
 * Они используют то же поведение нажатия, что и всё приложение, — приподнятая
 * поверхность, которая проседает и белеет при нажатии — и занимают всю ширину
 * диалога, чтобы обе были одинаково легко нажимаемыми при любой длине подписи.
 *
 * [confirmEnabled] = false оставляет поверхность подтверждения в покое и
 * проглатывает нажатие, как ведёт себя выключенная кнопка.
 */
@Composable
fun DialogButtons(
    confirm: Pair<String, () -> Unit>,
    dismiss: Pair<String, () -> Unit>,
    confirmEnabled: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScDimens.DialogButtonGap),
    ) {
        // Подтверждение первым: это то действие, ради которого диалог и открыт, —
        // как в диалогах таблиц основная кнопка ставится сверху.
        ScPressSurface(
            onClick = confirm.second,
            enabled = confirmEnabled,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = ScDimens.DialogButtonPaddingH,
                vertical = ScDimens.DialogButtonPaddingV,
            ),
        ) {
            Text(
                confirm.first,
                style = DialogAction,
                color = if (confirmEnabled) {
                    DialogActionColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        ScPressSurface(
            onClick = dismiss.second,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = ScDimens.DialogButtonPaddingH,
                vertical = ScDimens.DialogButtonPaddingV,
            ),
        ) {
            Text(dismiss.first, style = DialogAction, color = DialogActionColor)
        }
    }
}

/**
 * Уведомление приложения: [ScDialog] с одним сообщением и единственной
 * кнопкой «OK».
 *
 * Пришло на смену снекбару: тот всплывал внизу между кнопок, его было легко
 * не заметить, а сообщения о судьбе базы («База выгружена», «Ошибка файла…»)
 * человек ждёт и должен увидеть. Диалог затемняет экран и не даёт пропустить
 * ответ; кнопка одна — сообщению нечего спросить, кроме согласия. Закрывается
 * и тапом снаружи: это не вопрос, отменять нечего.
 */
@Composable
fun ScNoticeDialog(
    text: String,
    onClose: () -> Unit,
) {
    ScDialog(onDismissRequest = onClose) {
        DialogText(text = text, style = DialogBody)
        ScPressSurface(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = ScDimens.DialogButtonPaddingH,
                vertical = ScDimens.DialogButtonPaddingV,
            ),
        ) {
            Text(text = "OK", style = DialogAction, color = DialogActionColor)
        }
    }
}

/** Заголовок диалога: размер и насыщенность заголовка экрана. */
val DialogTitle: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.screenTitle

/** Сообщение в диалоге-предупреждении — роль «Основной». */
val DialogBody: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.main

/** Кнопки диалога: своя роль «Кнопки» — параметры как у «Позиций». */
val DialogAction: TextStyle
    @Composable @ReadOnlyComposable get() = ScText.buttons

/**
 * Кнопки диалога — самый тёмный текст на поверхности: M3-шный `primary` по
 * умолчанию — средний серый, который рядом с почти чёрным телом читается как подсказка.
 */
val DialogActionColor: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
