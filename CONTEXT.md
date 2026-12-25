# SC — «Смоля кухня»: конспект проекта

Файл для продолжения работы в новом чате. Прочитай его целиком перед тем, как
что-то менять.

## Предпочтения пользователя (читать в первую очередь)

- Общается **по-русски**, короткими фразами; часто скидывает скриншоты — их
  нужно смотреть и сверять с `ui_state` (bounds, тексты).
- Дизайн: **мягкий, молочный, приглушённый**. Только серый монохром + **белый**
  акцент (`ScPressedPeach` = `#FFFFFF`). Одно цветное пятно — кирпичный FAB
  (`ScFabContainer = #B57A63`).
- Всё «raised» — карточки, кнопки, чипы, шапка, меню: через `ScElevationRaised`.
- Отступы только из `ScDimens`, текст только `ScText.*`, тени только
  `ScElevationRaised/Pressed`. Никаких магических чисел в экранах.
- **Ripple'а в приложении нет.** Нажатие = поверхность проваливается (тень
  `16 → 6 dp`) и **заливается белым**. Одинаково у карточек и `ScPressSurface`.
- **Диалоги — свои** (`ScDialog`), не M3 `AlertDialog`.
- Предпочитает **простой, прямой ответ** с пояснением «почему» — но без воды.
- **Не напоминать** про branch protection / защиту ветки — это осознанно
  оставляем как есть.
- **Кириллицу править только через файловые инструменты** (`write_file`,
  `replace_file_content`, `multi_replace_file_content`); PowerShell-замены
  ломали кодировку.
- Имена ресурсов в `res/` — только `a-z`, `0-9`, `_` (заглавные запрещены).
- **После правок проверять, что свежий APK реально установлен**: однажды
  полчаса искали «баг», а на обоих устройствах стояла старая сборка.
  `adb shell dumpsys package com.sc.app | grep lastUpdateTime` против даты
  `app/build/outputs/apk/debug/app-debug.apk`.
- Ассет `sc_base.csv` правится часто (демо-данные для проверки UI); при смене
  ассета на устройстве нужен `adb shell pm clear com.sc.app` — иначе файл
  в `filesDir` останется старым.

## Что это за приложение

Android-приложение-справочник рецептов. Три экрана: **База рецептов** (список,
поиск, категории), **Рецепт** (детальный экран: пересчёт граммовок, чекбоксы,
сброс) и **Опции** (размер текста, выгрузка/загрузка базы).
Название приложения и бренд — «Смоля кухня» (в шапке меню слово «Меню» и логотип).

**Наружная база данных** — CSV `sc_base.csv` в `filesDir/sc_base/`; при первом
запуске копируется из `assets/sc_base.csv` (шапка + один демо-рецепт «Блины»).
Выгрузка/загрузка — через системный файлпикер.

## Стек и версии

| Что | Значение |
|---|---|
| Пакет | `com.sc.app` |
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
app/src/main/java/com/sc/app/
├── MainActivity.kt           — только точка входа: enableEdgeToEdge + setContent { App() }
├── data/
│   ├── SettingsRepository.kt — DataStore: текст. размер, экспорт-uri, время экспорта
│   ├── RecipeCsv.kt          — CSV-кодек базы (encode/decode, RFC 4180, BOM, склейка строк)
│   ├── RecipeMerge.kt        — слияние файла в базу (added/changed/unchanged)
│   └── RecipeRepository.kt   — файл filesDir/sc_base/sc_base.csv, load/export/import
└── ui/
    ├── App.kt                — корень: тема + фон + drawer + NavDisplay + файлпикеры
    ├── PersistableCreateDocument.kt — свой контракт CreateDocument с persistable-грантом
    ├── components/
    │   ├── ScTopAppBar.kt    — шапка (hamburger или стрелка назад, note в скобках) + ScTopBarAction
│   └── ScListItem.kt     — карточка-строка (title/subtitle/trailing/onClick); без подписи —
│                           та же высота, заголовок по центру (SingleLineTitle)
    ├── ScAutoScroll.kt     — scBringCursorIntoView, rememberImeVisible/BottomPx, ImplicitBlurOnImeHide
    ├── model/
    │   ├── Recipe.kt         — Recipe, Ingredient, RecipeCategories, RecipeUnits
    │   └── RecipeScaler.kt   — состояние пересчёта: RecipeState, scaleFactorFor,
    │                           roundToOneDecimal, formatAmount, filterAmountInput
    ├── screens/
    │   ├── Destination.kt    — @Serializable NavKey: StartKey, RecipeBaseKey, OptionsKey,
    │   │                       RecipeDetailKey(recipeId: String), RecipeEditorKey
    │   ├── Destinations.kt   — обёртки StartDestination, RecipeBaseDestination,
    │   │                       RecipeDetailDestination, OptionsDestination,
    │   │                       RecipeEditorDestination
    │   ├── StartScreen.kt    — «Старт»: одна карточка, логотип, три кнопки, подпись
    │   ├── RecipeBaseScreen.kt — «База рецептов» (клик по карточке → рецепт, «+» → редактор)
    │   ├── RecipeDetailScreen.kt — «Рецепт» + RecipeNotFoundScreen
    │   ├── RecipeEditorScreen.kt — «Новый рецепт» (пустой: только шапка + назад)
    │   └── OptionsScreen.kt  — «Опции»: размер текста + база рецептов
    └── theme/
        ├── Color.kt          — палитра (только light) + градиент + ScInputBackground + ScFabContainer
        ├── Font.kt           — OnestFamily
        ├── Type.kt           — полная M3-шкала (всё SemiBold)
        ├── TextTypes.kt      — 5 ролей текста + TextScaleStep + ScText + scaledTypography
        ├── Theme.kt          — ScTheme: lightColorScheme + LocalRippleConfiguration (рипл выкл.)
        ├── Shape.kt          — M3 shapes
        ├── ScDimens.kt       — ВСЕ отступы приложения
        ├── ScElevation.kt    — ScElevationRaised/Pressed, ScCard, textFieldColors
        ├── ScPress.kt        — ScPressSurface/ScPressLabel, scPressArea, ChipShape
        └── GradientBackground.kt — ScBackground (вертикальный градиент)
