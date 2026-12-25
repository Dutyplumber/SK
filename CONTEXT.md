# SK — «Смоля кухня»: конспект проекта

Файл для продолжения работы в новом чате. Прочитай его целиком перед тем, как
что-то менять.

## Предпочтения пользователя (читать в первую очередь)

- Общается **по-русски**, короткими фразами; часто скидывает скриншоты — их
  нужно смотреть и сверять с `ui_state` (bounds, тексты).
- Дизайн: **мягкий, молочный, приглушённый**. Только серый монохром + **белый**
  акцент (`SkPressedPeach` теперь `#FFFFFF`). Цветных оттенков нет вообще.
- Всё «raised» — карточки, кнопки, чипы, шапка, меню: через `SkElevationRaised`.
- Отступы только из `SkDimens`, текст только `SkText.*`, тени только
  `SkElevationRaised/Pressed`. Никаких магических чисел в экранах.
- **Ripple'а в приложении нет.** Нажатие = карточка проваливается (тень
  `8 → 3 dp`) и **заливается белым**. Это сделано глобально (см. «Нажатие»).
- Предпочитает **простой, прямой ответ** с пояснением «почему» — но без воды.
- **Не напоминать** про branch protection / защиту ветки — это осознанно
  оставляем как есть.
- **Кириллицу править только через файловые инструменты** (`write_file`,
  `replace_file_content`, `multi_replace_file_content`); PowerShell-замены
  ломали кодировку (было: `Set-Content -Encoding UTF8` испортил русский текст).
- Имена ресурсов в `res/` — только `a-z`, `0-9`, `_` (заглавные запрещены:
  `SKlogo.png` не скомпилируется → переименовали в `sklogo.png`).
- **После правок проверять, что свежий APK реально установлен**: однажды
  полчаса искали «баг», а на обоих устройствах стояла старая сборка.
  `adb shell dumpsys package com.sk.app | grep lastUpdateTime` против даты
  `app/build/outputs/apk/debug/app-debug.apk`.

## Что это за приложение

Android-приложение-справочник рецептов. Пока только каркас + два экрана:
**База рецептов** (список, поиск, категории) и **Опции** (размер текста).
Название приложения и бренд — «Смоля кухня» (в шапке меню слово «Меню» и логотип).

## Стек и версии

| Что | Значение |
|---|---|
| Пакет | `com.sk.app` |
| Gradle | 9.6.0 (wrapper), AGP **9.5.3** |
| Kotlin | 2.2.10, плагин `kotlin-serialization` |
| compileSdk | **37.2** (`release(37) { minorApiLevel = 2 }`) |
| targetSdk | 37, minSdk 24 |
| Compose BOM | 2026.12.00 |
| UI | Material 3 (`androidx.compose.material3`) |
| Навигация | **Navigation 3** (`androidx.navigation3` 1.2.2, `NavDisplay` + `rememberNavBackStack`) |
| Настройки | Preferences **DataStore** 1.3.0 |
| Сериализация | kotlinx-serialization-core **1.7.3** (не 1.13 — та требует Kotlin 2.4) |
| Иконки | `material-icons-core` (сейчас только `Icons.Filled.Menu`) |
| Шрифт | **Onest** (в `res/font/onest_{regular,medium,semibold,bold}.ttf`) |

`local.properties` в `.gitignore` (у него `sdk.dir=D:\AndrooidSDK` — **две «о»**).

## Структура кода

