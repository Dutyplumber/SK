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
  ломали кодировку. **Все комментарии в коде — только по-русски** (и в .kt, и в gradle, и в XML).
- **Со мной — только по-русски**, в манере операционной системы из фильма — сухо, технично, с легкой иронией.
- **После крупных правок — «чисто»:** предупреждения анализатора вычищать (неиспользуемые импорты/свойства,
  лишние `@OptIn`, битые KDoc-ссылки, скобки, trailing comma, deprecated — с `@Suppress`).
  Ложные срабатывания «Use destructuring declaration» / «Lambda argument can be moved out of parentheses»
  не трогать — они неубиваемые.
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
запуске копируется из `assets/sc_base.csv` (**30 рецептов**, 176 ингредиентов —
разобраны из таблицы Google Sheets, см. «База рецептов (CSV)»).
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
| Иконки | Свои vector-drawable `res/drawable/sc_ic_*.xml` (Material Symbols `wght700`, viewport 960, `<group android:translateY="960">`): `menu, arrow_back, add, delete, edit, share, refresh, close, check, copy`. `material-icons-core` больше не используется в коде (зависимость в gradle осталась). Готовый путь берётся с `https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/<имя>/wght700/24px.svg` — вставлять в наш формат (viewport 960 + translateY=960) |
| Шрифт | **Wix Madefor Display** — вариативный `res/font/wix_madefor_variable.ttf` (`wght` 400..800), `WixMadeforFamily` в `Font.kt` через `FontVariation.weight(...)` (API 26+), fallback на API 24–25 |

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
    │   ├── ScTopAppBar.kt    — шапка (hamburger или стрелка назад, note в скобках) + ScTopBarAction(painter)
    │   ├── ScListItem.kt     — карточка-строка: только title (+onClick); subtitle/trailing удалены,
    │   │                       `maxLines = 2`, высота — `ScDimens.ListItemPaddingV`
    │   └── ScTextField.kt    — своё поле ввода (BasicTextField + decorationBox): высота `FieldHeight`,
    │                           плейсхолдер `ScPlaceholder` (скрыт в фокусе), `ScKeyboardOptions`,
    │                           `placeholderStyle` (своя текстовая роль подсказки)
    ├── ScAutoScroll.kt     — scBringCursorIntoView, scBringIntoViewOnFocus, rememberImeVisible/BottomPx,
    │                           ImplicitBlurOnImeHide
    ├── model/
    │   ├── Recipe.kt         — Recipe, Ingredient, RecipeCategories, RecipeUnits
    │   ├── RecipeDraft.kt    — IngredientDraft, RecipeDraft (from/copyOf/toRecipe)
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
        ├── Font.kt           — WixMadeforFamily (вариативный wght 400..800)
        ├── Type.kt           — полная M3-шкала (всё SemiBold)
        ├── TextTypes.kt      — 6 ролей текста + tracking + TextScaleStep + ScText + scaledTypography
        ├── Theme.kt          — ScTheme: lightColorScheme + LocalRippleConfiguration (рипл выкл.)
        ├── Shape.kt          — M3 shapes
        ├── ScDimens.kt       — ВСЕ отступы приложения
        ├── ScElevation.kt    — ScElevationRaised/Pressed, ScCard, ScKeyboardOptions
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
| **`ScCheckBoxIdle`** (пустой чекбокс) | **`#F2F2F2`** — свой тон, чуть светлее `surface` |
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

`ScCheckBoxIdle` (`#F2F2F2`) — заливка **пустого** чекбокса (когда `selected = false`):
отдельный от общей `surface` (`#E9E9E9`), передан в `ScPressSurface(containerColor = ...)`
в `CheckBoxButton`. В отмеченном/нажатом состоянии всё равно побеждает `ScPressedContainer`.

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
Текст диалога: заголовок `ScText.screenTitle`, тело — `ScText.main`, кнопки —
`ScText.buttons`, цвет кнопок `onSurface` (чёрный). Одинаково на «Рецепте» и в редакторе.
Токены: `DialogButtonPaddingH/V`, `DialogButtonGap`.

### Текст — 6 ролей (`TextTypes.kt`)

Порядок по убыванию размера: **Название рецепта → Название экрана → Позиции →
Кнопки / Основной → Служебный мелкий**

| Enum | label | Base | Weight | tracking |
|---|---|---|---|---|
| `RecipeTitle` | Название рецепта | **26** | ExtraBold | -1 |
| `ScreenTitle` | Название экрана | **24** | ExtraBold | 0 |
| `ListPositions` | Позиции | **23** | Bold | 0 |
| `Buttons` | Кнопки | **22** | ExtraBold | 0 |
| `Main` | Основной | **22** | SemiBold | 0 |
| `Caption` | Служебный мелкий | **16** | SemiBold | 0 |

- Роль `Heading` («Название») **удалена**; `ItemTitle`/`ItemSubtitle` переименованы в
  `ListPositions`/`Main` (все вызовы `ScText.itemTitle/itemSubtitle` по проекту заменены).
- Поле `label` — только для документации/подписей, в UI не выводится.
- **Межбуквенный интервал**: `letterSpacing = (ScTextTracking + role.tracking).sp`.
  `const val ScTextTracking: Float = 0f` (глобально на шрифт), `role.tracking` — поправка роли
  (у `RecipeTitle` = -1f). `letterSpacing` не масштабируется `TextScaleStep`.
