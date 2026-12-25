# SK — «Смоля кухня»: конспект проекта

Файл для продолжения работы в новом чате. Прочитай его целиком перед тем, как
что-то менять.

## Предпочтения пользователя (читать в первую очередь)

- Общается **по-русски**, короткими фразами; часто скидывает скриншоты — их
  нужно смотреть и сверять с `ui_state` (bounds, тексты).
- Дизайн: **мягкий, молочный, приглушённый**. Только серый монохром + **белый**
  акцент (`SkPressedPeach` = `#FFFFFF`). Одно цветное пятно — кирпичный FAB
  (`SkFabContainer = #B57A63`).
- Всё «raised» — карточки, кнопки, чипы, шапка, меню: через `SkElevationRaised`.
- Отступы только из `SkDimens`, текст только `SkText.*`, тени только
  `SkElevationRaised/Pressed`. Никаких магических чисел в экранах.
- **Ripple'а в приложении нет.** Нажатие = поверхность проваливается (тень
  `16 → 6 dp`) и **заливается белым**. Одинаково у карточек и `SkPressSurface`.
- **Диалоги — свои** (`SkDialog`), не M3 `AlertDialog`.
- Предпочитает **простой, прямой ответ** с пояснением «почему» — но без воды.
- **Не напоминать** про branch protection / защиту ветки — это осознанно
  оставляем как есть.
- **Кириллицу править только через файловые инструменты** (`write_file`,
  `replace_file_content`, `multi_replace_file_content`); PowerShell-замены
  ломали кодировку.
- Имена ресурсов в `res/` — только `a-z`, `0-9`, `_` (заглавные запрещены).
- **После правок проверять, что свежий APK реально установлен**: однажды
  полчаса искали «баг», а на обоих устройствах стояла старая сборка.
  `adb shell dumpsys package com.sk.app | grep lastUpdateTime` против даты
  `app/build/outputs/apk/debug/app-debug.apk`.
- Ассет `sk_base.csv` правится часто (демо-данные для проверки UI); при смене
  ассета на устройстве нужен `adb shell pm clear com.sk.app` — иначе файл
  в `filesDir` останется старым.

## Что это за приложение

Android-приложение-справочник рецептов. Три экрана: **База рецептов** (список,
поиск, категории), **Рецепт** (детальный экран: пересчёт граммовок, чекбоксы,
сброс) и **Опции** (размер текста, выгрузка/загрузка базы).
Название приложения и бренд — «Смоля кухня» (в шапке меню слово «Меню» и логотип).