```

**Правило:** экран = один файл в `screens/`; компонент — в `components/`;
токены (отступы/цвета/текст/тени) — в `theme/`. Никаких «магических» чисел в экранах.

## Дизайн-система

### Цвет — только серый + белый акцент

Палитра монохромная (R=G=B), светлая тема **единственная** (тёмной нет и не будет).

| Токен | Значение |
|---|---|
| `md_theme_light_background` / градиент | `#DCDCDC` середина |
| `md_theme_light_surface` (карточки, чипы, кнопки, диалоги) | **`#E9E9E9`** |
| `onSurface` | `#1F1F1F` |
| `outline` | `#8E8E8E` |
| `outlineVariant` | `#CFCFCF` |
| `ScGradientTopLight` / `BottomLight` | `#EDEDED` → `#A3A3A3` |
| `ScInputBackground` (поля ввода) | **`#FFFFFF`**, без рамки |
| **`ScPressedPeach`** (единственный акцент, белый) | **`#FFFFFF`** |
| `ScPressedContainer` | синоним `ScPressedPeach` — заливка нажатой/выбранной поверхности |
| **`ScFabContainer`** (круглая кнопка «Сброс», карандаш) | **`#B57A63`** — единственное цветное пятно в приложении |

`ScPressedPeach` / `ScPressedContainer` (`#FFFFFF`) используется:
1. заливка карточки/кнопки/чипа, пока она нажата;
2. фон выбранной кнопки `OptionButton` («−15 / Норм / +15»);
3. фон выбранного чипа категории.

Цвет менялся с терракоты `#E7C3AF`: ripple убран, и «нажатие = белая
поверхность» оказалось единым и хорошо читаемым языком (см. «Нажатие»).
Название `ScPressedPeach` — историческое, не переименовывали.

`ScFabContainer` (`#B57A63`) — приглушённый кирпич: им же тонирован
карандаш  в строке изменённого ингредиента (`Icons.Filled.Edit`).

### Нажатие (press feedback) — БЕЗ ripple, один язык на всё

Ripple в приложении выключен глобально (`LocalRippleConfiguration provides ScRipple`,
где `ScRipple = null`; плюс `LocalRippleThemeConfiguration` — opacity-фокус).
Вместо ripple есть **два** механизма нажатия:

- **`ScCard`** (карточки, `ScListItem`) — `collectIsPressedAsState()` → тень
  `ScElevationRaised → ScElevationPressed`, фон `surface → ScPressedContainer`,
  `clickable(indication = null)`.
- **`ScPressSurface`** (`ScPress.kt`) — для всего нажимаемого, что не карточка:
  чипы категорий, кнопки в «Опциях», FAB, кнопки в диалогах, чекбокс.
  Параметры: `selected`, `enabled`, `containerColor` (дефолт `surface`),
  `shape` (дефолт `ChipShape = RoundedCornerShape(8.dp)`), `contentPadding`.
  Если `selected` или нажато — фон `ScPressedContainer`, тень проседает.
  `enabled = false` — не реагирует и не проседает.
  С `selected = checked` используется и для чекбокса.
- **`scPressArea(onClick)`** (модификатор) — увеличивает область нажатия у
  _текста_ внутри уже существующей карточки (имя ингредиента, граммовка).

> У чипов категорий **больше нет `FilterChip`** — чипы сделаны на `ScPressSurface`.
> То же у кнопок «Опции» и у диалоговых кнопок (раньше был `ElevatedButton`/`TextButton`).

**Диалоги** — не M3 `AlertDialog`, а свой `ScDialog`: `Dialog(...)` (из
`androidx.compose.ui.window`) + `ScCard` с `CardRadius` и той же тенью;
кнопки — `ScPressSurface` full-width, **вертикально** (пересчёт → отмена).
Текст диалога: заголовок `ScText.screenTitle`, тело и кнопки —
`ScText.itemTitle` SemiBold, цвет кнопок `onSurface` (чёрный).
Токены: `DialogButtonPaddingH/V`, `DialogButtonGap`.

### Текст — 5 ролей (`TextTypes.kt`)

Порядок по убыванию: **Название → Название экрана → Название предмета →
Подпись предмета → Служебный мелкий**

| Enum | Русское имя | Base | Weight |
|---|---|---|---|
| `Heading` | Название | **35** | SemiBold |
| `ScreenTitle` | Название экрана | **28** | **Bold** |
| `ItemTitle` | Название предмета | **24** | **Bold** |
| `ItemSubtitle` | Подпись предмета | **21** | SemiBold |
| `Caption` | Служебный мелкий | **16** | SemiBold |

`TextScaleStep` (переключатель «−15 / Норм / +15»):
`Small(0.85f, "−15")`, `Default(1.0f, "Норм")`, `Large(1.15f, "+15")`.
`AppTextStyles` округляет до целых sp (`roundedSp()`).