- `scaledTypography`: headlineSmall←screenTitle, **titleMedium←screenTitle** (раньше heading),
  bodyMedium/labelLarge←main, labelMedium/labelSmall←caption.
- `RecipeTitle` — 26 sp ExtraBold, lineHeight 1.0, tracking -1; используется только для
  названия рецепта в карточке под шапкой «Рецепта».

`TextScaleStep` (переключатель «−15 / Норм / +15»):
`Small(0.85f, "−15")`, `Default(1.0f, "Норм")`, `Large(1.15f, "+15")`.
`AppTextStyles` округляет до целых sp (`roundedSp()`).

| Роль | −15 | Норм | +15 |
|---|---|---|---|
| Название рецепта | 22 | 26 | 30 |
| Название экрана | 20 | 24 | 28 |
| Позиции | 20 | 23 | 26 |
| Кнопки | 19 | 22 | 25 |
| Основной | 19 | 22 | 25 |
| Служебный мелкий | 14 | 16 | 18 |

В коде: `ScText.recipeTitle / screenTitle / listPositions / buttons / main / caption`.
С `scaledTypography()` кнопки/поля/чипы меняются вместе с размером.

### Отступы — `ScDimens`

| Токен | Значение |
|---|---|
| `ScreenPadding` | 8.dp |
| `TopGap` | 6.dp |
| `SectionGap` | 6.dp |
| `ItemGap` | 8.dp |
| `CardPaddingH` / `CardPaddingV` | 25 / 14 dp |
| `ListItemPaddingV` | **22.dp** — свой вертикальный отступ карточки выдачи (ScListItem), не трогает остальные карточки |
| `CardRadius` | 8.dp |
| `ChipRadius` / `ChipShape` | 8.dp — одна форма на все «нажимаемые» поверхности |
| `ChipPaddingH/V` | **15** / 6 dp (было 5 — чипы стали шире) |
| `ButtonPaddingH/V` | 16 / 10 dp |
| `DialogButtonPaddingH/V` | 24 / 16 dp |
| `DialogButtonGap` | 8.dp |
| `InputFieldRadius` | 8.dp — скругление поля поиска / ввода |
| `FieldHeight` | **50 dp** — высота любого поля ввода (`ScTextField`) |
| `FieldInnerPaddingH` / `FieldInnerPaddingV` | 16 / 6 dp — отступ текста внутри белого окна полей |
| `EmptyStateTop` | 20.dp |
| `ListEndGap` | 10.dp |
| `DrawerHeaderGap` | 36.dp — зазор между шапкой drawer и первым пунктом |

Токены экрана «Рецепт»:

| Токен | Значение |
|---|---|
| `DetailIconSize` | 22.dp — карандаш (в строке ингредиента) |
| `CheckTickStroke` | **3.dp** — толщина штриха нарисованного плюсика в чекбоксе |
| `CheckBoxPadding` | 2.dp — внутренний паддинг чекбокса (плашка = `CheckBoxSize` + 2×padding) |
| `CheckBoxSize` | **16.dp** — сторона квадрата чекбокса (своя, не `DetailIconSize`) |
| `CheckBoxRadius` | **6.dp** — скругление чекбокса (своё, не `ChipRadius`) |
| `CheckBoxElevationRaised` / `CheckBoxElevationPressed` | **4 / 4 dp** — тень чекбокса, своя шкала |
| `IngredientNameMaxWidth` | 180.dp — предел ширины названия |
| `IngredientNameMaxLines` | 3 — до трёх строк, дальше `…` |
| `IngredientDividerThickness` | 3.dp |
| `IngredientDividerDash` / `Gap` | 4 / 8 dp — пунктир разделителя |
| `IngredientDividerStart` / `End` | 55 / 0 dp — отступы линии от краёв (от паддинга карточки) |
| `AmountTapPaddingH/V` | 8 / 4 dp — область нажатия на граммовку |
| `FabPadding` / `FabIconSize` | 16 / 28 dp — круглая кнопка «Сброс» |
| `FabSize` | `FabIconSize + FabPadding*2` = 60 dp — высота одной FAB |
| `FabGap` | 12.dp — зазор между двумя FAB в столбике (редактор) |
| `FabScrollGap` | 96.dp — доп. скролл внизу «Рецепта», чтобы FAB не закрывал строки |
| `EditorFabExtraGap` / `EditorFabScrollGap` | **108 dp / 264 dp** — место под столбик FAB в редакторе (`FabSize*2 + FabGap + EditorFabExtraGap`) |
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
- **`ScListItem(title, onClick, containerColor)`** — `ScCard` + `Row`, **только заголовок** (`ScText.listPositions`); `subtitle`/`trailing` и `SingleLineTitle` удалены; `maxLines = 2`, `overflow = Ellipsis`, отступ по вертикали — `ScDimens.ListItemPaddingV`.
- **`ScTopAppBar(title, onMenuClick, onBackClick, note, actions)`** — raised, скругление снизу 20 dp; `onBackClick` заменяет гамбургер на стрелку (`painterResource(R.drawable.sc_ic_arrow_back)`), меню — `sc_ic_menu`; `note` — слово в скобках right после названия на той же базовой линии (`alignByBaseline()`), `ScText.listPositions`, например «(пересчитан)». Заголовок — **одна строка**, при нехватке ширины обрезается многоточием (`weight(1f, fill = false)`), чтобы не выдавить `actions`.
- **`ScTopBarAction(painter: Painter, contentDescription, onClick)`** — иконка-действие справа в шапке: голая иконка без подложки/тени/рипла (`Box` 48 dp с `clickable(indication = null)`, внутри `Icon(painter)` размером `TopBarIconSize` 22 dp), между иконками — `TopBarActionGap`. Принимает `Painter`, не `ImageVector` (с переходом на свои drawable).
- **`ScPressSurface(modifier, shape, selected, enabled, containerColor, role, contentPadding, elevationRaised, elevationPressed, onClick, content)`** и **`ScPressLabel(text)`** — см. «Нажатие». Чипы, кнопки, FAB, диалоговые кнопки, чекбокс. `elevationRaised/elevationPressed` — по дефолту `ScElevationRaised/Pressed`, переопределяет чекбокс (`CheckBoxElevation*`).
- **`scPressArea(onClick)`** — модификатор для текста внутри карточки (имя ингредиента, граммовка).
- **`ScTextField(...)`** — своё поле ввода (см. «Поля ввода»). Заменил `OutlinedTextField` везде;
  `textFieldColors()` удалён (белое окно рисуется в decorationBox компонента).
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
  - `Text("     Меню", style = ScText.screenTitle)` — слева (роль `heading` удалена);
  - `Spacer(Modifier.weight(1f))`;
  - `Image(painterResource(R.drawable.sclogo), Modifier.size(LogoSize))` — справа.
  - **`LogoSize = 80.dp`** (константа в конце файла).