**Наружная база данных** — CSV `sk_base.csv` в `filesDir/sk_base/`; при первом
запуске копируется из `assets/sk_base.csv` (шапка + один демо-рецепт «Блины»).
Выгрузка/загрузка — через системный файлпикер.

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
│   ├── SettingsRepository.kt — DataStore: текст. размер, экспорт-uri, время экспорта
│   ├── RecipeCsv.kt          — CSV-кодек базы (encode/decode, RFC 4180, BOM, склейка строк)
│   ├── RecipeMerge.kt        — слияние файла в базу (added/changed/unchanged)
│   └── RecipeRepository.kt   — файл filesDir/sk_base/sk_base.csv, load/export/import
└── ui/
    ├── App.kt                — корень: тема + фон + drawer + NavDisplay + файлпикеры
    ├── PersistableCreateDocument.kt — свой контракт CreateDocument с persistable-грантом
    ├── components/
    │   ├── SkTopAppBar.kt    — шапка (hamburger или стрелка назад, note в скобках)
    │   ├── SkDrawer.kt       — свой drawer (без свайпа), анимация 300 ms
    │   └── SkListItem.kt     — карточка-строка для списков (title/subtitle/trailing/onClick)
    ├── model/
    │   ├── Recipe.kt         — Recipe, Ingredient, RecipeCategories, RecipeUnits
    │   └── RecipeScaler.kt   — состояние пересчёта: RecipeState, scaleFactorFor,
    │                           roundToOneDecimal, formatAmount, filterAmountInput
    ├── screens/
    │   ├── Destination.kt    — @Serializable NavKey: RecipeBaseKey, OptionsKey,
    │   │                       RecipeDetailKey(recipeId: String)
    │   ├── Destinations.kt   — обёртки RecipeBaseDestination, RecipeDetailDestination,
    │   │                       OptionsDestination
    │   ├── RecipeBaseScreen.kt — «База рецептов» (клик по карточке → рецепт)
    │   ├── RecipeDetailScreen.kt — «Рецепт» + RecipeNotFoundScreen
    │   └── OptionsScreen.kt  — «Опции»: размер текста + база рецептов
    └── theme/
        ├── Color.kt          — палитра (только light) + градиент + SkInputBackground + SkFabContainer
        ├── Font.kt           — OnestFamily
        ├── Type.kt           — полная M3-шкала (всё SemiBold)
        ├── TextTypes.kt      — 5 ролей текста + TextScaleStep + SkText + scaledTypography
        ├── Theme.kt          — SkTheme: lightColorScheme + LocalRippleConfiguration (рипл выкл.)
        ├── Shape.kt          — M3 shapes
        ├── SkDimens.kt       — ВСЕ отступы приложения
        ├── SkElevation.kt    — SkElevationRaised/Pressed, SkCard, textFieldColors
        ├── SkPress.kt        — SkPressSurface/SkPressLabel, skPressArea, ChipShape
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
| `md_theme_light_surface` (карточки, чипы, кнопки, диалоги) | **`#E9E9E9`** |
| `onSurface` | `#1F1F1F` |
| `outline` | `#8E8E8E` |
| `outlineVariant` | `#CFCFCF` |
| `SkGradientTopLight` / `BottomLight` | `#EDEDED` → `#A3A3A3` |
| `SkInputBackground` (поля ввода) | **`#FFFFFF`**, без рамки |
| **`SkPressedPeach`** (единственный акцент, белый) | **`#FFFFFF`** |
| `SkPressedContainer` | синоним `SkPressedPeach` — заливка нажатой/выбранной поверхности |
| **`SkFabContainer`** (круглая кнопка «Сброс», карандаш) | **`#B57A63`** — единственное цветное пятно в приложении |

`SkPressedPeach` / `SkPressedContainer` (`#FFFFFF`) используется:
1. заливка карточки/кнопки/чипа, пока она нажата;
2. фон выбранной кнопки `OptionButton` («−15 / Норм / +15»);
3. фон выбранного чипа категории.

Цвет менялся с терракоты `#E7C3AF`: ripple убран, и «нажатие = белая
поверхность» оказалось единым и хорошо читаемым языком (см. «Нажатие»).
Название `SkPressedPeach` — историческое, не переименовывали.

`SkFabContainer` (`#B57A63`) — приглушённый кирпич: им же тонирован
карандаш  в строке изменённого ингредиента (`Icons.Filled.Edit`).

### Нажатие (press feedback) — БЕЗ ripple, один язык на всё

Ripple в приложении выключен глобально (`LocalRippleConfiguration provides SkRipple`,
где `SkRipple = null`; плюс `LocalRippleThemeConfiguration` — opacity-фокус).
Вместо ripple есть **два** механизма нажатия:

- **`SkCard`** (карточки, `SkListItem`) — `collectIsPressedAsState()` → тень
  `SkElevationRaised → SkElevationPressed`, фон `surface → SkPressedContainer`,
  `clickable(indication = null)`.
- **`SkPressSurface`** (`SkPress.kt`) — для всего нажимаемого, что не карточка:
  чипы категорий, кнопки в «Опциях», FAB, кнопки в диалогах, чекбокс.
  Параметры: `selected`, `enabled`, `containerColor` (дефолт `surface`),
  `shape` (дефолт `ChipShape = RoundedCornerShape(8.dp)`), `contentPadding`.
  Если `selected` или нажато — фон `SkPressedContainer`, тень проседает.
  `enabled = false` — не реагирует и не проседает.
  С `selected = checked` используется и для чекбокса.
- **`skPressArea(onClick)`** (модификатор) — увеличивает область нажатия у
  _текста_ внутри уже существующей карточки (имя ингредиента, граммовка).

> У чипов категорий **больше нет `FilterChip`** — чипы сделаны на `SkPressSurface`.
> То же у кнопок «Опции» и у диалоговых кнопок (раньше был `ElevatedButton`/`TextButton`).