```
app/src/main/java/com/sk/app/
├── MainActivity.kt           — только точка входа: enableEdgeToEdge + setContent { App() }
├── data/
│   └── SettingsRepository.kt — DataStore: текст. размер (единственная настройка)
└── ui/
    ├── App.kt                — корень: SkTheme + SkBackground + SkNavigationDrawer + NavDisplay
    ├── components/
    │   ├── SkTopAppBar.kt    — общая шапка (raised, скругление снизу, гамбургер)
    │   ├── SkDrawer.kt       — собственный drawer (без свайпа), анимация 300 ms
    │   └── SkListItem.kt     — карточка-строка для списков (title/subtitle/trailing/onClick)
    ├── model/
    │   └── Recipe.kt         — Recipe + RecipeCategories + SampleRecipes (демо-данные)
    ├── screens/
    │   ├── Destination.kt    — @Serializable NavKey: RecipeBaseKey, OptionsKey, RecipeDetailKey (задел)
    │   ├── Destinations.kt   — обёртки RecipeBaseDestination, OptionsDestination
    │   ├── RecipeBaseScreen.kt — «База рецептов»
    │   └── OptionsScreen.kt  — «Опции» (сейчас только размер текста)
    └── theme/
        ├── Color.kt          — палитра (только light) + градиентные стопы + SkPressedPeach
        ├── Font.kt           — OnestFamily
        ├── Type.kt           — полная M3-шкала (всё SemiBold)
        ├── TextTypes.kt      — 5 ролей текста + TextScaleStep + SkText + scaledTypography
        ├── Theme.kt          — SkTheme: lightColorScheme + LocalRippleConfiguration
        ├── Shape.kt          — M3 shapes
        ├── SkDimens.kt       — ВСЕ отступы приложения
        ├── SkElevation.kt    — SkElevationRaised/Pressed, SkCard, chip*, textFieldColors
        └── GradientBackground.kt — SkBackground (вертикальный градиент)
```

**Правило:** экран = один файл в `screens/`; компонент — в `components/`;
токены (отступы/цвета/текст/тени) — в `theme/`. Никаких «магических» чисел в экранах.

## Дизайн-система

### Цвет — только серый + белый акцент

Палитра монохромная (R=G=B), светлая тема **единственная** (тёмной нет и не будет).

| Токен | Значение |
|---|---|
| `md_theme_light_background` / градиент | `#DCDCDC` середина |
| `md_theme_light_surface` (карточки) | `#E4E4E4` (чуть светлее фона) |
| `onSurface` | `#1F1F1F` |
| `outline` | `#8E8E8E` |
| `outlineVariant` | `#CFCFCF` |
| `SkGradientTopLight` / `BottomLight` | `#FAFAFA` → `#B6B6B6` |
| `SkInputBackground` (поля ввода) | `#FDFDFD`, без рамки |
| **`SkPressedPeach`** (единственный акцент, теперь **белый**) | **`#FFFFFF`** |
| `SkPressedContainer` | синоним `SkPressedPeach` — заливка нажатой/выбранной поверхности |

`SkPressedPeach` / `SkPressedContainer` (`#FFFFFF`) используется:
1. заливка карточки/кнопки/чипа, пока она нажата;
2. фон выбранной кнопки `OptionButton` («−15 / Норм / +15»);
3. фон выбранного `FilterChip` (`chipColors()`).

Цвет менялся с терракоты `#E7C3AF`: ripple убран, и «нажатие = белая
поверхность» оказалось единым и хорошо читаемым языком (см. «Нажатие»).
Название `SkPressedPeach` — историческое, не переименовывали.

### Нажатие (press feedback) — БЕЗ ripple

Ripple в приложении выключен глобально, вместо него поверхность
«вдавливается» и светлеет до белого:

- `SkTheme` даёт **два** лока — `LocalRippleConfiguration provides SkRipple`
  (`RippleConfiguration(color = Color.Transparent)`) и
  `LocalRippleThemeConfiguration provides SkRippleTheme`
  (`RippleThemeConfiguration(Focus.Opacity)`). Оба нужны: если отдать только
  прозрачный цвет, ripple всё равно падает на `LocalContentColor`.
- Поверхности: `SkCard` — `collectIsPressedAsState()` → тень
  `SkElevationRaised → SkElevationPressed`, фон `surface → SkPressedContainer`;
  у `Modifier.clickable` в карточке явно `indication = null`.
- `OptionButton` — свой `interactionSource`, `containerColor =
  if (selected || pressed) SkPressedContainer else surface`.
- Чипы — `selectedContainerColor = SkPressedContainer`, ripple нет, только
  просадка тени (`chipElevation`).
- **Почему не белый ripple**: 10 % белого state layer на `#E4E4E4` почти
  незаметен, а в material3 1.5 `RippleConfiguration.rippleAlpha` объявлен
  `@Deprecated` — поддерживаемого способа поднять альфу нет.

### Текст — 5 ролей (`TextTypes.kt`)

Порядок по убыванию: **Название → Название экрана → Название предмета →
Подпись предмета → Служебный мелкий**