| Роль | −15 | Норм | +15 |
|---|---|---|---|
| Название | 30 | 35 | 40 |
| Название экрана | 24 | 28 | 32 |
| Название предмета | 20 | 24 | 28 |
| Подпись предмета | 18 | 21 | 24 |
| Служебный мелкий | 14 | 16 | 18 |

В коде: `ScText.heading / screenTitle / itemTitle / itemSubtitle / caption`.
`scaledTypography()` мапит слоты M3 (headlineSmall→ScreenTitle, titleMedium→Heading,
bodyMedium/labelLarge→ItemSubtitle, labelMedium/labelSmall→Caption) — чтобы кнопки/поля/чипы
менялись вместе с размером.

### Отступы — `ScDimens`

| Токен | Значение |
|---|---|
| `ScreenPadding` | 8.dp |
| `TopGap` | 6.dp |
| `SectionGap` | 6.dp |
| `ItemGap` | 8.dp |
| `CardPaddingH` / `CardPaddingV` | 16 / 14 dp |
| `CardRadius` | 8.dp |
| `ChipRadius` / `ChipShape` | 8.dp — одна форма на все «нажимаемые» поверхности |
| `ChipPaddingH/V` | 5 / 6 dp |
| `ButtonPaddingH/V` | 16 / 10 dp |
| `DialogButtonPaddingH/V` | 24 / 16 dp |
| `DialogButtonGap` | 8.dp |
| `InputFieldRadius` | 8.dp — скругление поля поиска / ввода |
| `EmptyStateTop` | 20.dp |
| `ListEndGap` | 10.dp |
| `DrawerHeaderGap` | 36.dp — зазор между шапкой drawer и первым пунктом |

Токены экрана «Рецепт»:

| Токен | Значение |
|---|---|
| `DetailIconSize` | 22.dp — карандаш и чекбокс |
| `CheckTickStroke` | 4.dp — толщина штриха нарисованной галочки |
| `CheckBoxPadding` | 2.dp — внутренний паддинг чекбокса |
| `IngredientNameMaxWidth` | 180.dp — предел ширины названия |
| `IngredientNameMaxLines` | 3 — до трёх строк, дальше `…` |
| `IngredientDividerThickness` | 3.dp |
| `IngredientDividerDash` / `Gap` | 4 / 8 dp — пунктир разделителя |
| `IngredientDividerStart` / `End` | 55 / 0 dp — отступы линии от краёв (от паддинга карточки) |
| `AmountTapPaddingH/V` | 8 / 4 dp — область нажатия на граммовку |
| `FabPadding` / `FabIconSize` | 16 / 28 dp — круглая кнопка «Сброс» |
| `FabScrollGap` | 96.dp — доп. скролл внизу, чтобы FAB не закрывал строки |
| `TopBarIconSize` / `TopBarTouchSize` / `TopBarActionGap` | 22 / 48 / 12 dp — иконки действий в шапке (глиф 22 dp в тач-цели 48 dp) |

Токены экрана «Старт»:

| Токен | Значение |
|---|---|
| `StartCardPadding` | 12.dp — зазор карточки до краёв экрана |
| `StartLogoSize` / `StartLogoTop` | 190 / 56 dp — логотип и воздух над ним |
| `StartButtonGap` / `StartButtonPaddingV` | 10 / 16 dp — кнопки |
| `StartFooterGap` / `StartFooterPadding` / `StartFooterBottom` | 12 / 4 / 4 dp — подпись «ANVstudio.SmallyCook» внизу карточки |

### Тени — `ScElevation.kt`

- `ScElevationRaised = 16.dp` (прошло 8 → 16)
- `ScElevationPressed = 6.dp` (3 → 6)

Тени — платформенный `Modifier.shadow` через `ScShadow(elevation, shape)`;
отклонённый эксперимент с `dropShadow`/`innerShadow` (см. «История откатов»).

### Компоненты

- **`ScCard(modifier, onClick, containerColor)`** — `shadow` + `clip(RoundedCornerShape(CardRadius))` + `background(surface или containerColor)`; при нажатии — тень 3 → 6 dp и белая заливка.
- **`ScListItem(title, subtitle, trailing, onClick, containerColor)`** — `ScCard` + `Row`.
- **`ScTopAppBar(title, onMenuClick, onBackClick, note, actions)`** — raised, скругление снизу 20 dp; `onBackClick` заменяет гамбургер на стрелку (`AutoMirrored.Filled.ArrowBack`); `note` — слово в скобках right после названия на той же базовой линии (`alignByBaseline()`), например «(пересчитан)». Заголовок — **одна строка**, при нехватке ширины обрезается многоточием (`weight(1f, fill = false)`), чтобы не выдавить `actions`.
- **`ScTopBarAction(icon, contentDescription, onClick)`** — иконка-действие справа в шапке: голая иконка без подложки/тени/рипла (`Box` 48 dp с `clickable(indication = null)`, внутри `Icon` размером `TopBarIconSize` 22 dp), между иконками — `TopBarActionGap`.
- **`ScPressSurface(modifier, shape, selected, enabled, containerColor, role, contentPadding, onClick, content)`** и **`ScPressLabel(text)`** — см. «Нажатие». Чипы, кнопки, FAB, диалоговые кнопки, чекбокс.
- **`scPressArea(onClick)`** — модификатор для текста внутри карточки (имя ингредиента, граммовка).
- **`textFieldColors()`** — поля: `ScInputBackground`, рамка прозрачная во всех состояниях.
- **`ScBackground`** — вертикальный градиент, оборачивает контент `NavDisplay`.

