package com.sc.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sc.app.ui.theme.ScCard
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScSnackbarContainer
import com.sc.app.ui.theme.ScText

/**
 * Снекбар приложения: короткое сообщение, всплывающее внизу экрана и
 * уходящее само.
 *
 * Один на все экраны: [ScCard] с белой заливкой [ScSnackbarContainer], той же
 * приподнятой тенью и фаской. Белый — чтобы сообщение было видно сразу, не
 * всматриваясь (серая `surface` сливалась бы с фоном); подпись — `ScText.main`,
 * цвет `onSurface`.
 *
 * Именно `ScCard`, а не снекбар M3: тот рисует тёмную инверсную поверхность,
 * самую тёмную вещь в полностью светлом приложении. Подключение — `SnackbarHost`
 * с этим компонентом в слоте `snackbar`:
 * `SnackbarHost(state, snackbar = { ScSnackbar(it) })`.
 */
@Composable
fun ScSnackbar(data: SnackbarData) {
    ScCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(ScDimens.ScreenPadding),
        containerColor = ScSnackbarContainer,
    ) {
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