| Enum | Русское имя | Base | Weight |
|---|---|---|---|
| `Heading` | Название | **30** | SemiBold |
| `ScreenTitle` | Название экрана | **24** | **Bold** |
| `ItemTitle` | Название предмета | **21** | **Bold** |
| `ItemSubtitle` | Подпись предмета | **18** | SemiBold |
| `Caption` | Служебный мелкий | **14** | SemiBold |

`TextScaleStep` (переключатель «−15 / Норм / +15»):
`Small(0.85f, "−15")`, `Default(1.0f, "Норм")`, `Large(1.15f, "+15")`.
`AppTextStyles` округляет до целых sp (`roundedSp()`).

| Роль | −15 | Норм | +15 |
|---|---|---|---|
| Название | 26 | 30 | 35 |
| Название экрана | 20 | 24 | 28 |
| Название предмета | 18 | 21 | 24 |
| Подпись предмета | 15 | 18 | 21 |
| Служебный мелкий | 12 | 14 | 16 |

В коде: `SkText.heading / screenTitle / itemTitle / itemSubtitle / caption`.
`scaledTypography()` мапит слоты M3 (headlineSmall→ScreenTitle, titleMedium→Heading,
bodyMedium/labelLarge→ItemSubtitle, labelMedium/labelSmall→Caption) — чтобы кнопки/поля/чипы
менялись вместе с размером.

### Отступы — `SkDimens`

| Токен | Значение |
|---|---|
| `ScreenPadding` | 8.dp |
| `TopGap` | 8.dp |
| `SectionGap` | 6.dp |
| `ItemGap` | 6.dp |
| `CardPaddingH` / `CardPaddingV` | 16 / 14 dp |
| `CardRadius` | 12.dp |
| `EmptyStateTop` | 20.dp |
| `ListEndGap` | 10.dp |
| `DrawerHeaderGap` | 36.dp — зазор между шапкой drawer («Меню» + логотип) и первым пунктом; половина высоты строки-карточки |

### Тени — `SkElevation.kt`

- `SkElevationRaised = 8.dp` (было 6, подняли на 30 %)
- `SkElevationPressed = 3.dp` (было 2)

Все raised-элементы идут через `SkElevationRaised`: `SkCard`, `SkListItem`,
`SkTopAppBar`, drawer, кнопки, чипы.

### Компоненты

- **`SkCard(modifier, onClick, containerColor)`** — `shadow(8.dp)` + `clip(RoundedCornerShape(CardRadius))` + `background(surface или containerColor)`. Если передан `onClick` — `clickable(indication = null)` и press-состояние: тень 3 dp + белая заливка.
- **`SkListItem(title, subtitle, trailing, onClick, containerColor)`** — `SkCard` + `Row` с `SkText.itemTitle` / `SkText.itemSubtitle` / `SkText.caption`.
- **`SkTopAppBar(title, onMenuClick, actions)`** — raised, скругление снизу 20 dp, гамбургер `Icons.Filled.Menu`.
- **`chipElevation(selected)`** / **`chipColors()`** — чипы: 8 dp, выбранный = `SkPressedContainer` (белый), без обводки (`border = null` в экране).
- **`textFieldColors()`** — поля: `SkInputBackground`, рамка прозрачная во всех состояниях.
- **`SkBackground`** — вертикальный градиент, оборачивает контент `NavDisplay`.

### Drawer — свой, не M3 (`SkDrawer.kt`)

- `ModalNavigationDrawer` **не используется** (у него встроенный свайп и свой спек 256 ms, который нельзя переопределить). Вместо него: `Box` → `content()` → скрим (`Box` с `background(Black, alpha=0.32*progress)` + `clickable`) → `ModalDrawerSheet` с `graphicsLayer { translationX = -(1 - progress) * size.width }`.
- `progress` = `animateFloatAsState(..., tween(300, FastOutSlowInEasing))` — **открытие и закрытие 300 ms**.
- `BackHandler(enabled = isOpen)` — «назад» закрывает меню.
- Ширина листа — `fillMaxWidth(0.66f)` (не больше 2/3 экрана).
- `Modifier.statusBarsPadding()` на листе — **важно**: без него скругление `topEnd` уходит под статус-бар.
- Форма: `RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)`.
- Фон: `drawerContainerColor = Color.Transparent` + `clip(shape)` + `background(Brush.verticalGradient(TopLight..BottomLight))` — градиент как на экранах.
- Шапка внутри листа: `Row(fillMaxWidth, CenterVertically, padding start/end = ScreenPadding, top = CardPaddingV, bottom = SectionGap)`:
  - `Text("     Меню", style = SkText.heading)` — слева (с ведущими пробелами, чтобы отступить от края);
  - `Spacer(Modifier.weight(1f))`;
  - `Image(painterResource(R.drawable.sklogo), Modifier.size(LogoSize))` — справа.
  - **`LogoSize = 80.dp`** (константа в конце файла).