### Drawer — свой, не M3 (`ScDrawer.kt`)

- `ModalNavigationDrawer` **не используется** (у него встроенный свайп и свой спек 256 ms, который нельзя переопределить). Вместо него: `Box` → `content()` → скрим (`Box` с `background(Black, alpha=0.32*progress)` + `clickable`) → `ModalDrawerSheet` с `graphicsLayer { translationX = -(1 - progress) * size.width }`.
- `progress` = `animateFloatAsState(..., tween(300, FastOutSlowInEasing))` — **открытие и закрытие 300 ms**.
- `BackHandler(enabled = isOpen)` — «назад» закрывает меню.
- Ширина листа — `fillMaxWidth(0.66f)` (не больше 2/3 экрана).
- `Modifier.statusBarsPadding()` на листе — **важно**: без него скругление `topEnd` уходит под статус-бар.
- Форма: `RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)`.
- Фон: `drawerContainerColor = Color.Transparent` + `clip(shape)` + `background(Brush.verticalGradient(TopLight..BottomLight))` — градиент как на экранах.
- Шапка внутри листа: `Row(fillMaxWidth, CenterVertically, padding start/end = ScreenPadding, top = CardPaddingV, bottom = SectionGap)`:
  - `Text("     Меню", style = ScText.heading)` — слева (с ведущими пробелами, чтобы отступить от края);
  - `Spacer(Modifier.weight(1f))`;
  - `Image(painterResource(R.drawable.sclogo), Modifier.size(LogoSize))` — справа.
  - **`LogoSize = 80.dp`** (константа в конце файла).
- Пункты меню — `ScListItem` (title = label, **`subtitle = null`** — подписи скрыты; высота карточки та же, заголовок центрирован), **без подсветки выбранного** (просто кнопки; нажатие = просадка тени + белая заливка).
- `Column` с пунктами имеет `padding(top = ScDimens.DrawerHeaderGap)` — воздух между шапкой и списком.
- `ScDrawerEntries`: «Старт», «База рецептов», «Новый рецепт» (`under = RecipeBaseKey`), «Опции». Поле `hint` в `DrawerEntry` есть, но не показывается — вернуть подписи = `subtitle = entry.hint`.
- **`DrawerEntry(key, label, hint, under: NavKey? = null)`** — `under` — экран, который кладётся под запись. Разделы (`under = null`) — `backStack.clear(); add(key)`; «Новый рецепт» — `clear(); add(RecipeBaseKey); add(RecipeEditorKey)` — «назад» ведёт на базу.
- В самом низу листа — подпись `ANVstudio.SmallyCook` (`ScText.caption` с `lineHeight = fontSize`, `onSurfaceVariant`, по центру, `BottomCenter` в `Box(fillMaxSize)`, `StartFooterPadding`).
  Внимание: `ModalDrawerSheet` кладёт content в `Column` без `fillMaxHeight` — `weight(1f)`/`fillMaxHeight`/высота от `screenHeightDp` не работают (спейсер схлопывается, подпись 0×0 или на ~40 dp выше низа), поэтому подпись прибита `Alignment.BottomCenter`.

### Навигация (`App.kt` + `screens/Destination.kt`)

- `rememberNavBackStack(StartKey)` — стартовый экран «Старт»; `NavDisplay(...)` с `entryProvider`:
  - `StartKey` → `StartDestination(lastRecipeTitle, onRecipeBaseClick, onRecipeClick, onOptionsClick)`:
    «База рецептов» → `RecipeBaseKey`; **средняя кнопка → последний открытый рецепт**
    (`RecipeDetailKey(lastRecipeId)`, id в DataStore, см. `lastRecipeId`), на кнопке — название
    рецепта или «Рецепт не выбран» (тогда кнопка disabled); «Опции» → `OptionsKey`;
    `backStack.clear()` — разделы «равны»;
  - `RecipeBaseKey` → `RecipeBaseDestination(recipes, onMenuClick, onRecipeClick, onAddRecipeClick)` — «+» в шапке: `backStack.add(RecipeEditorKey)`
  - `RecipeEditorKey` → `RecipeEditorDestination(onBackClick)` (пустой экран «Новый рецепт»)
  - `RecipeDetailKey(recipeId: String)` → `RecipeDetailDestination(recipe, onBackClick)`
    (рецепт ищется как `recipes.firstOrNull { it.id == key.recipeId }`,
    ненайден → `RecipeNotFoundScreen`)
  - `OptionsKey` → `OptionsDestination(...)`
- Переход в рецепт: `backStack.add(RecipeDetailKey(recipe.id))`, назад — `removeLastOrNull()`.
- Переход из меню: `backStack.clear(); entry.under?.let { add(it) }; add(entry.key)` — разделы «равны», а «Новый рецепт» однаётся поверх базы.
- `Recipe.id` = название рецепта (колонки id в CSV нет).

### Настройки (`SettingsRepository.kt`)

- `preferencesDataStore(name = "sc_settings")` на `Context`.
- `textScale: Flow<TextScaleStep>` — по имени enum, неизвестное → `Default`.
- **`exportUri: Flow<String?>`** — URI документа, в который последний раз выгружали (тихая перезапись). `setExportUri(uri?)`.
- **`lastExportAt: Flow<Long>`** — время последнего успешного экспорта (0 = никогда). `setLastExportAt(millis)`.
- **`lastRecipeId: Flow<String?>`** — id (название) последнего открытого рецепта. `setLastRecipeId(id?)`.
  Пишется при открытии рецепта из базы (`onRecipeClick` в `App.kt`), чистится при удалении рецепта;
  переживает перезапуск (DataStore).