- Пункты меню — `ScListItem(title)` (подписей нет вовсе — `subtitle` удалён из компонента), **без подсветки выбранного** (просто кнопки; нажатие = просадка тени + белая заливка).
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
  - `RecipeBaseKey` → `RecipeBaseDestination(recipes, onMenuClick, onRecipeClick, onAddRecipeClick)` — «+» в шапке: `backStack.add(RecipeEditorKey())`
  - `RecipeEditorKey(recipeId: String? = null, copyOf: String? = null)` → `RecipeEditorDestination(...)`
    — три режима (новый / правка / копия, см. «Редактор»); `initialRecipe` и `copyOfRecipe`
    ищутся из `recipes` по id, `nameTaken` живёт `remember(key)` и гасится `onNameTakenShown`
  - `RecipeDetailKey(recipeId: String)` → `RecipeDetailDestination(recipe, onBackClick)`
    (рецепт ищется как `recipes.firstOrNull { it.id == key.recipeId }`,
    ненайден → `RecipeNotFoundScreen`), плюс `onEditClick` → `RecipeEditorKey(key.recipeId)`
    и `onCopyClick` → `RecipeEditorKey(copyOf = key.recipeId)`
  - `OptionsKey` → `OptionsDestination(...)`
- Переход в рецепт: `backStack.add(RecipeDetailKey(recipe.id))`, назад — `removeLastOrNull()`.
- Переход из меню: `backStack.clear(); entry.under?.let { add(it) }; add(entry.key)` — разделы «равны», а «Новый рецепт» однаётся поверх базы.
- **После сохранения в редакторе** (`onSave` в `entry<RecipeEditorKey>`): успех →
  `settings.setLastRecipeId(recipe.id)` → `removeLastOrNull()` (редактор) → для правки и копии
  ещё `removeLastOrNull()` (старый «Рецепт») → `add(RecipeDetailKey(recipe.id))`. Итог — `[.., База, Рецепт]`,
  «назад» → база. Отказ (имя занято) → `nameTaken = true`.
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
- Подпись под кнопками: `Посл. сохр.: dd.MM.yyyy HH:mm` (`ScText.main`).

## Экраны

### «Старт» (`StartScreen.kt`)
- Стартовый экран приложения; **без шапки и дровера**, на градиенте.
- Одна большая `ScCard` на весь экран (вокруг — `StartCardPadding` градиента;
  `statusBarsPadding()` + `navigationBarsPadding()` снаружи карточки).
- Сверху карточка логотипа (`ScCard` размером `StartLogoSize` = 228 dp; логотип
  `sclogosolid` заливает её полностью и обрезан тем же радиусом, `ContentScale.Crop`),
  над ней `StartLogoTop` = 48 dp, под ней `StartButtonsTop` = 104 dp;
- три `ScPressSurface`-кнопки шириной `StartButtonMaxWidth` = 280 dp по центру:
  «База рецептов», «Рецепт», «Опции», текст `ScText.listPositions` (как название рецепта в выдаче);
- в самом низу — подпись `ANVstudio.SmallyCook` (`ScText.caption`, `onSurfaceVariant`),
  почти вплотную к нижнему краю карточки (фикс. `StartFooterBottom` — иначе её выдавливает
  за карточку).
- **Средняя кнопка — последний открытый рецепт** (`lastRecipeId` из DataStore):
  её подпись — название рецепта (`ScText.listPositions`, `maxLines = StartRecipeLabelMaxLines` = 2,
  дальше `…`); если рецепт не выбран/пропал — подпись «Рецепт не выбран», кнопка `enabled = false`
  (серая, не нажимается; отдельной карточки-сообщения нет). «База рецептов» → `RecipeBaseKey`,
  «Опции» → `OptionsKey`; `backStack.clear()` — разделы «равны».