- Пункты меню — `SkListItem` (title = label, subtitle = hint), **без подсветки выбранного** (просто кнопки; нажатие = просадка тени + белая заливка).
- `Column` с пунктами имеет `padding(top = SkDimens.DrawerHeaderGap)` — воздух между шапкой и списком.
- `SkDrawerEntries`: «База рецептов / Поиск и категории», «Опции / Размер текста».

### Навигация (`App.kt` + `screens/Destination.kt`)

- `rememberNavBackStack(RecipeBaseKey)` + `NavDisplay(backStack, onBack, entryDecorators = [rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()], entryProvider = entryProvider { entry[RecipeBaseKey] {...}, entry[OptionsKey] {...} })`.
- Переход из меню: `backStack.clear(); backStack.add(entry.key)` — разделы «равны», назад не ходит по ним.
- `rememberViewModelStoreNavEntryDecorator()` — ViewModel привязан к записи стека.
- `RecipeDetailKey(recipeId)` объявлен, но экран деталей ещё не сделан.

### Настройки (`SettingsRepository.kt`)

- `preferencesDataStore(name = "sk_settings")` на `Context`.
- `textScale: Flow<TextScaleStep>` — по имени enum (`"Small"`/`"Default"`/`"Large"`), неизвестное → `Default`.
- `suspend fun setTextScale(step)`.
- В `App.kt`: `val textScale by settings.textScale.collectAsState(initial = TextScaleStep.Default)` — **DataStore = единственный источник правды**; `onTextScaleChange = { scope.launch { settings.setTextScale(it) } }`.
- Побочка: первый кадр может мигнуть `Default`, пока DataStore не прочитан.

## Экраны

### «База рецептов» (`RecipeBaseScreen.kt`)
- `SkTopAppBar("База рецептов", onMenuClick)`.
- `OutlinedTextField` поиск (placeholder «Поиск по названию или категории»), `borderless`, `textFieldColors()`.
  - **`textStyle = SkText.itemTitle`** — вводимый пользователем текст размером с название предмета (21 sp); плейсхолдер остался `SkText.itemSubtitle`.
- Ряд `FilterChip` категорий (горизонтальный скролл, `border = null`, `chipElevation`, `chipColors`).
- `LazyColumn` из `SkListItem` (title = рецепт, subtitle = категория, trailing = «25 мин»).
- Фильтрация: и по тексту, и по категории (`remember(query, category)`).
- Пустое состояние: «Ничего не найдено».

### «Опции» (`OptionsScreen.kt`)
- `SkTopAppBar("Опции", onMenuClick)`.
- `SkCard`: `Text("Размер текста", SkText.heading)` + три `OptionButton` в `Row` (weight 1f каждый): «−15», «Норм», «+15».
- `OptionButton` = `ElevatedButton` со своим `interactionSource`: `SkElevationRaised/Pressed`, `containerColor = if (selected || pressed) SkPressedContainer else surface` (при нажатии белеет, даже если не выбран).
- Подписи текста «Текущий размер» **удалены** по просьбе.

## Тесты / сборка / CI

- `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest` — оба зелёные (1 юнит-тест).
- GitHub Actions: `.github/workflows/build.yml` — JDK 25, `android-actions/setup-android@v3` ставит `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools`; затем `assembleDebug` + `testDebugUnitTest`. Первые прогоны падали (нет android-37.2 на раннере; `gradlew` был 100644 → exit 126) — сейчас зелёный.
- Репозиторий: `https://github.com/Dutyplumber/SK.git`, ветка `main`, **публичный**. Правило защиты ветки создано, но владелец его обходит (push напрямую работает; в пуше видно `Bypassed rule violations ... Required status check "Assemble and test"`).

## Состояние git (на момент паузы)