- В `App.kt` всё читается `collectAsState(initial = …)` — DataStore единственный источник правды.

## База рецептов (CSV, наружный файл)

### Формат `sc_base.csv`

Шапка: `Название рецепта,Категория,Ингредиент,Граммовка,Единица измерения,Описание рецепта`

- **одна строка = один ингредиент**; поля рецепта (название/категория/описание)
  пишутся **один раз** — в строке первого ингредиента, остальные строки этих колонок
  пустые (`fill-down`). На чтении `decode` наследует значение сверху.
- Разделитель — запятая, RFC 4180 (кавычки для `,` `"` переводов строк), **BOM**,
  переводы строк `\r\n` (Excel-friendly).
- `RecipeCategories`: Завтраки, Первое, Второе, Салаты и закуски, ВДХ, Прочее
  (+ `AllCategories = "Все"` — первый чип = без фильтра).
- `RecipeUnits`: г, кг, мл, л, шт.

Код: `data/RecipeCsv.kt` (`encode/decode`, `FormatException` с русским текстом),
`data/RecipeMerge.kt` (`mergeRecipes` → `MergeResult(recipes, added, changed, unchanged)`).

### Хранение и импорт/экспорт

- Файл базы: `filesDir/sc_base/sc_base.csv`. При отсутствии — копия `assets/sc_base.csv`.
- `RecipeRepository`: `recipes: StateFlow<List<Recipe>>`, `load()`, `export(): String`,
  `import(csv): Result<MergeResult>`.
- **Импорт = слияние, НЕ замена**: новые добавляются, изменённые обновляются (побеждает
  файл), рецепты, которых нет в файле — **остаются**. Удалить через импорт нельзя.
- Формат строгий: любая ошибка в строке → файл не применяется, сообщение
  «Ошибка файла: Строка N: …».
- **Экспорт** — `App.kt`: `exportLauncher` (`PersistableCreateDocument`, свой контракт
  с `FLAG_GRANT_PERSISTABLE_URI_PERMISSION`), имя по умолчанию `sc_base.csv`.
  После успеха URI и время сохраняются; следующие нажатия пишут **молча** в тот же
  файл. Если файл удалён/права отозваны — `exportUri` сбрасывается, показывается пикер.
- **Импорт** — `ActivityResultContracts.OpenDocument` с `arrayOf("text/csv", "*/*")`.
- **Грабли (важно)**: если пользователь выбирает Google Диск, Drive создаёт
  **Google-документ** (синяя иконка), а не файл; запись CSV в него не работает
  («Предварительный просмотр недоступен»). Делали на это запреты через
  `isCsvDocument` — их **откатили по просьбе пользователя** (см. «История откатов»).
  Сейчас ограничений нет: пишем куда выбрали. Для настоящего CSV — сохранять в
  «Мои файлы» / внутреннюю память.
- Сообщения в «Опциях»: `База выгружена` / `База загружена, новых: N, изменённых: M`
  / `База не изменилась: N рецептов` (снекбар, свой `ScSnackbar` на `ScCard`).
  Компонент `DatabaseStatus(id: Long, message: String)` — id растёт, чтобы одинаковый
  текст показывался каждый раз.
- Подпись под кнопками: `Посл. сохр.: dd.MM.yyyy HH:mm` (`ScText.itemSubtitle`).

## Экраны

### «Старт» (`StartScreen.kt`)
- Стартовый экран приложения; **без шапки и дровера**, на градиенте.
- Одна большая `ScCard` на весь экран (вокруг — `StartCardPadding` градиента;
  `statusBarsPadding()` + `navigationBarsPadding()` снаружи карточки).
- Сверху карточка логотипа (`ScCard` размером `StartLogoSize` = 228 dp; логотип
  `sclogosolid` заливает её полностью и обрезан тем же радиусом, `ContentScale.Crop`),
  над ней `StartLogoTop` = 48 dp, под ней `StartButtonsTop` = 104 dp;
- три `ScPressSurface`-кнопки шириной `StartButtonMaxWidth` = 280 dp по центру:
  «База рецептов», «Рецепт», «Опции», текст `ScText.itemTitle` (как название рецепта в выдаче);
- в самом низу — подпись `ANVstudio.SmallyCook` (`ScText.caption`, `onSurfaceVariant`),
  почти вплотную к нижнему краю карточки (фикс. `StartFooterBottom` — иначе её выдавливает
  за карточку).
- **Средняя кнопка — последний открытый рецепт** (`lastRecipeId` из DataStore):
  её подпись — название рецепта (`ScText.itemTitle`, `maxLines = StartRecipeLabelMaxLines` = 2,
  дальше `…`); если рецепт не выбран/пропал — подпись «Рецепт не выбран», кнопка `enabled = false`
  (серая, не нажимается; отдельной карточки-сообщения нет). «База рецептов» → `RecipeBaseKey`,
  «Опции» → `OptionsKey`; `backStack.clear()` — разделы «равны».