### «База рецептов» (`RecipeBaseScreen.kt`)
- `ScTopAppBar("База рецептов", onMenuClick, actions = { Spacer(width(TopBarActionGap)); ScTopBarAction(painterResource(R.drawable.sc_ic_add), "Новый рецепт", onAddRecipeClick) })` — «+» в шапке открывает «Редактор».
- Поиск — `ScTextField` (свой компонент, см. «Поля ввода»): placeholder
  **«название или категория»**, `textStyle = ScText.listPositions`.
- Ряд чипов категорий — **`ScPressSurface` + `ScPressLabel`** (не `FilterChip`); первый чип — `Все`.
- `LazyColumn` из `ScListItem` — **только название** (категория/подпись и trailing удалены из карточки),
  `onClick` → открывает экран рецепта.
- Фильтрация по тексту и категории; пустое состояние — «Ничего не найдено».

### «Опции» (`OptionsScreen.kt`)
- `ScTopAppBar("Опции", onMenuClick)`.
- Карточка «Размер текста» (`CardHeading` = `ScText.screenTitle`) + три `OptionButton`
  («−15 / Норм / +15`) — `ScPressSurface` с `selected`.
- Карточка «База рецептов»: две кнопки «Выгрузить базу» / «Загрузить базу»
  (тоже `ScPressSurface`), ниже — `Посл. сохр.: …` когда есть.
- `databaseStatus: DatabaseStatus?` — снекбар (`ScSnackbar` на `ScCard`), ключ `id`.

### «Рецепт» (`RecipeDetailScreen.kt`)
- `ScTopAppBar(title = "Рецепт", onBackClick, note = if (state.isScaled) "пересчитан")` — в шапке **название экрана** («Рецепт», `screenTitle`), а не название рецепта.
- **Название рецепта — отдельная `ScCard` под шапкой**, стиль `ScText.recipeTitle` (26 sp ExtraBold, tracking -1).
- **Справа в шапке — четыре `ScTopBarAction`** (после `TopBarGap()`), слева направо:
  **Редактировать рецепт** (`sc_ic_edit`) → `backStack.add(RecipeEditorKey(key.recipeId))` — правка
  поверх «Рецепта», назад → «Рецепт» с новыми данными;
  **Копировать рецепт** (`sc_ic_copy`) → диалог «Копировать рецепт?» (кнопки «Копировать» / «Отмена»)
  → `backStack.add(RecipeEditorKey(copyOf = key.recipeId))` — редактор нового рецепта с «(копия)» в имени;
  **Поделиться рецептом** (`sc_ic_share`) → `onShareClick` (заглушка);
  **Удалить рецепт** (`sc_ic_delete`) → **двойное подтверждение**: «Удалить рецепт?»
  («Удалить» / «Отмена») → «Точно удалить?» («Точно удалить» / «Отмена») →
  `RecipeRepository.delete(recipe.id)` + `backStack.removeLastOrNull()`; состояние —
  `DeleteStep { None, First, Second }`.
  Удаление пишет файл базы сразу и необратимо. Копирование — `confirmCopy` → `onCopyClick`.
- Список ингредиентов — **одна `ScCard`**, строки `IngredientRow` разделены
  пунктирным `IngredientDivider` (нарисован в `drawBehind`, штрихи
  `IngredientDividerDash`/`Gap`, отступы `Start`/`End`, без фейда).
- Строка ингредиента (по центру высоты): `CheckBoxButton` → имя (`maxLines = 3`,
  `maxWidth = IngredientNameMaxWidth`, тап → `NameDialog` с полным названием) →
  карандаш `painterResource(sc_ic_edit)` цвета `ScFabContainer` (если его правили) →
  `Spacer(weight 1f)` → граммовка (`scPressArea` → `AmountDialog`).
- Чекбокс — `ScPressSurface` с `selected = checked`, своим `CheckBoxRadius`, `CheckBoxSize`,
  `CheckBoxElevation*` и заливкой пустого `ScCheckBoxIdle`; вместо галочки — **нарисованный вручную плюсик**
  (`Canvas` + `Path` + `Stroke(CheckTickStroke)`, перекладины `0.28..0.72` — укороченные крылья,
  круглые концы); `contentDescription = "Добавлено"`.
  Отмеченный ингредиент зачёркивается `TextDecoration.LineThrough`.
- **Пересчёт** (`RecipeScaler.kt`): тап по граммовке → `AmountDialog`
  («Введите новое количество:», поле ввода; при фокусе поле чистится) →
  `scaleFactorFor(amount, newAmount)` → масштабируется **весь рецепт**
  (`RecipeState.scale`, `editedIndex`), все значения → `roundToOneDecimal`.
  «шт» округляются до целых, дробные — одна цифра после запятой.
  Ввод в поле: `filterAmountInput` — ≤ 4 цифр, ≤ 1 знак после запятой, знак не принимается.
  В `AmountDialog` поле — `ScTextField` с `textStyle = ScText.listPositions`,
  `placeholder = formatAmount(ingredient.amount)`, `placeholderColor = onSurface` (чёрный);
  подсказка = старое число (чёрное, та же роль, что ввод); две фразы «Сейчас в рецепте…» и «Сколько…» — удалены.
- `RecipeState` живёт в back-stack-записи (не сохраняется — выходишь из рецепта,
  всё сброшено). `hasChanges` / `isScaled`.
- **«Сброс»** — круглая `ResetFab` (FAB в `Scaffold.floatingActionButton`, `CircleShape`,
  `ScFabContainer`), появляется только при `hasChanges`; нажатие → диалог с подтверждением.
- Описание — последняя карточка под списком: `ScText.main` (22 sp SemiBold),
  `TextAlign.Justify`, `fillMaxWidth()`, отступы `CardPaddingH/V`.
- Диалоги — свой `ScDialog` (см. «Нажатие»); `DialogText`, `DialogButtons`
  (вертикально), `NameDialog` — без кнопок, тап снаружи закрывает.
- `RecipeNotFoundScreen` — когда рецепта по ключу уже нет в базе.

### «Редактор» (`RecipeEditorScreen.kt`) — три режима

Редактор — одна форма на три входа (ключ `RecipeEditorKey(recipeId, copyOf)`):

| Режим | Ключ | Форма | Шапка | Сохранить |
|---|---|---|---|---|
| Новый | `RecipeEditorKey()` | пустая | «Новый рецепт» | `add()` |
| Правка | `RecipeEditorKey(recipeId)` | `RecipeDraft.from(recipe)` | «Редактировать рецепт» | `update()` |
| Копия | `RecipeEditorKey(copyOf = id)` | `RecipeDraft.copyOf(recipe)` | «Новый рецепт» | `add()` |

Форма: название, категория чипами, список ингредиентов, описание.
Вход: меню «Новый рецепт» (`DrawerEntry(RecipeEditorKey(), under = RecipeBaseKey)` — стек `[База, Редактор]`,
назад → база), «+» в шапке базы (`backStack.add(RecipeEditorKey())`), карандаш на «Рецепте»
(`backStack.add(RecipeEditorKey(key.recipeId))`), иконка копирования на «Рецепте»
(`backStack.add(RecipeEditorKey(copyOf = key.recipeId))`).

- Состояние — `RecipeDraft` / `IngredientDraft` (`ui/model/RecipeDraft.kt`): сырые строки.
  `toRecipe()` — строгая проверка: название, категория, описание и **каждая** строка
  ингредиента (имя + положительная граммовка). `canSave`, `isPristine`.
- `RecipeDraft.from(recipe)` — префилл из рецепта (для правки).
- `RecipeDraft.copyOf(recipe)` — префилл + к имени дописано « (копия)»; сохранение → `add()`
  (исходный рецепт не трогается), поэтому копия — **не** правка (`isEdits = false`).
- В редакторе `initialRecipe` (правка) и `copyOfRecipe` (копия) — разные параметры; `isEdits = initialRecipe != null`.
  «Отмена» спрашивает подтверждение, если `edited` (`draft != initialDraft || copyOfRecipe != null`).
- Поля — наш `ScTextField` (см. «Поля ввода») без карточки, с `padding(ScreenPadding)`.
- КАТЕГОРИЯ — **самостоятельный** ряд чипов (`Row.horizontalScroll.padding(ScreenPadding)`), как на базе;
  повторный тап снимает выбор.
- **Роли:** поле названия — ввод `recipeTitle` (26 sp ExtraBold, tracking −1 — как заголовок на «Рецепте»),
  плейсхолдер `main`; имя ингредиента и граммовка — ввод `listPositions` / плейсхолдер `main`;
  `UnitField` — `listPositions`; описание — `main` + `TextAlign.Justify` (как на «Рецепте»).
- **Высота поля** — `ScDimens.FieldHeight` (50 dp) — внутри `ScTextField` (см. «Поля ввода»);
  текст по центру окна, ничего не обрезается.
- Ингредиенты — одна `ScCard`, строки `EditorIngredientRow` разделены **тем же пунктиром**, что на «Рецепте» (`EditorIngredientDivider()` — копия `IngredientDivider`, те же токены `IngredientDivider*`):
  **имя — на всю ширину** (`maxLines = IngredientNameMaxLines` — до 3 строк), под ним Row:
  граммовка (`filterAmountInput`, `EditorAmountFieldWidth` = 144 dp) + `UnitField` (белое окно,
  `ScTextField` с `enabled = false` + слой тапа поверх — по тапу диалог-кнопки выбора единицы)
  + крестик `RemoveButton` (`sc_ic_close`) — **в одном ряду с граммовкой и единицей**, он поджимает единицу, а не название.
  Внизу — **FAB `AddIngredientFab`** (круглая, `ScFabContainer`, `sc_ic_add`) над `SaveFab` (`sc_ic_check`):
  `Column` в `Scaffold.floatingActionButton` с `navigationBarsPadding()`.
- Описание — `ScCard` + свой `BasicTextField(value: TextFieldValue)` (не `ScTextField`: нужен
  `onTextLayout` → `TextLayoutResult` для прямоугольника курсора); `decorationBox` — белое окно
  `ScInputBackground` + `InputFieldRadius` + `FieldInnerPaddingH/V`; плейсхолдер (цвет `ScPlaceholder`),
  пока пусто **и поле не в фокусе** (`!descriptionFocused`).
  Перегрузка `BasicTextField(TextFieldValue)` помечена `@Suppress("DEPRECATION")` — нужна.
- **Автодоскролл**: `Modifier.scBringCursorIntoView(layout, selection, bottomInset, focused)` —
  считает `layout.getCursorRect(offset)`, расширяет на `ScCursorGap` и `imeBottom`, отдаёт в
  `BringIntoViewRequester`. **`focused`** обязателен: пока поле не в фокусе — не крутит экран,
  иначе клавиатура из другого поля (меняется `imeBottomPx`) утягивала экран к описанию.
  Для остальных полей — `Modifier.scBringIntoViewOnFocus()` (при фокусе просит показать поле
  в кадре), подключён к названию, имени ингредиента и граммовке.
  Описание отслеживает фокус: `onFocusChanged { descriptionFocused = it.isFocused }` → `focused = descriptionFocused`.
- **Клавиатура**: `Scaffold.contentWindowInsets = WindowInsets.ime`; `rememberImeVisible()`
  (Compose-состояние `WindowInsets.isImeVisible` — не ViewCompat-листener!); `rememberImeBottomPx()`;
  `ImplicitBlurOnImeHide(imeVisible) { focusManager.clearFocus() }` — когда клавиатура ушла,
  фокус снимается, и экран свободно листается вверх вручную.
- **«Сохранить»** — всегда активна: если `draft.canSave` → `ScEditorDialog` «Сохранить рецепт?»
  → `draft.toRecipe()?.let(onSave)`; иначе `ScEditorDialog` «Не все поля заполнены».
  В режиме правки текст диалога «Изменения рецепта … будут записаны в базу», иначе «Рецепт … будет добавлен в базу».
- **Уникальность имени** — `RecipeRepository.add()`/`update()` отказывают (false), если такое имя уже есть
  у другого рецепта → `nameTaken = true` → диалог «Такое название уже есть» (кнопки «Понятно»/«Закрыть»).
- **Системный Back** — через `BackHandler { cancel() }`: тот же путь, что у стрелки в шапке
  (пустая форма → `onBackClick`, непустая → диалог).
- «Отмена» — стрелка назад в шапке; при непустой форме — диалог «Отменить изменения?»
  с кнопками **«Выйти» / «Продолжить»**.
- **Сохранение ([App.kt]):** успешное → `settings.setLastRecipeId(recipe.id)` →
  `backStack.removeLastOrNull()` (снимаем редактор) → для правки и копии ещё
  `backStack.removeLastOrNull()` (снимаем старый «Рецепт»; id мог измениться, а «назад»
  должно вести в базу) → `backStack.add(RecipeDetailKey(recipe.id))`. Итог — `[.., База, Рецепт]`.
  Отказ → `nameTaken = true` (форма остаётся).
- Список — один `Column(verticalScroll)`, блоки на градиенте, `Spacer(FabScrollGap)` внизу под FAB.
- Токены `Editor*` в `ScDimens` (бар, высоты, зазоры и т.д.). Удалены мёртвые
  `EditorIngredientNameMaxWidth`, `EditorCardGap`, `EditorUnitChipPaddingH`.

### Поля ввода — `ScTextField` (`components/ScTextField.kt`)

Своё поле на `BasicTextField` + `decorationBox`, **не** M3 `OutlinedTextField`.

- Зачем: у `OutlinedTextField` высота 56 dp зашита внутри (`TextFieldDefaults.MinHeight` — не
  переопределить), жёсткий `Modifier.height` обрезал текст и сдвигал его.
- Высота — `ScDimens.FieldHeight` (**50 dp**), внутри — `heightIn(min = height)` (многострочное
  растёт само); текст по вертикальному центру (`contentAlignment = CenterStart`).
- Окно — [ScInputBackground] + `InputFieldRadius`; внутренние отступы `FieldInnerPaddingH` (16) /
  `FieldInnerPaddingV` (6); тона `FieldHeight` не касаются.
- Параметры: `value`/`onValueChange`, `placeholder` (цвет `placeholderColor`, дефолт —
  токен `ScPlaceholder` = `#B4B4B4`), `placeholderStyle` (роль текста подсказки; по
  умолчанию — как `textStyle`), `textStyle`, `singleLine`, `maxLines`, `enabled`,
  `height`, `keyboardType` (дефолт `Text`), `contentDescription`.