- **Последний коммит:** `4e47058` «Press feedback: white fill and elevation drop, no ripple» — 7 файлов, +121/−25. Запушен в `origin/main`, дерево чистое.
- Предыдущий: `802bcf8` «Options screen, Navigation3, DataStore, Onest, logo, drawer rework».
- В `4e47058` вошло: press-фидбэк без ripple (тень+белая заливка), `OptionButton`/чипы/`SkCard`, поиск `SkText.itemTitle`, `DrawerHeaderGap`, `SkPressedPeach = #FFFFFF`.
- **Важно:** свежий APK был установлен только на `R52Y40105MP` (USB) в 06:20. На `192.168.50.231:41797` (Wi-Fi) — сборка от 05:16, то есть без press-фидбэка. Перед проверкой — переустановить.
- В Android Studio файлы могут быть помечены красным/коричневым — это «изменён», а не ошибка.
- Неиспользуемый `res/drawable/sklogosolid.jpg` — для будущего стартового экрана, не подключать.
- Папка `incoming/` (исходники логотипов: `SKlogo.png`, `sklogosolid.jpg`) лежит в корне — если не нужна, удалить/добавить в `.gitignore`.

## Известные незаконченные вещи / идеи

- Экран **детали рецепта** (`RecipeDetailKey` готов, UI нет).
- **Стартовый экран** с `sklogosolid.jpg`.
- **Иконки** — пока только `Icons.Filled.Menu`; идея: Phosphor/Tabler как `ImageVector`.
- `nunito_*` шрифтов больше нет (заменён на Onest).
- `LogoSize` в dp — логотип **не** масштабируется вместе с размером текста.
- Drawer: свайпа нет (сознательно), закрытие — по Back/scope/скрим-тап.
- **Белый цвет как акцент**: если белый press/selected окажется слишком резким — можно развести: pressed `#F2F2F2`, selected чистый белый (пользователь пока сказал «очень хорошо», не трогать).
- Качество press-состояния на чипах (`FilterChip`) не проверено: у чипов теперь нет ripple, только просадка тени — белый только у выбранного.

## Процесс работы (как мы делали)

- Деплой: `adb install -r app-debug.apk` на `192.168.50.231:41797` (SM-N770F, Wi-Fi) или `R52Y40105MP` (SM-X626B, USB). Скриншоты: `adb shell screencap` + `pull`.
- **Всегда сверять, что установлена свежая сборка**: сравнить дату `app/build/outputs/apk/debug/app-debug.apk` и `adb shell dumpsys package com.sk.app | grep lastUpdateTime`. Был случай: жалоба «не работает», а на обоих устройствах стояла старая сборка.
- UI проверяли через `ui_state` (дерево) — сверять bounds/тексты.
- Правки — через `write_file` / `replace_file_content` / `multi_replace_file_content`; **кириллицу не заменять через PowerShell** (было ломание кодировки: `Set-Content -Encoding UTF8` портил русский текст → потом чистили).
- `run_shell_command` в этой сессии ломался (`Invalid argument ... commandLine`) — пользователь делал переименование/удаление файлов руками.
- Логотип: `res/drawable/sklogo.png` (имя ресурса — только `a-z0-9_`, заглавные буквы запрещены!).

## Команды на день

```powershell
# Wi-Fi устройство
& "D:\AndrooidSDK\platform-tools\adb.exe" connect 192.168.50.231:41797
& "D:\AndrooidSDK\platform-tools\adb.exe" -s 192.168.50.231:41797 install -r app\build\outputs\apk\debug\app-debug.apk

# USB устройство
& "D:\AndrooidSDK\platform-tools\adb.exe" -s R52Y40105MP install -r app\build\outputs\apk\debug\app-debug.apk
& "D:\AndrooidSDK\platform-tools\adb.exe" -s R52Y40105MP shell am force-stop com.sk.app; am start -n com.sk.app/.MainActivity

# проверка, что поставилось именно свежее
& "D:\AndrooidSDK\platform-tools\adb.exe" -s R52Y40105MP shell dumpsys package com.sk.app | Select-String lastUpdateTime
Get-ChildItem app\build\outputs\apk\debug\app-debug.apk | Select-Object LastWriteTime
```

`javap` в этой установке лежит в `D:\AndroidStudio\jbr\bin\javap.exe`
(по умолчанию НЕ в `Program Files`); исходники material3 — в
`~/.gradle/caches/modules-2/files-2.1/androidx.compose.material3/material3-android/1.5.0/*-sources.jar`.
Это сильно помогает, когда API вроде существует, но помечен deprecated.