### «База рецептов» (`RecipeBaseScreen.kt`)
- `ScTopAppBar("База рецептов", onMenuClick, actions = { Spacer(width(TopBarActionGap)); ScTopBarAction(Icons.Filled.Add, "Новый рецепт", onAddRecipeClick) })` — «+» в шапке открывает «Редактор».
- `OutlinedTextField` поиск (placeholder «Поиск по названию или категории»),
  `textFieldColors()`, `shape = RoundedCornerShape(ScDimens.InputFieldRadius)`, `textStyle = ScText.itemTitle`.
- Ряд чипов категорий — **`ScPressSurface` + `ScPressLabel`** (не `FilterChip`); первый чип — `Все`.
- `LazyColumn` из `ScListItem` (title = рецепт, subtitle = категория;
  `trailing` не показываем — счётчик ингредиентов убрали по просьбе), `onClick` → открывает экран рецепта.
- Фильтрация по тексту и категории; пустое состояние — «Ничего не найдено».

### «Опции» (`OptionsScreen.kt`)
- `ScTopAppBar("Опции", onMenuClick)`.
- Карточка «Размер текста» (`CardHeading` = `ScText.screenTitle`) + три `OptionButton`
  («−15 / Норм / +15`) — `ScPressSurface` с `selected`.
- Карточка «База рецептов»: две кнопки «Выгрузить базу» / «Загрузить базу»
  (тоже `ScPressSurface`), ниже — `Посл. сохр.: …` когда есть.
- `databaseStatus: DatabaseStatus?` — снекбар (`ScSnackbar` на `ScCard`), ключ `id`.

### «Рецепт» (`RecipeDetailScreen.kt`)
- `ScTopAppBar(title = recipe.title, onBackClick, note = if (state.isScaled) "пересчитан")`.
- **Справа в шапке — три `ScTopBarAction`** (после `TopBarGap()`; порядок слева направо):
  **Удалить рецепт** (`Icons.Filled.Delete`) → **двойное подтверждение**: «Удалить рецепт?»
  (`Удалить` ‒ «Отмена») → «Точно удалить?» (`Точно удалить` ‒ «Отмена») →
  `RecipeRepository.delete(recipe.id)` + `backStack.removeLastOrNull()`; состояние —
  `DeleteStep { None, First, Second }`;
  **Редактировать рецепт** (`Icons.Filled.Edit`) → `onEditClick` (заглушка; вход в «Редактор»
  из шапки рецепта ещё не подключён); **Поделиться рецептом** (`Icons.Filled.Share`) → `onShareClick` (заглушка).
  Удаление пишет файл базы сразу и необратимо.
- Список ингредиентов — **одна `ScCard`**, строки `IngredientRow` разделены
  пунктирным `IngredientDivider` (нарисован в `drawBehind`, штрихи
  `IngredientDividerDash`/`Gap`, отступы `Start`/`End`, без фейда).
- Строка ингредиента (по центру высоты): `CheckBoxButton` → имя (`maxLines = 3`,
  `maxWidth = IngredientNameMaxWidth`, тап → `NameDialog` с полным названием) →
  карандаш `Icons.Filled.Edit` цвета `ScFabContainer` (если его правили) →
  `Spacer(weight 1f)` → граммовка (`scPressArea` → `AmountDialog`).
- Чекбокс — `ScPressSurface` с `selected = checked`; галочка нарисована вручную
  (`Canvas` + `Path` + `Stroke(CheckTickStroke)`, _не_ `Icons.Filled.Check`).
  Отмеченный ингредиент зачёркивается `TextDecoration.LineThrough`.
- **Пересчёт** (`RecipeScaler.kt`): тап по граммовке → `AmountDialog`
  («Сейчас в рецепте: …», поле ввода; при фокусе поле чистится) →
  `scaleFactorFor(amount, newAmount)` → масштабируется **весь рецепт**
  (`RecipeState.scale`, `editedIndex`), все значения → `roundToOneDecimal`.
  «шт» округляются до целых, дробные — одна цифра после запятой.
  Ввод в поле: `filterAmountInput` — ≤ 4 цифр, ≤ 1 знак после запятой, знак не принимается.
- `RecipeState` живёт в back-stack-записи (не сохраняется — выходишь из рецепта,
  всё сброшено). `hasChanges` / `isScaled`.
- **«Сброс»** — круглая `ResetFab` (FAB в `Scaffold.floatingActionButton`, `CircleShape`,
  `ScFabContainer`), появляется только при `hasChanges`; нажатие → диалог с подтверждением.
- Описание — последняя карточка под списком, `ScText.itemTitle` SemiBold.
- Диалоги — свой `ScDialog` (см. «Нажатие»); `DialogText`, `DialogButtons`
  (вертикально), `NameDialog` — без кнопок, тап снаружи закрывает.
- `RecipeNotFoundScreen` — когда рецепта по ключу уже нет в базе.

### «Редактор» (`RecipeEditorScreen.kt`)
- **Полная форма** нового рецепта: название, категория чипами, список ингредиентов, описание.
- Вход: меню «Новый рецепт» (`DrawerEntry(RecipeEditorKey, under = RecipeBaseKey)` — стек `[База, Редактор]`,
  назад → база) и «+» в шапке базы (`backStack.add(RecipeEditorKey)`).
- Состояние — `RecipeDraft` / `IngredientDraft` (`ui/model/RecipeDraft.kt`): сырые строки.
  `toRecipe()` — строгая проверка: название, категория, описание и **каждая** строка
  ингредиента (имя + положительная граммовка). `canSave`, `isPristine`.
- Поля — как на базе: `OutlinedTextField(textFieldColors())` без карточки, с `padding(ScreenPadding)`;
  `textFieldColors()`, `ScKeyboardOptions` (без орфографии — см. ниже).
- Категория — **самостоятельный** ряд чипов (`Row.horizontalScroll.padding(ScreenPadding)`), как на базе;
  повторный тап снимает выбор.
- Ингредиенты — одна `ScCard`, строки `EditorIngredientRow`: имя (`maxLines = IngredientNameMaxLines` —
  растёт до 3 строк), граммовка (`filterAmountInput`, `EditorAmountFieldWidth` = 144 dp),
  `UnitField` (белое окно, `textStyle = ScText.itemSubtitle`, высота `EditorFieldHeight` = 56 dp,
  по тапу — диалог-кнопки выбора единицы), крестик `RemoveButton`; внизу — `ScPressSurface`
  «Добавить ингредиент» больше нет — теперь **FAB `AddIngredientFab`** (круглая, `ScFabContainer`,
  `Icons.Filled.Add`) над `SaveFab` (галочка): `Column` в `Scaffold.floatingActionButton`
  с `navigationBarsPadding()` (как «Сброс» на «Рецепте»).
- Описание — `ScCard` + `BasicTextField(value: TextFieldValue)` (не `OutlinedTextField`: нужен
  `onTextLayout` → `TextLayoutResult` для прямоугольника курсора); `decorationBox` — белое окно
  `ScInputBackground` + `InputFieldRadius` + `FieldInnerPaddingH/V`; плейсхолдер, пока пусто.
- **Курсор**: `Modifier.scBringCursorIntoView(layout, selection, bottomInset)` (`components/ScAutoScroll.kt`) —
  считает `layout.getCursorRect(offset)`, расширяет на `ScCursorGap` и `imeBottom`, отдаёт в
  `BringIntoViewRequester`. Своей арифметики прокрутки больше **нет** (была, но спорила с Compose).
- **Клавиатура**: `Scaffold.contentWindowInsets = WindowInsets.ime`; `rememberImeVisible()`
  (Compose-состояние `WindowInsets.isImeVisible` — не ViewCompat-листener!); `rememberImeBottomPx()`;
  `ImplicitBlurOnImeHide(imeVisible) { focusManager.clearFocus() }` — когда клавиатура ушла,
  фокус снимается, и экран свободно листается вверх вручную.
- **«Сохранить»** — всегда активна: если `draft.canSave` → `ScEditorDialog` «Сохранить рецепт?»
  → `draft.toRecipe()?.let(onSave)`; иначе `ScEditorDialog` «Не все поля заполнены».
- «Отмена» — стрелка назад в шапке; при непустой форме — диалог «Отменить изменения?».
- Сохранение ([App.kt](App.kt)): `recipesRepository.add(recipe)` → `backStack.removeLastOrNull()` → база.
- Список — один `Column(verticalScroll)`, блоки на градиенте, `Spacer(FabScrollGap)` внизу под FAB.
- Токены `Editor*` в `ScDimens` (бар, высоты, зазоры и т.д.).

### Текст полей — без проверки орфографии, `ScKeyboardOptions` (`ScElevation.kt`)
- `val ScKeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)` — **на каждом поле ввода**
  (база/поиск, AmountDialog, а также все поля редактора: `copy(keyboardType = KeyboardType.Decimal)` у граммовки).
- В Compose **нет API** для системного spell-check (проверено по исходникам `ui`/`foundation`/`material3`),
  поэтому подчёркивание отключается только в системе: Настройки → Список клавиатур → Проверка орфографии.

### «База рецептов» — «+» в шапке
- В `ScTopAppBar` базы: `actions = { Spacer(width(TopBarActionGap)); ScTopBarAction(Icons.Filled.Add, "Новый рецепт", onAddRecipeClick) }` —
  та же иконка без подложки и тот же зазор, что у действий в шапке «Рецепта».
## Тесты / сборка / CI

- `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest` — **43 юнит-теста**, зелёные:
  `RecipeCsvTest`, `RecipeMergeTest`, `RecipeScalerTest`, `ScBaseAssetTest` (+ `ExampleUnitTest`).
- GitHub Actions: `.github/workflows/build.yml` — JDK 25, `android-actions/setup-android@v3` ставит `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools`; затем `assembleDebug` + `testDebugUnitTest`.
- Репозиторий: `https://github.com/Dutyplumber/SK.git`, ветка `main`, **публичный**. Правило защиты ветки создано, но владелец его обходит (push напрямую работает).