- **Как рисуется подсказка:** не отдельным `Text`, а тем же `BasicTextField` — пока
  `value.isEmpty() && !focused`, в поле передаётся `placeholder` (`readOnly = true`),
  и `textStyle` = `placeholderStyle ?: textStyle`; иначе — `value`.
  Так у подсказки та же отрисовка вариативного Wix, что и у любого текста
  приложения (отдельный `Text` с `placeholderStyle` давал тоньше вес).
  Важно: для идентичного вида в диалоге граммовки `textStyle` = `placeholderStyle` =
  `ScText.listPositions` (одна роль — как в поиске на «Базе рецептов»).
- **Фокус:** `onFocusChanged` → `focused`; плейсхолдер виден только когда
  `value.isEmpty() && !focused` (как у M3-поля).
- Связь с `ScKeyboardOptions` — внутри компонента (автозамены/орфографии нет) —
  **на каждом поле ввода** приложения; отдельные вызовы его больше не передают.
- Исключение — поле описания в редакторе: у него свой `BasicTextField(value: TextFieldValue)`
  (нужен `onTextLayout` для курсора), но те же белое окно, отступы, `ScPlaceholder` и скрытие
  подсказки по фокусу.

### Текст полей — без проверки орфографии, `ScKeyboardOptions` (`ScElevation.kt`)
- `val ScKeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)` — **на каждом поле ввода**
  (база/поиск, AmountDialog, а также все поля редактора: `copy(keyboardType = KeyboardType.Decimal)` у граммовки).
  С появлением `ScTextField` его передаёт сам компонент (в `ScTextField` параметр `keyboardType`).