**Диалоги** — не M3 `AlertDialog`, а свой `SkDialog`: `Dialog(...)` (из
`androidx.compose.ui.window`) + `SkCard` с `CardRadius` и той же тенью;
кнопки — `SkPressSurface` full-width, **вертикально** (пересчёт → отмена).
Текст диалога: заголовок `SkText.screenTitle`, тело и кнопки —
`SkText.itemTitle` SemiBold, цвет кнопок `onSurface` (чёрный).
Токены: `DialogButtonPaddingH/V`, `DialogButtonGap`.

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

### Тени — `SkElevation.kt`

- `SkElevationRaised = 16.dp` (прошло 8 → 16)
- `SkElevationPressed = 6.dp` (3 → 6)

Тени — платформенный `Modifier.shadow` через `SkShadow(elevation, shape)`;
отклонённый эксперимент с `dropShadow`/`innerShadow` (см. «История откатов»).

### Компоненты

- **`SkCard(modifier, onClick, containerColor)`** — `shadow` + `clip(RoundedCornerShape(CardRadius))` + `background(surface или containerColor)`; при нажатии — тень 3 → 6 dp и белая заливка.
- **`SkListItem(title, subtitle, trailing, onClick, containerColor)`** — `SkCard` + `Row`.
- **`SkTopAppBar(title, onMenuClick, onBackClick, note, actions)`** — raised, скругление снизу 20 dp; `onBackClick` заменяет гамбургер на стрелку (`AutoMirrored.Filled.ArrowBack`); `note` — слово в скобках right после названия на той же базовой линии (`alignByBaseline()`), например «(пересчитан)».
- **`SkPressSurface(modifier, shape, selected, enabled, containerColor, role, contentPadding, onClick, content)`** и **`SkPressLabel(text)`** — см. «Нажатие». Чипы, кнопки, FAB, диалоговые кнопки, чекбокс.
- **`skPressArea(onClick)`** — модификатор для текста внутри карточки (имя ингредиента, граммовка).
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

- `rememberNavBackStack(RecipeBaseKey)` + `NavDisplay(...)` с `entryProvider`:
  - `RecipeBaseKey` → `RecipeBaseDestination(recipes, onMenuClick, onRecipeClick)`
  - `RecipeDetailKey(recipeId: String)` → `RecipeDetailDestination(recipe, onBackClick)`
    (рецепт ищется как `recipes.firstOrNull { it.id == key.recipeId }`,
    ненайден → `RecipeNotFoundScreen`)
  - `OptionsKey` → `OptionsDestination(...)`
- Переход в рецепт: `backStack.add(RecipeDetailKey(recipe.id))`, назад — `removeLastOrNull()`.
- Переход из меню: `backStack.clear(); backStack.add(entry.key)` — разделы «равны».
- `Recipe.id` = название рецепта (колонки id в CSV нет).

### Настройки (`SettingsRepository.kt`)

- `preferencesDataStore(name = "sk_settings")` на `Context`.
- `textScale: Flow<TextScaleStep>` — по имени enum, неизвестное → `Default`.
- **`exportUri: Flow<String?>`** — URI документа, в который последний раз выгружали (тихая перезапись). `setExportUri(uri?)`.
- **`lastExportAt: Flow<Long>`** — время последнего успешного экспорта (0 = никогда). `setLastExportAt(millis)`.
- В `App.kt` всё читается `collectAsState(initial = …)` — DataStore единственный источник правды.

## База рецептов (CSV, наружный файл)

### Формат `sk_base.csv`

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

- Файл базы: `filesDir/sk_base/sk_base.csv`. При отсутствии — копия `assets/sk_base.csv`.
- `RecipeRepository`: `recipes: StateFlow<List<Recipe>>`, `load()`, `export(): String`,
  `import(csv): Result<MergeResult>`.
- **Импорт = слияние, НЕ замена**: новые добавляются, изменённые обновляются (побеждает
  файл), рецепты, которых нет в файле — **остаются**. Удалить через импорт нельзя.
- Формат строгий: любая ошибка в строке → файл не применяется, сообщение
  «Ошибка файла: Строка N: …».