## Состояние git (на момент паузы)

- **Последний коммит:** `d0972e9` «Recipe editor: full form, draft model, save FAB, cursor-following description field» — 12 файлов, +936/−19, **запушен**.
- Предыдущие: `1b199a6` (контекст), `1567f8e` (Sc-rename), `d044c2f`, `07a2f93`, `baf3490`.
- **Sk → Sc отработан полностью**: пакет `com.sk.app` → `com.sc.app`, файлы `SkDimens/SkElevation/SkPress/SkDrawer/SkListItem/SkTopAppBar` → `Sc*`, `SkBaseAssetTest` → `ScBaseAssetTest`. В новых файлах — только `Sc`.
- **Новая иконка лаунчера**: `res/mipmap-*/scicon*.webp` (+ `scicon_foreground.webp`, `mipmap-anydpi-v26/scicon.xml`/`scicon_round.xml`), старые `ic_launcher*` удалены; в манифесте `@mipmap/scicon` / `@mipmap/scicon_round`. `app/src/main/scicon-playstore.png` — исходник для Play.
- **Имя проекта**: `settings.gradle.kts` `rootProject.name = "sc"` и `.idea/.name` = `sc` (было `SCtest`); модуль в IDE — `sc.app`.
- В Android Studio файлы могут быть помечены красным/коричневым — это «изменён», а не ошибка.
- Неиспользуемый `res/drawable/sclogosolid.jpg` — для стартового экрана; сейчас он задействован на «Старте», не удалять.
- Папка `incoming/` (исходники логотипов) лежит в корне и не отслеживается git — если не нужна, удалить/добавить в `.gitignore`.
- `local.properties` в `.gitignore`; в git его нет (не пушить).