- В Compose **нет API** для системного spell-check (проверено по исходникам `ui`/`foundation`/`material3`),
  поэтому подчёркивание отключается только в системе: Настройки → Список клавиатур → Проверка орфографии.

### «База рецептов» — «+» в шапке
- В `ScTopAppBar` базы: `actions = { Spacer(width(TopBarActionGap)); ScTopBarAction(painterResource(R.drawable.sc_ic_add), "Новый рецепт", onAddRecipeClick) }` —
  та же иконка без подложки и тот же зазор, что у действий в шапке «Рецепта».

### Роли текста по экранам (шпаргалка)
- **Выдача (`ScListItem`)**: title — `listPositions`, `maxLines = 2`.
- **База**: поиск — ввод `listPositions`, placeholder `main`; чипы — `main` (`ScPressLabel`);
  пусто — `main`; шапка — `screenTitle`.
- **Рецепт**: шапка `screenTitle`; название рецепта — `recipeTitle`; имя/граммовка ингредиента —
  `listPositions`; описание — `main` (Justify); диалоги: заголовок `screenTitle`, тело `main`, кнопки `buttons`.
  **AmountDialog**: поле — `textStyle = listPositions`, `placeholder = listPositions`,
  `placeholderColor = onSurface` (чёрный); «Введите новое количество:» — `main`.