- **Экспорт** — `App.kt`: `exportLauncher` (`PersistableCreateDocument`, свой контракт
  с `FLAG_GRANT_PERSISTABLE_URI_PERMISSION`), имя по умолчанию `sk_base.csv`.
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
  / `База не изменилась: N рецептов` (снекбар, свой `SkSnackbar` на `SkCard`).
  Компонент `DatabaseStatus(id: Long, message: String)` — id растёт, чтобы одинаковый
  текст показывался каждый раз.
- Подпись под кнопками: `Посл. сохр.: dd.MM.yyyy HH:mm` (`SkText.itemSubtitle`).

## Экраны

### «База рецептов» (`RecipeBaseScreen.kt`)
- `SkTopAppBar("База рецептов", onMenuClick)`.
- `OutlinedTextField` поиск (placeholder «Поиск по названию или категории»),
  `textFieldColors()`, `shape = RoundedCornerShape(SkDimens.InputFieldRadius)`, `textStyle = SkText.itemTitle`.
- Ряд чипов категорий — **`SkPressSurface` + `SkPressLabel`** (не `FilterChip`); первый чип — `Все`.
- `LazyColumn` из `SkListItem` (title = рецепт, subtitle = категория,
  trailing = «3 ингредиента»), `onClick` → открывает экран рецепта.
- Фильтрация по тексту и категории; пустое состояние — «Ничего не найдено».