## История откатов (чтобы не наступить дважды)

- **`dropShadow` / `innerShadow`** ("анти-элевация" поля поиска, своя тень вместо платформенной) — не понравилось, откатили. Тени — только платформенный `Modifier.shadow`.
- **Запреты на выбор места выгрузки** (`isCsvDocument`, `ExportTarget` с `CloudDocumentAuthorities`) — пользователь: «надо сохранять куда угодно», убрано. Сейчас пишем без проверок, тихая перезапись работает всегда.
- **Дата в имени файла выгрузки** (`sc_base_2026-12-25_09-41.csv`) — откатили: имя снова простое `sc_base.csv`.
- **Белый рипл** на чипах и кнопках — откатили: при удержании рипл вымывал текст в серый. Ripple выключен полностью (`ScRipple = null`).
- **Карточка на каждый ингредиент** — пробовали, откатили: список снова в одной карточке.
- **Отдельные чипы `FilterChip` / кнопки `ElevatedButton`** — заменены на `ScPressSurface`.
- **Хрупкие тесты ассета** — не зашивать число ингредиентов в тест (ассет меняется по просьбе пользователя).

## Известные незаконченные вещи / идеи

- **Удаление рецепта** — через импорт нельзя (слияние не удаляет). Теперь есть иконка удаления в шапке рецепта (с подтверждением, пишет файл).
- **Стартовый экран** с `sclogosolid.jpg` — сделан (`StartScreen.kt`), см. «Старт».
- **Иконки** — `Menu`, `Edit`, `Refresh`, `ArrowBack`, `Delete`, `Share`, `Add` из `material-icons-core`; галочка своя (Canvas). `Icons.Filled.Add` проверена — в `material-icons-core` есть, зависимость не нужна.
- **Экран «Редактор»** — пустой (`RecipeEditorScreen.kt`), дальше — форма нового рецепта.
- `LogoSize` в dp — логотип **не** масштабируется вместе с размером текста.
- Drawer: свайпа нет (сознательно), закрытие — по Back/скрим-тап.
- Выгрузка на Google Диск создаёт Google-документ, не CSV — поведение Drive, не наше.
- `sc_base.csv` в ассете — демо-данные для ручной проверки экрана рецепта:
  длинные названия молока/яйца/муки (3 строки), описание ×10, «шт» у длинных.
  После изменения ассета для проверки ставить с `adb shell pm clear com.sc.app`.

## Процесс работы (как мы делали)

- **Устройство пользователя — только SM-N770F (Wi-Fi)**, подключено по ADB
  по TLS-сериалу `adb-RF8NB1H33FV-HrRxdX._adb-tls-connect._tcp` (IP 192.168.50.231).
  Планшет SM-X626B (`R52Y40105MP`) — **не трогать** (просьба пользователя).
- Скриншоты: `adb shell screencap -p /sdcard/x.png` + `adb pull` — складывать
  в `.artifacts/.../scratch/`, затем `read_file` (картинка читается).
- UI проверяли через `ui_state` (дерево) — сверять bounds/тексты.
- Правки — через `write_file` / `replace_file_content` / `multi_replace_file_content`; **кириллицу не заменять через PowerShell**.
- Сборка: `gradle_build(:app:testDebugUnitTest :app:assembleDebug)`; деплой:
  `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- **Всегда сверять, что установлена свежая сборка**: сравнить дату APK и
  `adb shell dumpsys package com.sc.app | grep lastUpdateTime`. Был случай:
  жалоба «не работает», а на устройстве стояла старая сборка.
- Планирование: использовать `update_progress_ui` (фазы/шаги) для крупных задач;
  `set_plan_state` — только когда пользователь сам перешёл в /plan.
- Логотип: `res/drawable/sclogo.png` (имя ресурса — только `a-z0-9_`).

## Команды на день

```powershell
# Устройство пользователя — N770F по Wi-Fi ADB (TLS-серийник)
$d = "adb-RF8NB1H33FV-HrRxdX._adb-tls-connect._tcp"
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d install -r app\build\outputs\apk\debug\app-debug.apk
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell am force-stop com.sc.app; am start -n com.sc.app/.MainActivity

# подтянуть новую ассет-базу (только если менялся assets/sc_base.csv)
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell pm clear com.sc.app

# проверка, что поставилось именно свежее
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell dumpsys package com.sc.app | Select-String lastUpdateTime
Get-ChildItem app\build\outputs\apk\debug\app-debug.apk | Select-Object LastWriteTime
```

`javap` в этой установке лежит в `D:\AndroidStudio\jbr\bin\javap.exe`
(по умолчанию НЕ в `Program Files`); исходники material3 — в
`~/.gradle/caches/modules-2/files-2.1/androidx.compose.material3/material3-android/1.5.0/*-sources.jar`.
Это сильно помогает, когда API вроде существует, но помечен deprecated.