- **Редактор**: шапка `screenTitle`; поле названия — ввод **`recipeTitle`** (как заголовок на «Рецепте») / placeholder `main`;
  имя ингредиента и граммовка — ввод `listPositions` / placeholder `main`; `UnitField` — `listPositions`;
  описание — `main` + `TextAlign.Justify` (как на «Рецепте»); диалог «Единица измерения» —
  заголовок `screenTitle`, варианты `main`; диалоги-предупреждения — заголовок `screenTitle`,
  тело `main`, кнопки `buttons`.
- **Опции**: шапка/заголовки карточек `screenTitle`; кнопки/подписи/снекбар — `main`.
- **Старт**: кнопки `listPositions`, подпись `caption`.
- **Drawer**: «Меню» — `screenTitle`, пункты — `scListItem` (`listPositions`).
## Тесты / сборка / CI

- `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest` — **50 юнит-тестов**, зелёные:
  `RecipeCsvTest`, `RecipeMergeTest`, `RecipeScalerTest`, `RecipeDraftTest`, `ScBaseAssetTest` (+ `ExampleUnitTest`).
  В `RecipeDraftTest` — `RecipeDraft.from`/`toRecipe` (round-trip без потерь) и `copyOf` (суффикс « (копия)», новый id).
  **`ScBaseAssetTest` переписан** под многорецептную базу: ассет должен разбираться, у каждого
  рецепта непустые название/описание/ингредиенты и категория из `RecipeCategories`; плюс
  проверка fill-down (строк с полями ровно столько, сколько рецептов разобрал кодек).
- GitHub Actions: `.github/workflows/build.yml` — JDK 25, `android-actions/setup-android@v3` ставит `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools`; затем `assembleDebug` + `testDebugUnitTest`.
- Репозиторий: `https://github.com/Dutyplumber/SK.git`, ветка `main`, **публичный**. Правило защиты ветки создано, но владелец его обходит (push напрямую работает).

## Состояние git (на момент паузы)

- **Рабочее дерево чистое**, `HEAD` = `origin/main` = `cf1f8d7`.
- **Коммит «База рецептов — сборка из таблицы, чекбокс и диалог граммовки»:**
  - ассет `sc_base.csv` — **30 рецептов, 176 ингредиентов** (был один явный «Блины»);
  - `RecipeCategories` += **«Напитки»**; «Энергочай» — в них;
  - чекбокс получил свои токены: `CheckBoxSize`, `CheckBoxRadius`, `CheckBoxElevationRaised/Pressed`,
    `ScCheckBoxIdle`; `ScPressSurface` — новые параметры `elevationRaised/elevationPressed`;
  - `ScTextField`: `placeholderStyle` вместо `placeholderWeight`, подсказка рисуется самим полем;
  - `AmountDialog`: «Введите новое количество:», поле `listPositions`, подсказка = старое число, белая плотность; `state` убран;
  - редактор: `EditorFabExtraGap` / `EditorFabScrollGap` (264 dp) — запас снизу под FAB;
  - `ScBaseAssetTest` переписан.