### «Опции» (`OptionsScreen.kt`)
- `SkTopAppBar("Опции", onMenuClick)`.
- Карточка «Размер текста» (`CardHeading` = `SkText.screenTitle`) + три `OptionButton`
  («−15 / Норм / +15`) — `SkPressSurface` с `selected`.
- Карточка «База рецептов»: две кнопки «Выгрузить базу» / «Загрузить базу»
  (тоже `SkPressSurface`), ниже — `Посл. сохр.: …` когда есть.
- `databaseStatus: DatabaseStatus?` — снекбар (`SkSnackbar` на `SkCard`), ключ `id`.

### «Рецепт» (`RecipeDetailScreen.kt`)
- `SkTopAppBar(title = recipe.title, onBackClick, note = if (state.isScaled) "пересчитан")`.
- Список ингредиентов — **одна `SkCard`**, строки `IngredientRow` разделены
  пунктирным `IngredientDivider` (нарисован в `drawBehind`, штрихи
  `IngredientDividerDash`/`Gap`, отступы `Start`/`End`, без фейда).
- Строка ингредиента (по центру высоты): `CheckBoxButton` → имя (`maxLines = 3`,
  `maxWidth = IngredientNameMaxWidth`, тап → `NameDialog` с полным названием) →
  карандаш `Icons.Filled.Edit` цвета `SkFabContainer` (если его правили) →
  `Spacer(weight 1f)` → граммовка (`skPressArea` → `AmountDialog`).
- Чекбокс — `SkPressSurface` с `selected = checked`; галочка нарисована вручную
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
  `SkFabContainer`), появляется только при `hasChanges`; нажатие → диалог с подтверждением.
- Описание — последняя карточка под списком, `SkText.itemTitle` SemiBold.
- Диалоги — свой `SkDialog` (см. «Нажатие»); `DialogText`, `DialogButtons`
  (вертикально), `NameDialog` — без кнопок, тап снаружи закрывает.
- `RecipeNotFoundScreen` — когда рецепта по ключу уже нет в базе.

## Тесты / сборка / CI

- `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest` — **43 юнит-теста**, зелёные:
  `RecipeCsvTest`, `RecipeMergeTest`, `RecipeScalerTest`, `SkBaseAssetTest` (+ `ExampleUnitTest`).
- GitHub Actions: `.github/workflows/build.yml` — JDK 25, `android-actions/setup-android@v3` ставит `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools`; затем `assembleDebug` + `testDebugUnitTest`.
- Репозиторий: `https://github.com/Dutyplumber/SK.git`, ветка `main`, **публичный**. Правило защиты ветки создано, но владелец его обходит (push напрямую работает).

## Состояние git (на момент паузы)

- **Последний коммит:** `07a2f93` «Recipe base: CSV import/export, recipe detail screen, unified press language» — 24 файла, +2552/−144. Он ещё не запушен в origin (сделать `git push`).
- Предыдущие: `baf3490` (контекст), `4e47058` (press feedback), `802bcf8` (Options/Navigation3/DataStore).
- В Android Studio файлы могут быть помечены красным/коричневым — это «изменён», а не ошибка.
- Неиспользуемый `res/drawable/sklogosolid.jpg` — для будущего стартового экрана, не подключать.
- Папка `incoming/` (исходники логотипов) лежит в корне — если не нужна, удалить/добавить в `.gitignore`.

## История откатов (чтобы не наступить дважды)

- **`dropShadow` / `innerShadow`** ("анти-элевация" поля поиска, своя тень вместо платформенной) — не понравилось, откатили. Тени — только платформенный `Modifier.shadow`.
- **Запреты на выбор места выгрузки** (`isCsvDocument`, `ExportTarget` с `CloudDocumentAuthorities`) — пользователь: «надо сохранять куда угодно», убрано. Сейчас пишем без проверок, тихая перезапись работает всегда.
- **Дата в имени файла выгрузки** (`sk_base_2026-12-25_09-41.csv`) — откатили: имя снова простое `sk_base.csv`.
- **Белый рипл** на чипах и кнопках — откатили: при удержании рипл вымывал текст в серый. Ripple выключен полностью (`SkRipple = null`).
- **Карточка на каждый ингредиент** — пробовали, откатили: список снова в одной карточке.
- **Отдельные чипы `FilterChip` / кнопки `ElevatedButton`** — заменены на `SkPressSurface`.
- **Хрупкие тесты ассета** — не зашивать число ингредиентов в тест (ассет меняется по просьбе пользователя).

## Известные незаконченные вещи / идеи

- **Удаление рецепта** — через импорт нельзя (слияние не удаляет). Нужна отдельная кнопка/жест в деталях.
- **Стартовый экран** с `sklogosolid.jpg`.
- **Иконки** — сейчас `Menu`, `Edit`, `Refresh`, `ArrowBack` из `material-icons-core`; галочка своя (Canvas).
- `LogoSize` в dp — логотип **не** масштабируется вместе с размером текста.
- Drawer: свайпа нет (сознательно), закрытие — по Back/скрим-тап.
- Выгрузка на Google Диск создаёт Google-документ, не CSV — поведение Drive, не наше.
- `sk_base.csv` в ассете — демо-данные для ручной проверки экрана рецепта:
  длинные названия молока/яйца/муки (3 строки), описание ×10, «шт» у длинных.
  После изменения ассета для проверки ставить с `adb shell pm clear com.sk.app`.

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
  `adb shell dumpsys package com.sk.app | grep lastUpdateTime`. Был случай:
  жалоба «не работает», а на устройстве стояла старая сборка.
- Планирование: использовать `update_progress_ui` (фазы/шаги) для крупных задач;
  `set_plan_state` — только когда пользователь сам перешёл в /plan.
- Логотип: `res/drawable/sklogo.png` (имя ресурса — только `a-z0-9_`).

## Команды на день

```powershell
# Устройство пользователя — N770F по Wi-Fi ADB (TLS-серийник)
$d = "adb-RF8NB1H33FV-HrRxdX._adb-tls-connect._tcp"
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d install -r app\build\outputs\apk\debug\app-debug.apk
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell am force-stop com.sk.app; am start -n com.sk.app/.MainActivity

# подтянуть новую ассет-базу (только если менялся assets/sk_base.csv)
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell pm clear com.sk.app

# проверка, что поставилось именно свежее
& "D:\AndrooidSDK\platform-tools\adb.exe" -s $d shell dumpsys package com.sk.app | Select-String lastUpdateTime
Get-ChildItem app\build\outputs\apk\debug\app-debug.apk | Select-Object LastWriteTime
```

`javap` в этой установке лежит в `D:\AndroidStudio\jbr\bin\javap.exe`
(по умолчанию НЕ в `Program Files`); исходники material3 — в
`~/.gradle/caches/modules-2/files-2.1/androidx.compose.material3/material3-android/1.5.0/*-sources.jar`.
Это сильно помогает, когда API вроде существует, но помечен deprecated.

