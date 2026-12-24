package com.sk.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Debug screen for checking palette, typography and shadows on a real device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoScreen(
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    textScale: TextScaleStep = TextScaleStep.Default,
    onTextScaleChange: (TextScaleStep) -> Unit = {},
    onAction: () -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var quantity by remember { mutableFloatStateOf(3f) }
    var useSwitch by remember { mutableStateOf(true) }
    var checked by remember { mutableStateOf(false) }
    var selectedChip by remember { mutableIntStateOf(0) }
    val chips = listOf("Первый", "Второй", "Третий")

    Scaffold(
        // Transparent so the breathing backdrop in SkBackground shows through.
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Материал 3") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAction,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 8.dp,
                    pressedElevation = 2.dp,
                    focusedElevation = 8.dp,
                    hoveredElevation = 8.dp
                )
            ) {
                Text(text = "+", style = SkText.screenTitle)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Демонстрация компонентов Material 3",
                style = SkText.screenTitle
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = darkTheme,
                    onCheckedChange = onDarkThemeChange,
                    colors = switchColors()
                )
                Text(
                    text = if (darkTheme) "Тёмная тема" else "Светлая тема",
                    style = SkText.body
                )
            }

            TextSizeControl(
                step = textScale,
                onStepChange = onTextScaleChange
            )

            TypeScaleCard()

            PaletteCard()

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Карточка с полями ввода",
                        style = SkText.heading
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Имя") },
                        placeholder = { Text("Введите имя") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Заметка") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "Количество: ${quantity.toInt()}",
                style = SkText.body
            )
            Slider(
                value = quantity,
                onValueChange = { quantity = it },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = useSwitch,
                    onCheckedChange = { useSwitch = it },
                    colors = switchColors()
                )
                Text("Переключатель", style = SkText.body)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = { checked = it })
                Text("Чекбокс", style = SkText.body)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedChip == index,
                        onClick = { selectedChip = index },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ElevatedButton(
                    onClick = onAction,
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.elevatedButtonElevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 2.dp
                    )
                ) { Text("Сохранить") }

                OutlinedButton(onClick = onAction) { Text("Отмена") }
            }
        }
    }
}

@Composable
private fun TypeScaleCard() {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Виды текста", style = SkText.heading)

            RoleRow(TextRole.ScreenTitle, "Название экрана", SkText.screenTitle)
            RoleRow(TextRole.Heading, "Заголовок", SkText.heading)
            RoleRow(TextRole.Body, "Обычный текст", SkText.body)
            RoleRow(TextRole.Caption, "Служебный мелкий", SkText.caption)
        }
    }
}

@Composable
private fun RoleRow(role: TextRole, label: String, style: androidx.compose.ui.text.TextStyle) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = style,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${role.baseSize.toInt()}sp",
            style = SkText.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Off and on states share exactly the same track and thumb colours: the switch
 * is read by the thumb position alone. The track is tinted with `primary` so it
 * stays visible against the milky surface.
 */
@Composable
private fun switchColors(): SwitchColors = SwitchDefaults.colors(
    // Thumb: the surface colour, so the slider reads as a cut-out hole in the
    // track instead of a separate object sitting on top of it.
    uncheckedThumbColor = MaterialTheme.colorScheme.surface,
    checkedThumbColor = MaterialTheme.colorScheme.surface,
    // Track: same colour in both states.
    uncheckedTrackColor = MaterialTheme.colorScheme.primary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedBorderColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedIconColor = MaterialTheme.colorScheme.surface,
    checkedIconColor = MaterialTheme.colorScheme.surface,
    disabledUncheckedThumbColor = MaterialTheme.colorScheme.surface,
    disabledUncheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    disabledUncheckedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    disabledCheckedThumbColor = MaterialTheme.colorScheme.surface,
    disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    disabledCheckedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
)

/**
 * Three-position text size regulator. The switch here is a debug stand-in —
 * the product control will sit in settings.
 */
@Composable
private fun TextSizeControl(
    step: TextScaleStep,
    onStepChange: (TextScaleStep) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Размер текста", style = SkText.body)
        Spacer(modifier = Modifier.weight(1f))
        TextScaleStep.entries.forEach { entry ->
            FilterChip(
                selected = entry == step,
                onClick = { onStepChange(entry) },
                label = {
                    Text(
                        text = when (entry) {
                            TextScaleStep.Small -> "М"
                            TextScaleStep.Default -> "С"
                            TextScaleStep.Large -> "Б"
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun PaletteCard() {
    val scheme = MaterialTheme.colorScheme
    val swatches = listOf(
        "primary" to scheme.primary,
        "onPrimary" to scheme.onPrimary,
        "primaryContainer" to scheme.primaryContainer,
        "onPrimaryContainer" to scheme.onPrimaryContainer,
        "secondaryContainer" to scheme.secondaryContainer,
        "surface" to scheme.surface,
        "surfaceVariant" to scheme.surfaceVariant,
        "outline" to scheme.outline,
        "error" to scheme.error
    )

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Палитра", style = SkText.heading)
            swatches.forEach { (name, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .height(28.dp)
                            .weight(1f)
                            .background(color, RoundedCornerShape(8.dp))
                    ) {}
                    Text(
                        text = name,
                        style = SkText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Demo Light", widthDp = 420, heightDp = 900)
@Composable
private fun DemoScreenLightPreview() {
    SkTheme(darkTheme = false, textScale = TextScaleStep.Default) { DemoScreen() }
}

@Preview(showBackground = true, name = "Demo Dark", widthDp = 420, heightDp = 900)
@Composable
private fun DemoScreenDarkPreview() {
    SkTheme(darkTheme = true, textScale = TextScaleStep.Default) { DemoScreen() }
}

@Preview(showBackground = true, name = "Text Small", widthDp = 420, heightDp = 900)
@Composable
private fun DemoScreenTextSmallPreview() {
    SkTheme(darkTheme = false, textScale = TextScaleStep.Small) {
        DemoScreen(darkTheme = false, textScale = TextScaleStep.Small)
    }
}

@Preview(showBackground = true, name = "Text Large", widthDp = 420, heightDp = 900)
@Composable
private fun DemoScreenTextLargePreview() {
    SkTheme(darkTheme = false, textScale = TextScaleStep.Large) {
        DemoScreen(darkTheme = false, textScale = TextScaleStep.Large)
    }
}