- **Последний коммит:** «Recipe editing and copying, own text field, Russian comments, warning cleanup»
  (`c463627`, запушен). Предыдущий — «Wix Madefor variable font, new text roles…» (`20e388d`) — с ним вошло:
  шрифт **Wix Madefor Display**, роли `RecipeTitle/ListPositions/Buttons/Main` (и `Heading` удалена), tracking,
  свои жирные иконки `sc_ic_*`, шапка «Рецепта» = «Рецепт» + карточка названия рецепта, описание Justify,
  плюсик в чекбоксе, `BackHandler`, `ScListItem` без subtitle/trailing, `ListItemPaddingV`, `ChipPaddingH` 15.
- **В коммите «Правка/копия рецепта + чистка» (новый):**
  - `RecipeEditorKey(recipeId, copyOf)` — три режима; `RecipeDraft.from/copyOf`; `RecipeRepository.update`;
    `RecipeDetailScreen` — 4 иконки (редакт → копия → шаринг → удалить) + диалог копии; `sc_ic_copy.xml`;
    после сохранения — `[.., База, Рецепт]` (назад → база); `nameTaken` → «Такое название уже есть»;
  - автодоскролл: `scBringCursorIntoView(..., focused)` + `scBringIntoViewOnFocus()`;
  - **`ScTextField`** (`components/ScTextField.kt`) — своё поле ввода вместо `OutlinedTextField`,
    `FieldHeight` 50 dp, `ScPlaceholder` (`#B4B4B4` — плейсхолдеры светлее), скрытие плейсхолдера по фокусу;
    `textFieldColors()` удалён; `ScTextField` подключён в базе/редакторе/AmountDialog;
  - комментарии по всему коду (kt/xml/kts) переведены на русский;
    чистка предупреждений (импорты, мёртвые токены, лишние `@OptIn`, KDoc-ссылки, скобки, trailing comma);
  - `.idea/dictionaries/project.xml` (166 русских слов для IDE), `RecipeDraftTest` (2 теста), `CONTEXT.md`;
    **50 юнит-тестов** зелёные.
- **Осталось неудовлетворённым (стилевые инспекции IDE, сборке не мешают):**
  «Use destructuring declaration» (`val x = <data class>`) и «Lambda argument can be moved out of parentheses».
  "Typo" / «Прилагательное не согласуется» — от плагина **Grazie** (включён в IDE, Proofreading выключен).
- **После правки `assets/sc_base.csv` на устройстве нужен `adb shell pm clear com.sc.app`** —
  иначе в `filesDir` останется старая копия базы и «новых рецептов не видно».
  Так и было, когда обновили ассет: в `filesDir` лежал старый sc_base (7.8 КБ) вместо нового (58 КБ).
- **Правки ассета из таблицы:** данные из Google Sheets пришли TSV (у нас — скопипаст)
  и были разобраны в 6-колоночный CSV (30 рецептов). Временный генератор (JPK-тест) и TSV
  удалены; в репо лежит только готовый `assets/sc_base.csv`.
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
- **`ExtraBold` на Onest мапился на `onest_bold`** — отдельного начертания нет; перешли на вариативный Wix (400..800, реальные промежуточные веса).
- **Анимированный фон (`ScGradientWaves`)** — всю сессию пробовали волны/кольца/рябь в градиенте:
  пятна с ярким центром, кольцевые (весь профиль перебрали: `(1−t)²`, колокол `sin²`, линейный),
  полосы-градиенты, тёмный центр, диагональный перелив, пачку расходящихся волн из-за угла.
  **Итог: всё откатили** — фон снова статичный градиент. Причина: бесконечная анимация без паузы
  (4 больших круга с радиальным градиентом каждый кадр) ест батарею/GC, а эффект — блажь.
  Если вернёшься к идее — не делать без паузы, и лучше `drawCircle(Stroke)` без аллокаций.
- **Шрифты по очереди** — Onest → Manrope → Nunito → Montserrat → Wix Madefor (стальные удалены из `res/font`; в zip-ах шрифтов берём только нужные веса, курсив не берём).

## Известные незаконченные вещи / идеи

- **Удаление рецепта** — через импорт нельзя (слияние не удаляет). Теперь есть иконка удаления в шапке рецепта (с подтверждением, пишет файл).
- **Стартовый экран** с `sclogosolid.jpg` — сделан (`StartScreen.kt`), см. «Старт».
- **Иконки** — свои `res/drawable/sc_ic_*.xml` (Material Symbols `wght700`, viewport 960, `group translateY=960`): `menu, arrow_back, add, delete, edit, share, refresh, close, check, copy`; `ScTopBarAction` принимает `Painter`. Галочка/плюсик в чекбоксе — своя Canvas-рисованная (плюсик). Новую иконку брать с `fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/<имя>/wght700/24px.svg`.
- **Шрифт** — `WixMadeforFamily` (вариативный `wght` 400..800, `FontVariation.weight`), max вес — ExtraBold 800 (Black нет). Вариант «пошибче» — только смена семейства (были Manrope 800, Nunito 900, Montserrat 900; Wix самый плотный по x-height).
- **Экран «Редактор»** — три режима: новый, правка, копия (см. «Редактор»). Карандаш и копирование на «Рецепте» подключены.
- **Шаринг рецепта** (`onShareClick` на «Рецепте») — всё ещё заглушка.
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

