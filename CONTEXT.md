# SC — «Смоля кухня»: конспект проекта

Файл для продолжения работы в новом чате. Прочитай его целиком перед тем, как
что-то менять.

## Предпочтения пользователя (читать в первую очередь)

- Общается **по-русски**, короткими фразами; часто скидывает скриншоты — их
  нужно смотреть и сверять с `ui_state` (bounds, тексты).
- Дизайн: **мягкий, молочный, приглушённый**. Серый монохром + **молочный акцент**
  (`ScPressedPeach` = `#E7D8D2` — 20% кирпича в белом; имя историческое). Одно цветное
  пятно — кирпичный FAB (`ScFabContainer = #B57A63`).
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
- **«Думать» тоже по-русски** — рассуждения (thinking) вести на русском, чтобы
  пользователь видел ход мыслей: ему интересно наблюдать, как принимается решение.
- **После крупных правок — «чисто»:** предупреждения анализатора вычищать (неиспользуемые импорты/свойства,
  лишние `@OptIn`, битые KDoc-ссылки, скобки, trailing comma, deprecated — с `@Suppress`).
  Ложные срабатывания «Use destructuring declaration» / «Lambda argument can be moved out of parentheses»
  не трогать — они неубиваемые.
- Имена ресурсов в `res/` — только `a-z`, `0-9`, `_` (заглавные запрещены).
- **После правок проверять, что свежий APK реально установлен**: однажды
  полчаса искали «баг», а на обоих устройствах стояла старая сборка.
  `adb shell dumpsys package com.sc.app | grep lastUpdateTime` против даты
  `app/build/outputs/apk/debug/app-debug.apk`.
- Ассета с рецептами больше нет: `assets/sc_base.csv` удалён (см. «После 385a726»),
  при первом запуске база создаётся пустой кодом. Для чистой проверки на устройстве —
  `adb shell pm clear com.sc.app`.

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
├── MainActivity.kt           — точка входа: enableEdgeToEdge + setContent { App() },
│                              FLAG_KEEP_SCREEN_ON (экран не гаснет, пока открыто приложение)
├── data/
│   ├── SettingsRepository.kt — DataStore: текст. размер, экспорт-uri, время экспорта,
│   │                          showAsm, authorMode, lastRecipeId
│   ├── AuthorPassword.kt     — SHA-256 хеш авторского пароля + isAuthorPassword(input)
│   ├── RecipeCsv.kt          — CSV-кодек базы (encode/decode, RFC 4180, BOM, склейка строк),
│   │                          плюс looksLikeBase (ответ вообще похож на нашу базу?)
│   ├── RecipeMerge.kt        — слияние файла в базу по id (added/changed/unchanged)
│   ├── AuthorBase.kt         — AUTHOR_BASE_URL + скачивание авторской базы из сети
│   │                          (HttpURLConnection, таймауты 10/15 с, потолок 2 МБ)
│   └── RecipeRepository.kt   — файл filesDir/sc_base/sc_base.csv, load/export/import,
│                              add(recipe, author) / update / delete с authorMode
└── ui/
    ├── App.kt                — корень: тема + фон + drawer + NavDisplay + файлпикеры
    ├── PersistableCreateDocument.kt — свой контракт CreateDocument с persistable-грантом
    ├── components/
    │   ├── ScDialog.kt       — ScDialog + DialogText/DialogButtons/DialogTitle/DialogBody/
    │   │                       DialogAction/DialogActionColor (общие для всех экранов)
    │   ├── ScTopAppBar.kt    — шапка (hamburger или стрелка назад, note + noteIcon + onNoteClick)
    │   │                       + ScTopBarAction(painter)
    │   ├── ScListItem.kt     — карточка-строка: title (+onClick, `badge`, `containerColor`);
    │   │                       `maxLines = 2`, высота — `ScDimens.ListItemPaddingV`;
    │   │                       `badge` — метка справа вверху («новый» / «изменён»);
    │   │                       её ширина измеряется `TextMeasurer` — под неё заголовку резервируется
    │   │                       место (+ `ScDimens.ListItemBadgeGap`), т.к. метки разной длины
    │   ├── ScDashedDivider.kt — пунктирная черта (`startInset`/`endInset`): одна на всё
    │   │                       приложение — строки ингредиентов («Рецепт», редактор)
    │   │                       и разделитель кнопок в «Опциях»
    │   ├── ScTextField.kt    — своё поле ввода (BasicTextField + decorationBox): высота `FieldHeight`,
    │   │                       плейсхолдер `ScPlaceholder` (скрыт в фокусе), `ScKeyboardOptions`,
    │   │                       `placeholderStyle`, внутренняя тень (`innerShadow`)
    ├── ScAutoScroll.kt     — scBringCursorIntoView, scBringIntoViewOnFocus, rememberImeVisible/BottomPx,
    │                           ImplicitBlurOnImeHide
    ├── model/
    │   ├── Recipe.kt         — Recipe(id, author), Ingredient, RecipeCategories, RecipeUnits,
    │   │                       AuthorSuffix, displayTitle, isAuthorRecipe, canModify(authorMode),
    │   │                       newRecipeId()
    │   ├── RecipeDraft.kt    — IngredientDraft, RecipeDraft (from/copyOf/toRecipe, hasAuthorSuffix)
    │   └── RecipeScaler.kt   — состояние пересчёта: RecipeState, scaleFactorFor,
    │                           roundToOneDecimal, formatAmount, filterAmountInput
    ├── screens/
    │   ├── Destination.kt    — @Serializable NavKey: StartKey, RecipeBaseKey, OptionsKey,
    │   │                       RecipeDetailKey(recipeId: String), RecipeEditorKey
    │   ├── Destinations.kt   — обёртки StartDestination, RecipeBaseDestination,
    │   │                       RecipeDetailDestination, OptionsDestination,
    │   │                       RecipeEditorDestination
    │   ├── StartScreen.kt    — «Старт»: одна карточка, логотип, три кнопки, подпись
    │   ├── RecipeBaseScreen.kt — «База рецептов» (клик → рецепт, FAB → редактор, «+ ASM»,
    │   │                       справка «и»)
    │   ├── RecipeDetailScreen.kt — «Рецепт» + RecipeNotFoundScreen
    │   ├── RecipeEditorScreen.kt — «Новый рецепт» (пустой: только шапка + назад)
    │   └── OptionsScreen.kt  — «Опции»: размер текста + база рецептов + «Авторский»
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

### Цвет — серый монохром + молочный акцент

Палитра монохромная (R=G=B), светлая тема **единственная** (тёмной нет и не будет — на «Опциях» есть шуточная карточка «Тёмная тема»: «А нет никакой тёмной темы в приложении - нефиг лазить на кухне по ночам!»).

| Токен | Значение |
|---|---|
| `md_theme_light_background` / градиент | `#DCDCDC` середина |
| `md_theme_light_surface` (карточки, чипы, кнопки, диалоги) | **`#E9E9E9`** |
| `onSurface` | `#1F1F1F` |
| `outline` | `#8E8E8E` |
| `outlineVariant` | `#CFCFCF` |
| `ScGradientTopLight` / `BottomLight` | `#EDEDED` → `#A3A3A3` |
| `ScInputBackground` (поля ввода) | **`#FFFFFF`**, без рамки |
| **`ScPressedPeach`** (единственный акцент — молочный кирпич) | **`#E7D8D2`** |
| `ScPressedContainer` | синоним `ScPressedPeach` — заливка нажатой/выбранной поверхности |
| **`ScCheckBoxIdle`** (пустой чекбокс) | **`#F2F2F2`** — свой тон, чуть светлее `surface` |
| **`ScFabContainer`** (круглая кнопка «Сброс», карандаш) | **`#B57A63`** — единственное цветное пятно в приложении |

`ScPressedPeach` / `ScPressedContainer` (`#E7D8D2`) используется:
1. заливка карточки/кнопки/чипа, пока она нажата (и `ScCard`);
2. фон выбранной кнопки размера текста (`OptionButton`);
3. фон выбранного чипа категории;
4. выбранный чекбокс (`selected`).

`ScPressedPeach` — молочный вариант кирпича: `#B57A63` × 20% + белый × 80% → `#E7D8D2`.
Цвет менялся с терракоты `#E7C3AF` → белый `#FFFFFF` (когда убрали ripple) → теперь
снова тёплый, но сильно разбавленный белым. На нём читается чёрный `onSurface`.
Крутить — одна строка в `Color.kt` (клик по квадратику → палитра). Имя `ScPressedPeach` историческое.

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
| `CardPaddingH` / `CardPaddingV` | **12 / 14 dp** — внутренний горизонтальный отступ **всех** карточек (было 25, уменьшили) |
| `ListItemPaddingV` | **22.dp** — свой вертикальный отступ карточки выдачи (ScListItem), не трогает остальные карточки |
| `ListItemGap` | **6.dp** — зазор между карточками выдачи на «Базе рецептов», свой токен (отделён от `ItemGap`) |
| `CardRadius` | 8.dp |
| `ChipRadius` / `ChipShape` | 8.dp — одна форма на все «нажимаемые» поверхности |
| `ChipPaddingH/V` | **15** / 6 dp (было 5 — чипы стали шире) |
| `ButtonPaddingH/V` | 16 / 10 dp |
| `OptionButtonHeight` | **44.dp** — высота кнопок размера текста (одна на все три; по средней ступени) |
| `DialogButtonPaddingH/V` | 24 / 16 dp |
| `DialogButtonGap` | 8.dp |
| `InputFieldRadius` | 8.dp — скругление поля поиска / ввода |
| `FieldHeight` | **50 dp** — высота любого поля ввода (`ScTextField`) |
| `FieldInnerPaddingH` / `FieldInnerPaddingV` | 16 / 6 dp — отступ текста внутри белого окна полей |
| `FieldInnerShadowRadius/OffsetX/OffsetY/ALPHA` | 3 / 1 / 2 dp / 0.5f — внутренняя тень поля («прорезанное» окно), см. «Поля ввода» |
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
| `ScreenMaxContentWidth` | **480 dp** — предел ширины колонки контента на больших экранах (`widthIn` в `App.kt`); на телефоне 411 dp не срабатывает |

Токены экрана «Старт»:

| Токен | Значение |
|---|---|
| `StartLogoSize` / `StartLogoTop` | 228 / 48 dp — логотип и воздух над ним |
| `StartTaglineTop` / `StartTaglineBottom` / `StartTaglineLineGap` | 32 / 44 / 2 dp — слова под логотипом (4 строки, `ScText.main`, `onSurfaceVariant`, по центру) |
| `StartButtonGap` / `StartButtonPaddingV` | 10 / 16 dp — кнопки |
| `StartFooterGap` / `StartFooterPadding` / `StartFooterBottom` | 12 / 4 / 4 dp — подпись «ANVstudio.SmallyCook» внизу экрана |
| `StartStatsTop` / `StartStatsLineGap` | 28 / 2 dp — блок статистики авторской базы под кнопками |

### Системные панели — `MainActivity.kt`

**Только портрет:** `android:screenOrientation="portrait"` на `.MainActivity` в
```AndroidManifest.xml```. **На телефоне работает** (проверено: при `user_rotation 1`
остаётся в `ROTATION_0`). **На Android 17 — нет:** для targetSdk 37 ограничения
ориентации игнорируются на экранах sw600dp+ (и opt-out из Android 16
`PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY` удалён). Проверено на планшете
SM-X626B (Android 17, SDK 37, sw900dp): старт в ландшафте (`ROTATION_90`), манифест
не помог. Lint даёт два предупреждения (fixed orientation / ignored on Android 16) —
сознательно, не трогаем.

**Вместо фиксации на больших экранах — ограничение ширины:**
в `App.kt` содержимое `ScNavigationDrawer` обёрнуто в
`Box(Alignment.TopCenter)` + `NavDisplay`.
`ScreenMaxContentWidth` = **480 dp** (ширина телефона 411 dp плюс запас).
**Работает только в альбомной ориентации:** `landscape` берётся из
`LocalConfiguration.current.orientation == ORIENTATION_LANDSCAPE`, и только тогда
к `NavDisplay` прибавляется `widthIn(max = ScreenMaxContentWidth)`; в портрете —
без ограничения (экран и так узкий, как у телефона).
Проверено на планшете SM-X626B: портрет `1800×2880` → колонка `[0,0][1800,2880]`
(на всю ширину); ландшафт `2880×1800` → `[960,0][1920,1800]` (480 dp по центру,
по бокам фон). На телефоне 411 dp ограничение не срабатывает — всё как было.

**Экран не гаснет,** пока окно на виду: `window.addFlags(FLAG_KEEP_SCREEN_ON)` в
`MainActivity.onCreate`. Таймаута нет — пусть человек сам следит.

Обе панели (статус-бар и навигационная) — **прозрачные, значки тёмные** (`SystemBarStyle.light`):

```kotlin
val scrim = if (Build.VERSION.SDK_INT >= Q) Color.TRANSPARENT else ScGradientTopLight.toArgb()
val barStyle = SystemBarStyle.light(scrim, scrim)
enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
```

- **API 29+** — панель действительно прозрачна, сквозь неё виден градиент.
- **API 23–28** — прозрачности нет, `enableEdgeToEdge` красит её вторым тоном (`darkScrim`),
  поэтому там — `ScGradientTopLight`, чтобы панель слилась с вершиной градиента, а не чёрная.
- **`SystemBarStyle.dark(color)`** дал бы светлые значки на тёмном фоне (белые — но не наш случай).
- Задать **произвольный цвет значков нельзя** (есть только тёмные/светлые);
  утолщать значки тоже нельзя — их рисует SystemUI.
- Свою панель навигации не делали: она ломается на чужом устройстве (другая плотность, жесты).

### Тени — `ScElevation.kt`

- `ScElevationRaised = 16.dp` (прошло 8 → 16)
- `ScElevationPressed = 6.dp` (3 → 6)
- **`ScElevationTopBar = 8.dp`** — своя ширина тени шапки (не как у карточек)
- **`ScShadowLayersTopBar = 3`** — стопка слоёв тени шапки (альфа уже 1f, гуще — только слоями)
- **`ScShadowAlpha = 1f`** — плотность тени всех (дефолт `scShadow`), `ScShadowAlphaTopBar` **удалён**
  (заменён на слои)

Тени — платформенный `Modifier.shadow` через `scShadow(elevation, shape, alpha, layers)`:
при `layers > 1` `shadow` кладётся несколько раз подряд (край темнеет). `alpha` красит
оба теневых цвета (`ambientColor` + `spotColor`).

### Бевел (выпуклая фаска) — `Modifier.scBevel(shape, lightAlpha, darkAlpha, width)`

Карточки и нажимаемые поверхности **выпуклые**: по контуру идёт светлая грань
(блик) и тёмная (тень внизу-справа). Готово через `drawBehind` + `drawOutline(Stroke)`
по `Outline` формы (повторяет скругление без ручной геометрии).

**Ручки** (все — в `ScElevation.kt`):

| Токен | Значение | Что |
|---|---|---|
| `ScBevelWidth` | 3.dp | толщина грани (серые карточки, чипы, кнопки) |
| `ScBevelLightAlpha` / `ScBevelDarkAlpha` | 0.5 / 0.1 | яркость граней у серых |
| `ScBevelWidthFab` | 4.dp | толщина грани **кирпичных FAB** |
| `ScBevelLightAlphaFab` / `ScBevelDarkAlphaFab` | 0.5 / 0.5 | яркость граней **FAB** |

На кирпиче белая грань 0.5 давала яркий нимб — поэтому у FAB своя тройка, `ScPressSurface`
пробрасывает `bevelWidth` / `bevelLightAlpha` / `bevelDarkAlpha`.

- Светлая обводка — по **всему** контуру (`Color.White` × `ScBevelLightAlpha`).
- Тёмная — градиентом (`Brush.verticalGradient`/`horizontalGradient`), прозрачна до
  `ScBevelGradientStart`, набирает `ScBevelDarkAlpha` к краю — **граница со светлой
  размыта** (clipRect-обрезка по середине давала резкий стык).
- Порядок в цепочке: `.background(...)` → `.scBevel(shape)` → `.clickable`.

Токены (`ScElevation.kt`): `ScBevelWidth` (3 dp), `ScBevelLightAlpha` (0.5f),
`ScBevelDarkAlpha` (0.1f), `ScBevelGradientStart` (0.45f).

**Включён по умолчанию**: `ScCard(bevel = true)` и `ScPressSurface(bevel = true)` —
то есть фаска у всех карточек (диалоги, опции, рецепт, редактор, старт, снэкбар),
чипов, кнопок, FAB. **Исключения**: карточка логотипа на «Старте` (bevel = false` —
поверх картинка), чекбокс (`bevel = false` — квадрат 16 dp, фаска его съест).
Шапка (M3 `TopAppBar`) и поля ввода (`ScTextField`) — не через `ScCard`/`ScPressSurface`,
их бевел не задел.

### Компоненты

- **`ScCard(modifier, onClick, containerColor, bevel)`** — `shadow` + `clip(RoundedCornerShape(CardRadius))` + `background(surface или containerColor)` + `scBevel` (по дефолту `bevel = true`); при нажатии — тень 16 → 6 dp и заливка `ScPressedContainer`.
- **`ScListItem(title, onClick, containerColor)`** — `ScCard` + `Row`, **только заголовок** (`ScText.listPositions`); `subtitle`/`trailing` и `SingleLineTitle` удалены; `maxLines = 2`, `overflow = Ellipsis`, отступ по вертикали — `ScDimens.ListItemPaddingV`.
- **`ScTopAppBar(title, onMenuClick, onBackClick, note, noteIcon, onNoteClick, actions, content)`** — `Column` с тенью и фоном `surface` на **всей** панели: тень `ScElevationTopBar` (8 dp) в 3 слоя (`ScShadowLayersTopBar`), скругление снизу `CardRadius` (8 dp); внутри — M3 `TopAppBar` (свой тон снят: `Color.Transparent`) + слот `content` (`ColumnScope`). `content` — дополнительный блок под заголовком: на «Базе рецептов» там поиск и строка выбора категории, так что тень отбрасывает **вся** панель целиком.
  `onBackClick` заменяет гамбургер на стрелку (`sc_ic_arrow_back`), меню — `sc_ic_menu`; `note` — слово на той же базовой линии (`alignByBaseline()`), `ScText.screenTitle`; `noteIcon` — глиф перед словом (`TopBarNoteIconSize` 28 dp), `onNoteClick` делает пару «глиф + слово» кнопкой через `scPressArea`. Заголовок — одна строка с многоточием (`weight(1f, fill = false)`).
- **`ScStamp(text = stampText(), modifier)`** (`components/ScStamp.kt`) — штамп «ANVstudio.SmallyCook» + год: `StampText` — константа подписи; по умолчанию две строки (`maxLines = 2`): подпись и `2025–<текущий год>` (`stampText()` — год из `Calendar.getInstance()`, не меньше 2025 → когда год системы растёт, штамп следует за ним без пересборки). Начертание обычное (`FontWeight.Normal`), цвет `ScStampInk` (`#E8E8E8` — едва заметный), `lineHeight = fontSize`, `maxLines = 2`, `fillMaxWidth()` + по центру. Стоит на «Старте» и в подвале шторки меню.
- **`ScTopBarAction(painter: Painter, contentDescription, onClick)`** — иконка-действие справа в шапке: голая иконка без подложки/тени/рипла (`Box` 48 dp с `clickable(indication = null)`, внутри `Icon(painter)` размером `TopBarIconSize` 22 dp), между иконками — `TopBarActionGap`. Принимает `Painter`, не `ImageVector` (с переходом на свои drawable).
- **`ScPressSurface(modifier, shape, selected, enabled, containerColor, role, contentPadding, elevationRaised, elevationPressed, bevel, bevelLightAlpha, bevelDarkAlpha, bevelWidth, onClick, content)`** и **`ScPressLabel(text)`** — см. «Нажатие». Чипы, кнопки, FAB, диалоговые кнопки, чекбокс. `elevationRaised/elevationPressed` — по дефолту `ScElevationRaised/Pressed`, переопределяет чекбокс (`CheckBoxElevation*`). `bevel = true` по умолчанию; чекбокс — `bevel = false`. `bevelLightAlpha`/`bevelDarkAlpha`/`bevelWidth` — по дефолту общие `ScBevel*`, переопределяют кирпичные FAB (`ScBevel*Fab`).
- **`ScNoticeDialog(text, onClose)`** (`components/ScDialog.kt`) — единое уведомление приложения:
  `ScDialog` с телом `DialogBody` и **одной кнопкой «OK»** (`ScPressSurface` full-width,
  `DialogAction`/`DialogActionColor`); тап снаружи тоже закрывает. Пришло на смену снекбару
  (`components/ScSnackbar.kt` и токен `ScSnackbarContainer` удалены): тот всплывал внизу
  между кнопок и терялся, а сообщения о судьбе базы («База выгружена», «Ошибка файла…»)
  человек ждёт. Все `report(...)` в `App.kt` показываются этим уведомлением.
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
- В самом низу листа — штамп [ScStamp] (две строки: `ANVstudio.SmallyCook` и `2025–<текущий год>`; `ScText.caption` с `lineHeight = fontSize`, `ScStampInk`, по центру, `BottomCenter` в `Box(fillMaxSize)`, `StartFooterPadding`). **Над штампом** — та же колонка `BottomCenter`: отдельно стоящая «Корзина» (`TrashDrawerEntry`, `ScListItem`).
  Внимание: `ModalDrawerSheet` кладёт content в `Column` без `fillMaxHeight` — `weight(1f)`/`fillMaxHeight`/высота от `screenHeightDp` не работают (спейсер схлопывается, подпись 0×0 или на ~40 dp выше низа), поэтому подпись прибита `Alignment.BottomCenter`.

### Навигация (`App.kt` + `screens/Destination.kt`)

- `rememberNavBackStack(StartKey)` — стартовый экран «Старт»; `NavDisplay(...)` с `entryProvider`:
  - `StartKey` → `StartDestination(onRecipeBaseClick, onNewRecipeClick, onOptionsClick)`:
    «База рецептов» → `RecipeBaseKey`; **средняя кнопка «Новый рецепт» → `openNewRecipe`:**
    `clear(); add(RecipeBaseKey); add(RecipeEditorKey())` — как и пункт шторки с тем же именем,
    редактор кладётся поверх базы, «назад» → база; **«Опции» на старте нет** (только в шторке);
    `backStack.clear()` — разделы «равны»; третьим параметром — `stats: AuthorStats?`
    (три состояния статистики авторской базы, см. «Старт»);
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
- **`lastAuthorSyncAt: Flow<Long>`** — когда авторская база последний раз приходила из сети
  (0 = никогда). `setLastAuthorSyncAt(millis)`. Пишется только после успешного слияния;
  из него — строка «Посл. обновл.: …» в «Опциях».
- **`lastRecipeId: Flow<String?>`** — id последнего открытого рецепта. `setLastRecipeId(id?)`.
  Пишется при открытии рецепта из базы (`onRecipeClick` в `App.kt`), чистится при удалении рецепта;
  переживает перезапуск (DataStore).
- **`newRecipeIds: Flow<Set<String>>` / `changedRecipeIds: Flow<Set<String>>`** — id рецептов
  с метками «новый» и «изменён» в выдаче (только для рецептов **авторской базы**;
  файловая загрузка и ассет меток не ставят). Методы: `syncAuthorMarks(added, changed, present)`,
  `markRecipeSeen(id)`, `clearRecipeMarks()`. Старый ключ `unseen_recipe_ids`
  вычищается при синхронизации (`legacyUnseenRecipeIdsKey`).
- **`showAsm: Flow<Boolean>`** — показывать ли авторские рецепты в базе; по умолчанию `true`.
  `setShowAsm(show)`. Переключатель `+ ASM / − ASM` в шапке «Базы рецептов».
- **`authorMode: Flow<Boolean>`** — включён ли авторский режим (введён авторский пароль).
  `setAuthorMode(enabled)`. Включается паролем, **выключается кнопкой «Выйти»** в «Опциях»
  (два подтверждения, `LogoutStep`). В режиме новые рецепты получают метку автора,
  а авторские можно править/удалять.
- В `App.kt` всё читается `collectAsState(initial = …)` — DataStore единственный источник правды.

## База рецептов (CSV, наружный файл)

### Формат `sc_base.csv`

Шапка (8 колонок): `id,Название рецепта,Категория,Ингредиент,Граммовка,Единица измерения,Описание рецепта,Автор`

- **`id`** — отдельный от названия ключ рецепта: 22 символа base64url (128 бит,
  `SecureRandom`), выдаётся один раз функцией `newRecipeId()` при создании рецепта и
  **никогда не меняется** (переименование — не новый рецепт). В ассете у всех 28 id
  свои. **`Recipe.id` больше НЕ название** — поэтому два «Блины» (свой и авторский)
  мирно живут рядом, а слияние идёт по `id` (`mergeRecipes` ключуется на `Recipe::id`).
- **`Автор`** — метка авторского рецепта: `asm` или пусто. Это **единственный**
  источник признака (`Recipe.author` / `isAuthorRecipe`). В `Recipe.kt` также
  `const val AuthorSuffix = "(asm)"` и `Recipe.displayTitle` — имя для показа:
  у авторского справа дорисовывается ` (asm)`, **в данных названия чистые**.
- **одна строка = один ингредиент**; поля рецепта (id/название/категория/описание/автор)
  пишутся **один раз** — в строке первого ингредиента, остальные строки этих колонок
  пустые (`fill-down`). На чтении `decode` наследует значение сверху.
- **Перенос строки в описании пишется маркером `\n` (два символа), а не живым
  переводом строки** (`LINE_BREAK_MARK` в `RecipeCsv`). `encode` заменяет `\r\n`/`\n`/`\r`
  на маркер (`markLineBreaks`), `decode` разворачивает обратно (`unmarkLineBreaks`).
  Зачем: живой перенос внутри ячейки таблица рисует как несколько строк — ячейка
  «рвётся», и стоит потерять кавычку → хвост описания становится отдельной строкой
  без id. С маркером запись всегда одна строка файла. В приложении описание
  по-прежнему многострочное (абзацы на месте). Старые файлы с живыми переносами
  внутри кавычек читаются как раньше (маркера нет — заменять нечего).
- Разделитель — запятая, RFC 4180 (кавычки для `,` `"` переводов строк), **BOM**,
  переводы строк `\r\n` (Excel-friendly).
- `RecipeCategories`: Завтраки, Первое, Второе, Салаты и закуски, ВДХ, Напитки, Прочее
  (+ `AllCategories = "Все"` — первый чип = без фильтра).
- `RecipeUnits`: г, кг, мл, л, шт.
- **Ассет `assets/sc_base.csv`** — 28 рецептов, у всех `id` и `asm` в колонке «Автор»,
  названия чистые (без суффикса).

Код: `data/RecipeCsv.kt` (`encode/decode`, `FormatException` с русским текстом),
`data/RecipeMerge.kt` (`mergeRecipes` → `MergeResult(recipes, added, changed, unchanged)`).

- **Толерантный `decode`**: любая непарсимая строка **пропускается** (нет id/названия,
  кривая категория/единица, граммовка не число, оторванный хвост описания) — файл
  читается дальше. Исключение (`FormatException`) только когда читать нечего:
  пустой файл или нет колонок. `decodeWithSkipped` → `DecodeResult(recipes, skipped,
  firstSkippedLine)`; счётчик идёт в `MergeResult.brokenRows` → сообщение
  «…испорчено строк: N». Поля рецепта переносятся вниз (fill down) только после
  успешного разбора строки — битая строка не «заражает» следующие.

### Хранение и импорт/экспорт

- Файл базы: `filesDir/sc_base/sc_base.csv`. При отсутствии — копия `assets/sc_base.csv`.
- `RecipeRepository`: `recipes: StateFlow<List<Recipe>>`, `load()`, `export(): String`,
  `import(csv): Result<MergeResult>`.
- **Импорт = слияние, НЕ замена**: новые добавляются, изменённые обновляются (побеждает
  файл), рецепты, которых нет в файле — **остаются**. Удалить через импорт нельзя.
- Любая испорченная строка **пропускается**, файл применяется: сообщение
  «…испорчено строк: N».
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
  / `База не изменилась: N рецептов` — уведомление `ScNoticeDialog` (сообщение + «OK»).
  Компонент `DatabaseStatus(id: Long, message: String)` — id растёт, чтобы одинаковый
  текст показывался каждый раз; гасится по `onDatabaseStatusShown(id)` (кнопка «OK»).
- Подпись под кнопками: `Посл. сохр.: dd.MM.yyyy HH:mm` (`ScText.main`).

## База продуктов (КБЖУ, `assets/products.db`) — пробный справочник

**Статус:** пробное добавление. Цель — оценить глазами, стоит ли база того (что находится, что нет).

### Откуда и лицензия

- Файл `assets/products.db` (6 139 904 байт) — из открытого проекта
  **kbju-offline** (`github.com/LerkOFF/kbju-offline`): встроенная база продуктов для
  приложения «КБЖУ.Оффлайн». **Скачан через raw-ссылку** (СМ.: `blob`-страница GitHub
  отдаёт HTML, а не файл: `<blob>/.../products.db` → страница «Sorry, we can't show
  files that are this big» → 238 КБ HTML! Нужно `github.com/.../raw/refs/heads/main/...`).
- **Структура базы:** 24 567 продуктов; 500 `generic` (обычные продукты без марки),
  24 063 `off` (магазинные товары Open Food Facts), 4 `brand`. Таблица `products`:
  `id, code (штрихкод), name, brand, qty, cat, kcal, p, f, c (на 100 г), source, rank`.
  Плюс `meta` и `products_fts_*` (FTS5 — поиск, НЕ используем).
- **Лицензия (ВАЖНО при коммерции):** код kbju-offline — **MIT**, товары с марками —
  **ODbL 1.0** (Open Food Facts). ODbL разрешает и коммерческое использование, но требует:
  **атрибуция** («© участники Open Food Facts, лицензия ODbL 1.0», ссылка на лицензию —
  в приложении) + **Share-Alike** (если базу отфильтровали/склеили — производную базу
  выложить под ODbL) + не удалять notices («meta`). Не ставить DRM на базу.
  Если брать базу **как есть** (не меняя) — только атрибуция. `generic`-часть
  лицензией не помечена.
- **Совместимость с нашими рецептами:** из 63 уникальных ингредиентов 48 находились
  (37 точно + 11 частично), не нашлись 3: бензин, хозяйственное мыло 72% (рецепт
  розжига — не надо), ворчестерский соус. **Главная засада:** одинаковые названия с
  разными КБЖУ (22 товарных «Молоко» 44–325 ккал — 325 это сухое!; «Масло сливочное»
  662–772; «Сыр» 195–470). Правильный generic — с уточнением: `Молоко 2,5% | 52`,
  `Сливки 20% | 205`, `Кефир 2,5% | 50`, `Яйцо куриное | 157`, `Мука пшеничная | 334`.
  Автоподстановку делать НЕЛЬЗЯ — только выбор пользователем из выдачи.
- См. полный отчёт: `.artifacts/.../kbju_base_analysis.artifact.md` (временная).

### Код

- **`data/ProductsDb.kt`** — чтение и поиск:
  - при первом обращении копирует `assets/products.db` в `filesDir` (SQLite не
    открывает базу прямо из APK-ассета);
  - `SQLiteDatabase.openDatabase(..., OPEN_READONLY)` — только чтение;
  - `data class Product(id, name, brand, category, kcal, protein, fat, carb)`;
  - `search(context, query, limit=50)` — LIKE по названию (`%` `_` `\` экранируются),
    сортировка: точное совпадение → префикс → вхождение, затем rank/имя;
  - `byId(context, id)` — для карточки продукта;
  - пустой запрос → пустой список (всю базу не показываем).
  - **Нет новых зависимостей** — обходимся `android.database.sqlite.SQLiteDatabase`.
- **`ui/screens/ProductsSearchScreen.kt`** — «База продуктов»: шапка + `ScTextField`
  + `LazyColumn` из `ScListItem` (только название). Тап → `onProductClick(product)`.
  Пустой запрос → «Начните вводить название продукта», нет → «Ничего не найдено».
  Поиск идёт в `LaunchedEffect(query)` (каждый ввод — запрос; без debounce — ок для 24k).
- **`ui/screens/ProductDetailScreen.kt`** — «Продукт» (`ProductDetailKey(productId)`):
  `ScCard` с названием + подписью «бренд • категория», вторая `ScCard` — мб `"На 100 г"`
  и 4 колонки (`MacroCell`: Ккал/Белки/Жиры/Углеводы). `formatNumber` — `313.0→313`,
  `12.6→12,6`. Нет id → «Продукт не найден».
- **Навигация:** `ProductsKey`, `ProductDetailKey(productId: Long)`; пункт шторки
  **«База продуктов»** (после «Новый рецепт», `under = StartKey`); ветки `entry<ProductsKey>
  → ProductsSearchScreen(onProductClick → backStack.add(ProductDetailKey))` и
  `entry<ProductDetailKey> → ProductDetailScreen(productId, onBackClick → removeLastOrNull)`.
- **Замечено на устройстве:** `adb input text` падает на кириллице (NPE в InputShellCommand) —
  проверять поиск можно латиницей («savoiardi» → «Печенье Savoiardi Classic», «mil» —
  длинная выдача). С клавиатуры на телефоне — работает и кириллица (не проверено вручную).
- **APK:** 17 521 748 байт (было ~15.3 МБ) — растёт на 6 МБ из-за базы в assets.
- **Тесты:** 119 (без новых; ProductsDb не тестировался)).

## Экраны

### «Старт» (`StartScreen.kt`)
- Стартовый экран приложения; **без шапки и дровера**, на градиенте.
- **Карточки-подложки на весь экран НЕТ** — элементы лежат прямо на градиенте
  (`statusBarsPadding()` + `navigationBarsPadding()` + `padding(horizontal = ScreenPadding)`
  у самой `Column`, выравнивание `CenterHorizontally`). См. «История откатов».
- Сверху **карточка логотипа** (`ScCard` размером `StartLogoSize` = 228 dp; логотип
  `sclogosolid` заливает её полностью и обрезан тем же радиусом, `ContentScale.Crop`),
  над ней `StartLogoTop` = 48 dp, под ней — подпись-слова `StartTagline`
  (примерно «Твоя кухня -» / «твои правила» — текст меняется руками в `StartTagline`) —
  раздельно между `StartTaglineTop` (32 dp) и `StartTaglineBottom` (44 dp), стиль `ScText.main`
  цветом `onSurfaceVariant`, по центру (каждое слово — свой `Text`, `maxLines = 1`, чтобы перенос не ломал фразу);
- две `ScPressSurface`-кнопки шириной `StartButtonMaxWidth` = 280 dp по центру:
  «База рецептов», «Новый рецепт», текст `ScText.listPositions` (как название рецепта в выдаче);
  кнопки «Опции» на старте нет — она осталась только в шторке меню;
- в самом низу — штамп [ScStamp]: подпись `ANVstudio.SmallyCook` и год `2025–<текущий>` (см. «Компоненты»),
  почти вплотную к нижнему краю (фикс. `StartFooterBottom` — иначе его выдавливает за экран).
- **Средняя кнопка — «Новый рецепт»** (была «Рецепт» — последний открытый; убрали):
  то же действие, что пункт шторки `DrawerEntry(RecipeEditorKey(), "Новый рецепт", under = RecipeBaseKey)`.
  `lastRecipeId` в DataStore остался (кнопки под него на старте больше нет), `lastRecipe` в `App` удалён.
  «База рецептов» → `RecipeBaseKey`; `backStack.clear()` — разделы «равны».
- **Статистика авторской базы на старте** — `AuthorStats` (sealed, 3 состояния), под кнопками
  (`ScText.main`, `onSurfaceVariant`, `StartStatsTop` = 28 dp, `StartStatsLineGap` = 2 dp):
  - `AuthorStats.Fresh(newCount, changedCount, removedCount)` — проверка нашла новости: шапка
    «Авторская база:» (статичная) и строки «Новых  N» / «Изменённых  M» / (если > 0)
    «Удалённых  N». В `Fresh` идёт, когда `added > 0 || changed > 0 || removed > 0`;
  - `AuthorStats.Unchanged(totalCount)` — новостей нет: две строки — «Всего рецептов: N»
    (число **всех** живых рецептов в локальной базе — `recipes.count { !it.isDeleted }`)
    и «Авторская база актуальна»;
  - `AuthorStats.NoConnection` — связаться не удалось (нет сети, таймаут, сервер ответил не 200,
    ответ не похож на базу, CSV не разобрался): одна строка «Нет связи с сервером».
  Цифры — из тихой проверки в `App`: `LaunchedEffect(recipesRepository)` → `AuthorBase.download()` →
  `RecipeRepository.check(csv)` → `startStats = …`; без записи в базу, без окон и без снекбаров,
  только раз за запуск. Пока проверка идёт (`startStats = null`) — на том же месте
  строка «Проверяю авторскую базу…», так что место под статистику есть с самого начала.
  Проверено на устройстве: «Проверяю…» → «Новых авторских: N» / «Изменённых авторских: M».

### Метка «новый» / «изменён» на карточке выдачи

- Метки ставятся **только рецептам из авторской базы** (кнопка «Загрузить авторскую
  базу»). Файловая загрузка («Загрузить базу») и база из ассета меток не ставят:
  свой бэкап пользователь и так знает.
  - `новый` — рецепт появился в базе впервые (`MergeResult.addedIds`);
  - `изменён` — был в базе, но содержимое переписано (`MergeResult.changedIds`).
- Обе метки — `ScListItem.badge`, `ScText.caption`, `onSurfaceVariant`, справа вверху
  (`ListItemBadgePaddingEnd/Top`). Ширина метки измеряется `TextMeasurer` в `ScListItem`
  (слова разной длины), и заголовок отнимает её + `ListItemBadgeGap`.
- Снимаются при **первом открытии** рецепта (`onRecipeClick` → `markRecipeSeen`), а также
  при удалении; при «Очистке базы» — `clearRecipeMarks`. Хранятся в DataStore —
  переживают перезапуск.
- Логика приоритета (`syncAuthorMarks`): `newSet = (было new + added) ∩ present − changed`,
  `changedSet = (было changed + changed) ∩ present − newSet`. То есть если рецепт
  был «новым» (не открыт) и ещё раз изменился — остаётся «новым»; «новый» сильнее
  «изменённого». id, которых в базе нет, из меток выпадают.
- App: `recordAuthorMarks(result)` вызывается только в тихой синхронизации
  авторской базы (и в файловой `import` — ничего: файл меток не ставит).

### «База рецептов» (`RecipeBaseScreen.kt`)
- `ScTopAppBar("База рецептов", onMenuClick, note = "ASM", noteIcon = плюс/минус, onNoteClick = ...)` —
  в шапке **нет «+»** (переехал в FAB), а вместо него — **переключатель авторских рецептов**:
  `База рецептов + ASM` (видны, по умолчанию) ↔ `База рецептов − ASM` (только своё).
  Знак — глиф `sc_ic_add`/`sc_ic_minus` (24 dp, `TopBarNoteIconSize`), `ScText.screenTitle`,
  чёрный (`onSurface`), сидит на базовой линии; нажатие — вся группа «глиф + ASM»
  (`scPressArea`, без рипла). Значение — `showAsm` в DataStore (`onShowAsmChange`).
  ASM — **дополнение**, не фильтр: категория и поиск действуют на всё вместе.
- Справа в шапке — иконка **справки** (`sc_ic_info`, `ScTopBarAction`) → `ScDialog`
  с заголовком «Как пользоваться базой» и текстом `BASE_HELP` (`.copy(textAlign = TextAlign.Justify)`).
  Кнопок в диалоге нет: закрывается тапом снаружи / системным «назад».
- **Новый рецепт** — кирпичная круглая **FAB** (`AddRecipeFab`, `ScFabContainer`, `sc_ic_add`) —
  вместо прежнего «+» в шапке; внизу списка — `Spacer(FabScrollGap)`.
- **Поиск и выбор категории — в той же панели, что и заголовок** (слот `content` у `ScTopAppBar`). Поиск — `ScTextField`, placeholder **«название или категория»**, `textStyle = ScText.listPositions`; ищет по чистому `title` и по категории.
- **Категория вместо чипов** — компонент `CategorySelectRow`: строка «Категория:» (`onSurfaceVariant`) + выбранное значение (`onSurface`, `weight(1f)`, `Ellipsis`) в `Row`, тап по всей строке (`scPressArea`) → `ScDialog` «Категория» со списком `RecipeCategories` (кнопки `ScPressSurface`, выбранная `selected`). Список: `AllCategories` первой строкой («Все»).
- `LazyColumn` из `ScListItem` — `title = recipe.displayTitle` (у авторского дорисовывается
  ` (asm)`), `badge` — «новый»/«изменён» по `newIds`/`changedIds` (см. «Метка»),
  `key = { it.id }`; зазор между карточками — **`ScDimens.ListItemGap`**
  (свой токен, не общий `ItemGap`); `onClick` → экран рецепта.
- Фильтрация: категория + поиск + `byAuthor = showAsm || !recipe.isAuthorRecipe`.
  **Поиск — только по названию** (по категории убрали: «че» находило всю «Прочее»);
  когда в поиске появляется текст — категория сама сбрасывается на «Все». Поиск идёт по
  всей базе. Пустое состояние — «Ничего не найдено».

### «Опции» (`OptionsScreen.kt`)

**Порядок карточек**: Размер текста → Тёмная тема → База рецептов → Авторский режим.

- `ScTopAppBar("Опции", onMenuClick)`.
- Карточка «Размер текста» (`CardHeading` = `ScText.screenTitle`) + три `OptionButton` —
  **глиф `sc_ic_format_size` разного размера** (18 / 24 / 30 dp — `TextScaleStep.iconSize`),
  «увеличивающаяся буква» сама говорит «маленький / средний / большой текст»; слов «−15 /
  Норм / +15» в UI больше нет (`label` в enum — только документация). Высота кнопки одна
  у всех — `ScDimens.OptionButtonHeight` (44 dp, по средней ступени), вертикальные
  `ButtonPaddingV` у неё не задаются. Выбранная — акцентная (`ScPressedContainer`).
- Карточка-шутка **«Тёмная тема»**: просто текст — «А нет никакой тёмной темы в приложении -
  нефиг лазить на кухне по ночам!», `ScText.main`.
- Карточка «База рецептов»: под заголовком — две строки-счётчика **«Своих рецептов: N»**
  и **«Авторских рецептов: M»** (`CounterLine`, `ScText.main`,
  `onSurfaceVariant`; числа — `recipes.count { isAuthorRecipe }` из `App`,
  передаются как `ownCount`/`authorCount: Int?`), затем две кнопки «Выгрузить базу» /
  «Загрузить базу», внизу — `Посл. сохр.: dd.MM.yyyy HH:mm`.
  Склонения у счётчиков нет — форма всегда одна («Своих рецептов: 1»).
- Карточка **«Авторские рецепты»** — в ней теперь **одна кнопка «Обновить ссылку»**.
  Кнопок «Проверить новые» / «Загрузить авторскую базу» больше нет: синхронизация
  автоматическая (см. ниже). `AuthorBaseBusy`, `checkLabel`, `lastSyncLabel` удалены.
- **Тихая синхронизация при запуске** (`App.kt`):
  `LaunchedEffect(recipesRepository, authorBaseAttempt, authorBaseUrl)` →
  `AuthorBase.download(authorBaseUrl)` → `recipesRepository.import(csv)` →
  `settings.setLastAuthorSyncAt(...)` → `recordAuthorMarks(result)` → `startStats`.
  **Один раз за запуск, с записью в базу.** Правила слияния — прежние: авторская
  база сильнее устройства (удалённое автором пропадает), свои рецепты не трогаются,
  метки «новый»/«изменён» ставятся. Отдельных окон нет — ответ идёт в строки
  статистики на старте (`AuthorStats.Fresh` / `Unchanged` / `NoConnection`).
- **`authorBaseUrl` — в ключах `LaunchedEffect`** (важно): `authorBaseId` приходит из
  DataStore асинхронно (`collectAsState(initial = null)`), и на первом кадре id ещё
  null → URL = зашитый `AUTHOR_BASE_URL`. Без URL в ключах синхронизация уходила по
  **старому** id и не перезапускалась, когда настройка доезжала. Нашли на устройстве:
  с несуществующим id в настройках старт всё равно говорил «Авторская база актуальна».
- **Кнопка «Повторить» на старте** (`StartScreen.kt`, `StatusLineWithRetry`):
  `Row` с надписью и круглой кнопкой `sc_ic_refresh` (`ScPressSurface`,
  `RoundedCornerShape(StartRetryRadius)`, `contentDescription = "Повторить"`).
  Показывается в двух ветках: `NoConnection` («Нет связи с сервером») и
  `NotFound` («Файл не найден»). Зазор — `ScDimens.StartRetryGap` = 10 dp (было 2 —
  кнопка липла к тексту). Нажатие: `retryAuthorBase` → `authorBaseAttempt++`
  (счётчик в ключе `LaunchedEffect` → блок перезапускается).
  Проверено: «Проверяю авторскую базу…» → «Нет связи с сервером» / «Файл не найден».
- **Типы отказа** (`AuthorBase.AuthorBaseException(message, notFound)`): 404 →
  `notFound = true` и сообщение «файл не найден»; прочие коды — «сервер ответил N»;
  таймаут — «сервер не ответил»; `IOException` — «нет связи». `App.kt` в
  обработчике ошибки смотрит `notFound`: `AuthorStats.NotFound` («Файл не найден»)
  против `AuthorStats.NoConnection` («Нет связи с сервером»).
- **Ссылка на авторскую базу** — Google Диск: `.../file/d/<id>/view` отдаёт HTML,
  поэтому в коде прямая `https://drive.google.com/uc?export=download&id=...`
  (редирект на `drive.usercontent.google.com` следует `HttpURLConnection` сам).
  **Текущий id: `1fkZzgNZq8jV23agUiZJeyyetanvBJ3vn`** (62 046 байт, 31 рецепт, все `asm`,
  формат = наш CSV с маркерами `\n`). Старый `1nguRt99sxA3F7tBNVPkrBmAyou7VpWd-`
  больше не используется (был испорченный). **`INTERNET` в манифесте** — единственное
  разрешение, которое понадобилось.
  **Грабли (важно):** Диск на закрытую ссылку / квоту отдаёт HTML — отбивается
  `RecipeCsv.looksLikeBase` (в шапке есть все колонки, порядок не важен). **При замене
  файла на Диске — „Общий доступ → Все, у кого есть ссылка → Читатель“**, иначе
  приходит страница входа (`text/html`), а не CSV; также может смениться id — тогда
  человек вводит новую ссылку кнопкой «Обновить ссылку» (см. ниже). Проверка — открыть
  ссылку в инкогнито: должен качаться CSV.
  Слияние по `id`: правка авторского рецепта с телефона будет переписана сетью,
  а локально удалённый asm-рецепт вернётся.
- **Кнопка «Обновить ссылку»** (в карточке «Авторские рецепты»): открывает `ScDialog`
  с полем ввода ссылки и кнопками «Обновить» / «Отмена»
  (`confirmEnabled = linkValue.isNotBlank()`). Поясняющего текста нет — только заголовок
  «Новая ссылка на базу», поле и кнопки.
  - **Принимается любая ссылка** (`authorBaseUrlFromLink(link)` в `data/AuthorBase.kt`):
    ссылку Google Диска переводит в прямую `uc?export=download&id=…` (понимает
    `/file/d/<id>/view…`, `/d/<id>/…`, `uc?...&id=<id>`, `open?id=<id>`, голый id),
    а **любой прочий URL отдаёт как есть** — база это просто CSV, может лежать на
    любом хостинге (GitHub, свой сервер). `null` — только пустая строка
    (`report("Пустая ссылка")`). Привязки к формату Диска больше нет.
  - **Хранится готовый URL**, а не id: `authorBaseUrl` / `setAuthorBaseUrl(url)`
    (ключ `author_base_url` — переименовали с `author_base_id`; старое значение
    потеряется, у кого было — вбьёт заново; мусорный ключ чистить не стали).
    `App.kt`: `authorBaseUrl = setting ?: AUTHOR_BASE_URL` → в `AuthorBase.download(url)`.
  - После смены ссылки синхронизация перезапускается сама (URL в ключах
    `LaunchedEffect`), вывод — `report("Ссылка обновлена")`.
  - Проверено на устройстве: вставка `/file/d/<id>/view` → в DataStore лёг
    `uc?export=download&id=<id>`; со ссылкой-пустышкой (`1AAAA…`) старт сказал
    «Файл не найден»; с нормальной — «Всего рецептов: 31» + «Авторская база актуальна».
  - **Грабли (клавиатура):** при открытом IME диалог съезжает вверх, и `adb input tap`
    по прежним координатам бьёт мимо («Отмена»). Брать координаты из свежего `ui_state`
    либо жать кнопку руками.
  - Тесты — `AuthorBaseLinkTest` (9 тестов: формы Диска → прямая, любой URL как есть,
    пробелы, пустая строка → null, round-trip).
- `databaseStatus: DatabaseStatus?` — уведомление `ScNoticeDialog` (сообщение + кнопка «OK»), ключ `id`.
- **Карточка «Авторский режим»**: пока `authorMode = false` — `ScTextField` (пароль,
  `KeyboardType.Password`) + кнопка «Войти»; при верном пароле (`AuthorPassword.isAuthorPassword`)
  → `setAuthorMode(true)` + уведомление «Режим автора включён», иначе — «Неверный пароль».
  Когда режим включён — строка «Режим автора включён» и кнопка **«Выйти»** → два диалога
  (`LogoutStep`): «Выйти из авторского режима?» → «Точно не автор?» → `onAuthorLogout`
  (`setAuthorMode(false)` + «Авторский режим выключен»).
  Поле пароля чистится при включении (`LaunchedEffect(authorMode)`) и при выходе.
  Параметры: `authorMode: Boolean`, `onAuthorPassword: (String) -> Unit`,
  `onAuthorLogout: () -> Unit` (± `OptionsDestination`).
  - **Карточка «Очистка базы»** (последняя в «Опциях», после «Авторского режима»):
  строка «Все рецепты будут удалены из базы.» + кнопка «Очистить базу». По нажатию —
  **двойное подтверждение**, как у удаления рецепта (`ClearStep { None, First, Second }`,
  приватный enum в `OptionsScreen.kt`): первый `ScDialog` «Очистить базу?» → «Очистить» /
  «Отмена» (переводит на `Second`, а не чистит), второй — «Точно очистить?» /
  «База будет очищена окончательно: все рецепты пропадут.» / «Точно очистить» / «Отмена» →
  `onClearDatabase()`. Шаг живёт в `clearStep` (`remember` в `OptionsScreen`).
  Сама очистка — `App.clearDatabase` → `RecipeRepository.clear()`: файл переписывается
  одной шапкой (`RecipeCsv.encode(emptyList())`, valid пустая база), `recipes` пустеет,
  сбрасываются `lastRecipeId` и метки (`clearRecipeMarks()`);
  уведомление «База очищена» / «База и так пуста». Параметр `onClearDatabase: () -> Unit`.
  В `ScBaseAssetTest` пустой ассет не пройдёт (тест хочет непустой) — для пустой сборки
  тесты не гонять; в `RecipeCsvTest` есть тест «encode(emptyList) → BOM + шапка →
  decode = пусто».

### Авторский режим (авторские рецепты)

- **Пароль автора** — константа SHA-256 в `data/AuthorPassword.kt` (сам пароль в APK не лежит,
  только хеш); `isAuthorPassword(input)` сравнивает `sha256Hex(input)`. Ввод — в «Опциях».
  Это **переключатель для себя, не защита от взломщика** (так в KDoc).
- **`authorMode: Boolean`** (DataStore) живёт `App.kt` → `OptionsDestination`, `RecipeDetailDestination`,
  `recipesRepository.add(author = authorMode)`, `update(..., authorMode)`, `delete(..., authorMode)`.
- **Кто что правит** — одна функция `Recipe.canModify(authorMode)` (`Recipe.kt`):
  `!isAuthorRecipe || authorMode`. Ей пользуются и экран (карандаш/корзина), и репозиторий.
  Своё — всегда; авторское — только в авторском режиме; пользователь авторское лишь копирует.
- **Новый рецепт в авторском режиме** получает `author = true` (→ колонка «Автор» = `asm`).
- **Копия** (`RecipeDraft.copyOf`) — всегда пользовательская: `author = false`, `id = null`,
  с названия снимается `(asm)`, дописывается « (копия)».
- **Запрет `(asm)` в названии при сохранении**: `RecipeDraft.hasAuthorSuffix` →
  `toRecipe()` = `null` («Сохранить» не даст). Ловит в любом регистре **и кириллическими
  двойниками**: `а`→a, `с`→s (не c!), `м`→m (`normalizeAuthorSuffix`).
- **`RecipeRepository`**: `add(recipe, author)` выдаёт `newRecipeId()`; `update`/`delete` отказывают,
  если `!canModify(authorMode)`. `update` также требует `recipe.id == originalId` (id не меняется).
- `lastRecipeId` теперь хранит настоящий **id** (не название); при переименовании рецепта id не теряется.
  В `App.kt` после `add` id нового рецепта берётся из `recipesRepository.recipes.value.lastOrNull().id`.
- Тесты: `RecipeCsvTest` (колонки id/Автор, round-trip), `RecipeMergeTest` (слияние по id,
  одинаковое название ≠ один рецепт), `RecipeDraftTest` (суффикс в любом регистре/двойники,
  копия снимает авторство), `RecipePermissionTest` (`canModify`), `ScBaseAssetTest`.

### «Рецепт» (`RecipeDetailScreen.kt`)
- `ScTopAppBar(title = "Рецепт", onBackClick, note = if (state.isScaled) "пересчитан")` — в шапке **название экрана** («Рецепт», `screenTitle`), а не название рецепта.
- **Название рецепта — отдельная `ScCard` под шапкой**, стиль `ScText.recipeTitle` (26 sp ExtraBold, tracking -1),
  текст — `recipe.displayTitle` (у авторского справа ` (asm)`).
- **Справа в шапке — `ScTopBarAction`** (после `TopBarGap()`), слева направо:
  **Редактировать рецепт** (`sc_ic_edit`, только если `recipe.canModify(authorMode)`) →
  `backStack.add(RecipeEditorKey(key.recipeId))` — правка поверх «Рецепта», назад → «Рецепт» с новыми данными;
  **Копировать рецепт** (`sc_ic_copy`) → диалог «Копировать рецепт?» (кнопки «Копировать» / «Отмена»)
  → `backStack.add(RecipeEditorKey(copyOf = key.recipeId))` — редактор нового рецепта с «(копия)» в имени;
  **Поделиться рецептом** (`sc_ic_share`) → `onShareClick` (заглушка);
  **Удалить рецепт** (`sc_ic_delete`, тоже только по `canModify`) → **двойное подтверждение**: «Удалить рецепт?»
  («Удалить» / «Отмена») → «Точно удалить?» («Точно удалить» / «Отмена») →
  `RecipeRepository.delete(recipe.id, authorMode)` + `backStack.removeLastOrNull()`; состояние —
  `DeleteStep { None, First, Second }`.
  Удаление пишет файл базы сразу и необратимо. Копирование — `confirmCopy` → `onCopyClick`.
- В диалогах показывается `recipe.displayTitle`.
- Список ингредиентов — **одна `ScCard`**, строки `IngredientRow` разделены
  пунктирным `ScDashedDivider` (`startInset = IngredientDividerStart`,
  `endInset = IngredientDividerEnd`; было — приватная `IngredientDivider`), без фейда.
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
| Новый | `RecipeEditorKey()` | пустая | «Новый рецепт» | `add(recipe, author = authorMode)` |
| Правка | `RecipeEditorKey(recipeId)` | `RecipeDraft.from(recipe)` | «Редактировать рецепт» | `update(id, recipe, authorMode)` |
| Копия | `RecipeEditorKey(copyOf = id)` | `RecipeDraft.copyOf(recipe)` | «Новый рецепт» | `add()` (копия всегда своя) |

Форма: название, категория чипами, список ингредиентов, описание.
Вход: меню «Новый рецепт» (`DrawerEntry(RecipeEditorKey(), under = RecipeBaseKey)` — стек `[База, Редактор]`,
назад → база), **FAB «Новый рецепт» на базе** (`backStack.add(RecipeEditorKey())`), карандаш на «Рецепте»
(`backStack.add(RecipeEditorKey(key.recipeId))`), иконка копирования на «Рецепте»
(`backStack.add(RecipeEditorKey(copyOf = key.recipeId))`).

- Состояние — `RecipeDraft` / `IngredientDraft` (`ui/model/RecipeDraft.kt`): сырые строки.
  `toRecipe()` — строгая проверка: название (**без `(asm)`**, см. «Авторский режим»), категория,
  описание и **каждая** строка ингредиента (имя + положительная граммовка). `canSave`, `isPristine`.
  В черновике также `id` (null у нового; при правке — id рецепта) и `author` (не видно в форме).
- `RecipeDraft.from(recipe)` — префилл из рецепта (для правки), тянет `id` и `author`.
- `RecipeDraft.copyOf(recipe)` — префилл + к имени дописано « (копия)»; `id = null`, `author = false`,
  с названия снимается `(asm)` — копия всегда пользовательская; сохранение → `add()`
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
- Ингредиенты — одна `ScCard`, строки `EditorIngredientRow` разделены **тем же пунктиром**, что на «Рецепте» (`ScDashedDivider` с `IngredientDividerStart/End`; своя копия `EditorIngredientDivider` удалена):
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
  `ImplicitBlurOnImeHide(imeVisible) { focusManager.clearFocus() }` — когда клавиатура ушла
  (смахнули, «назад»), фокус снимается; перед этим ждёт 120 мс (`IME_HIDE_SETTLE_MILLIS`)
  и перепроверяет `imeVisible` (`rememberUpdatedState`) — при переходе с поля на поле
  клавиатура «мигает» на кадр, и без задержки фокус слетал бы (приходилось тапать дважды).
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
- Окно — **`Modifier.scFieldWindow()`** (в `ScElevation.kt`): `background(ScInputBackground, InputFieldRadius)` +
  `innerShadow` + `padding(FieldInnerPaddingH/V)`. Одно определение на ВСЕ поля ввода приложения
  (и `ScTextField`, и поле описания в редакторе со своим `BasicTextField`). Крутить токены —
  меняются оба.
- **Внутренняя тень — «прорезанное» окно** (`Modifier.innerShadow` из `androidx.compose.ui.draw`,
  есть в Compose UI 1.13.1; в 1.10.4 — только `dropShadow`): поле выглядит углублением в
  поверхности — тень идёт изнутри по верхнему левому краю белого окна. **Порядок в цепочке
  критичен:** сначала `background`, потом `innerShadow` — рисует поверх всего уже
  нарисованного, поэтому фон должен быть ПОД ним (иначе белое окно закрашивает тень).
  Токены в `ScDimens`: `FieldInnerShadowRadius` (3 dp), `FieldInnerShadowOffsetX` (1 dp),
  `FieldInnerShadowOffsetY` (2 dp), `FIELD_INNER_SHADOW_ALPHA` (0.7f, `const val` — с КАПСОМ по
  конвенции), `color = Color.Black`. Занят `block`-перегрузка (`innerShadow(shape) { ... }`).
- Параметры: `value`/`onValueChange`, `placeholder` (цвет `placeholderColor`, дефолт —
  токен `ScPlaceholder` = `#B4B4B4`), `placeholderStyle` (роль текста подсказки; по
  умолчанию — как `textStyle`), `textStyle`, `singleLine`, `maxLines`, `enabled`,
  `height`, `keyboardType` (дефолт `Text`), `contentDescription`.
- **Как рисуется подсказка:** в `BasicTextField` идёт **настоящее** `value`,
  подсказку рисует `decorationBox` обычным `Text`
  (`(placeholderStyle ?: textStyle).copy(color = placeholderColor)`). Раньше подсказка
  шла в `value` с `readOnly = true` — и при фокусе в тот же кадр переключались `readOnly`
  и `value`: для `BasicTextField` это перезапуск состояния ввода (клавиатура «моргала»).
  Важно: для идентичного вида в диалоге граммовки `textStyle` = `placeholderStyle` =
  `ScText.listPositions` (одна роль — как в поиске на «Базе рецептов»).
- **Фокус:** `onFocusChanged` → `focused`; плейсхолдер виден только когда
  `value.isEmpty() && !focused` (как у M3-поля).
- Связь с `ScKeyboardOptions` — внутри компонента (автозамены/орфографии нет) —
  **на каждом поле ввода** приложения; отдельные вызовы его больше не передают.
- Исключение — поле описания в редакторе: у него свой `BasicTextField(value: TextFieldValue)`
  (нужен `onTextLayout` для курсора), но то же окно `scFieldWindow()`, `ScPlaceholder` и скрытие
  подсказки по фокусу.

### Текст полей — без проверки орфографии, `ScKeyboardOptions` (`ScElevation.kt`)
- `val ScKeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)` — **на каждом поле ввода**
  (база/поиск, AmountDialog, а также все поля редактора: `copy(keyboardType = KeyboardType.Decimal)` у граммовки).
  С появлением `ScTextField` его передаёт сам компонент (в `ScTextField` параметр `keyboardType`).
- В Compose **нет API** для системного spell-check (проверено по исходникам `ui`/`foundation`/`material3`),
  поэтому подчёркивание отключается только в системе: Настройки → Список клавиатур → Проверка орфографии.

### «База рецептов» — «+» в шапке
- Прежний «+» в шапке `ScTopBarAction`-ом — **убран**: новый рецепт теперь кирпичная круглая FAB
  `AddRecipeFab` внизу списка (`ScFabContainer`, `sc_ic_add`), как «Сброс» на «Рецепте».
  Место в шапке занял переключатель `+ ASM / − ASM` и иконка справки `sc_ic_info`.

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
- **Опции**: шапка/заголовки карточек `screenTitle`; кнопки/подписи/уведомления — `main`.
- **Старт**: кнопки `listPositions`, подпись `caption`, статистика `main` + `onSurfaceVariant`.
- **Drawer**: «Меню» — `screenTitle`, пункты — `scListItem` (`listPositions`).
## Тесты / сборка / CI

- `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest` — **104 юнит-теста**, зелёные:
  `RecipeCsvTest`, `RecipeMergeTest`, `RecipeScalerTest`, `RecipeDraftTest`, `RecipePermissionTest`,
  `RecipeCountsTest`, `RecipeShareTest`, `RecipeShareParseTest`, `TrashModelTest`,
  `AuthorDeletedMergeTest`, `StampTextTest` (+ `ExampleUnitTest`).
  `ScBaseAssetTest` **удалён** (вместе с `assets/sc_base.csv`).
  `RecipeCountsTest` — согласование слова «рецепт» (`pluralRecipes`) для строки
  «Проверено: 28 рецептов, новых нет»; счётчики в карточке базы без склонения.
  `RecipeMergeTest` — плюс проверка `addedIds` (только новые) и `changedIds` (изменённые).
  В `RecipeCsvTest` — колонки `id`/`Автор`, fill-down, round-trip, ошибки формата,
  а также **дубль `id`** (рецепт сдублирован вручную): блок с повторным `id` пропускается
  целиком, актуальным остаётся первый; ингредиенты не задваиваются и не перетекают в следующий рецепт
  (`skippingDuplicate` в `decode`).
  В `RecipeMergeTest` — слияние по `id`, «одинаковое название ≠ один рецепт».
  В `RecipeDraftTest` — `from`/`toRecipe` (round-trip), `copyOf` (копия теряет авторство, снимает `(asm)`),
  запрет `(asm)` в названии (любой регистр + кириллические двойники).
  `RecipePermissionTest` — `canModify(authorMode)`.
  **`ScBaseAssetTest` удалён** (вместе с `assets/sc_base.csv` — ассет из APK убран, см. «После 385a726»).
- GitHub Actions: `.github/workflows/build.yml` — JDK 25, `android-actions/setup-android@v3` ставит `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools`; затем `assembleDebug` + `testDebugUnitTest`.
- Репозиторий: `https://github.com/Dutyplumber/SK.git`, ветка `main`, **публичный**. Правило защиты ветки создано, но владелец его обходит (push напрямую работает).

## Состояние git (на момент паузы)

- **Последние коммиты (в `origin/main`):**
  - `3e8de35` «Пробный справочник КБЖУ: база продуктов в assets, поиск и карточка
    продукта с КБЖУ» — 7 файлов (база 6,1 МБ + `ProductsDb.kt` + два экрана +
    правки `App.kt`, `Destination.kt`, `ScDrawer.kt`). Пробное: оценить базу глазами.
  - `1d7eec1` «Памятка: хеш 3a4a44b» — памятка.
  - `3a4a44b` «Толерантный CSV, однострочное описание, тихая синхронизация
    авторской базы, ссылка с проверкой, портрет и ширина в альбоме» — код (15 файлов,
    119 тестов) + удалён `TODO.md`.
  - В нём: толерантный `decode` (битая строка пропускается, `DecodeResult`/`brokenRows`),
    маркер `\n` в описании (`markLineBreaks`), тихая синхронизация авторской базы
    при старте (кнопок «Проверить новые»/«Загрузить авторскую базу» больше нет),
    кнопка «Повторить» при `NoConnection`, `AuthorStats.NotFound` на 404,
    `authorBaseUrlFromLink` (принимает любую ссылку, Диск → `uc?export=download`),
    показ текущей ссылки (“Сейчас: …”), `FLAG_KEEP_SCREEN_ON`,
    `screenOrientation="portrait"`, `ScreenMaxContentWidth` = 480 dp только в
    альбомной ориентации (портрет — на всю ширину).
  - До него — `b605a42` (памятка), `f1605c6` (памятка), `68f4dbb` «APK без рецептов»
    и `385a726` «Корзина насовсем…». Подробности — ниже.
- **Не закоммичено (на момент этой паузы):** база продуктов КБЖУ и пробные экраны —
  `assets/products.db`, `data/ProductsDb.kt`, `ui/screens/ProductsSearchScreen.kt`,
  `ui/screens/ProductDetailScreen.kt`, правки в `App.kt`, `Destination.kt`, `ScDrawer.kt`
  (пункт меню «База продуктов»). Это следующая работа: собрать и закоммитить.
- **Коммиты парные:** сначала код, потом отдельный «Памятка: хеш <код>» с этим файлом.
  В заголовке памятки — хеш того коммита, который она описывает; сам хеш памятки
  нигде не вписывать (он известен только после коммита — гонка).
- **`TODO.md` нет** — удалён по просьбе пользователя (была его личная памятка,
  что ещё сделать). Не создавать его заново. `.idea/deploymentTargetSelector.xml`
  и `deviceManager.xml` (таймстампы/настройки окна IDE) — не коммитить: это шум IDE.
- **Что было до `68f4dbb`** — см. ниже («Что нового после `25fa884`»).
  - **Ассет `assets/sc_base.csv` удалён.** Раньше ассет с 59 КБ рецептов (177 строк) ехал
    в каждом APK: `RecipeRepository.load()` копировал его в `filesDir` на первом запуске,
    и у нового пользователя рецепты заводились сами. Теперь `createEmptyBase()` (вместо
    `copyAsset()`) пишет `RecipeCsv.encode(emptyList())` — только шапка. Рецепты — только
    из «Загрузить базу», «Загрузить авторскую базу» или руками. `ScBaseAssetTest` удалён
    (-3 теста), `ASSET_NAME` удалён. В APK `assets/` пуст (проверено по zip).
  - **Откатили «Удалён в файле → в корзину»**: рецепт из файла с пометкой «Удалён»,
    которого нет в базе, теперь не берётся совсем (`skipped++`, ни в базу, ни в корзину).
    Тест — `deleted_in_file_is_not_added_to_the_user_base`.
  - **Выход из авторского режима**: в «Опциях» при `authorMode` — кнопка «Выйти» → два
    диалога (`LogoutStep`), `setAuthorMode(false)` + «Авторский режим выключен». Поле пароля
    чистится (`LaunchedEffect(authorMode)` + сброс при выходе).
  - **Спросили про APK**: debug-APK лежит в `app/build/outputs/apk/debug/app-debug.apk`
    (15 МБ). Release-подписи нет (`signingConfig` не настроен, keystore нет) —
    `assembleRelease` даст неподписанный APK. Для себя/друзей годится debug
    (без R8 — медленнее старт и больше памяти), для Play — нет.
- **Что нового после `25fa884`** (эта сессия, 107 тестов):
  - **Удаление из корзины насовсем**: `RecipeRepository.deleteForever(id)` — стирает запись
    из файла целиком, только если она в корзине (`isDeleted`); живой рецепт и неизвестный
    id не трогает. В `TrashScreen` тап по рецепту открывает `«Что сделать с рецептом?»`:
    `Восстановить` / `Удалить окончательно` / `Отмена` → второй диалог «Удалить окончательно?»
    с `Точно удалить` / `Отмена` (`TrashStep { None, Ask(recipe), Confirm(recipe) }`).
  - **Правила слияния переписаны** (`RecipeMerge.kt`). Авторская база сильнее устройства:
    авторский рецепт, которого нет в файле или который там «Удалён», пропадает у
    пользователя (`MergeResult.removed`); если у пользователя он был в корзине — тоже
    провожается. Свой рецепт пользователя файл не трогает никогда. Бэкап/файл сильнее
    удаления: рецепт в файле живой, а у пользователя в корзине — он **восстанавливается**,
    получает `added + addedIds`. «Удалён» из файла, рецепта в базе нет — **не берётся
    совсем** (`skipped++`, ни в базу, ни в корзину) — **откатили** (было: кладётся в корзину
    с датой из файла; выяснили: корзина — это то, что удалил сам пользователь, а не след
    чужого удаления). `MergeResult.removed` — в `mergeMessage` и `checkMessage` («, удалено: N»).
  - **Починен fill-down колонки «Удалён»** (`RecipeCsv.decode`): на новом `id` (`ownId.isNotEmpty`)
    сбрасываются `carriedTitle/Category/Description/Author/DeletedAt`. Раньше один удалённый
    рецепт в начале файла «заражал» пометкой все следующие — `decode` возвращал 32 удалённых
    из 32 и проверка авторской базы говорила «0 рецептов, новых нет». Тесты —
    `deleted_mark_does_not_leak_into_the_next_recipe` / `deleted_mark_stays_within_its_own_recipe`.
  - **Метки «новый»/«изменён»** ставятся только при загрузке **авторской** базы; снимаются
    только при открытии рецепта, удалении и «Очистить базу». Новичок из файла с пометкой
    «Удалён» метки не получает (`skipped`, не `added`). **Проверено, что `App.kt` при файловом
    импорте метки не трогает** (раньше туда ошибочно добавляли `clearRecipeMarks()` — убрали).
  - **Поиск по базе**: только по названию (по категории убрали — «че» находило всю
    категорию «Прочее»). Начал набирать — категория сама сбрасывается на «Все» (`onValueChange`
    в `RecipeBaseScreen`). Начало справки `BASE_HELP` — «Поиск ищет по названию рецепта».
  - **Авторский режим**: появился **выход**. В «Опциях» при `authorMode` под «Режим автора
    включён» — кнопка `Выйти` → два диалога (`LogoutStep`): «Выйти из авторского режима?» →
    «Точно не автор?» → `onAuthorLogout` → `settings.setAuthorMode(false)` +
    «Авторский режим выключен». После выхода свои asm-рецепты снова недоступны для правки.
    Поле пароля чистится: `LaunchedEffect(authorMode) { if (authorMode) password = "" }`
    и `password = ""` в подтверждении выхода (неверный пароль поле не трогает).
  - **Старт**: `AuthorStats.Fresh(newCount, changedCount, removedCount = 0)` — третья строка
    «Удалённых  N» (только если не ноль); в условие `Fresh` добавлен `result.removed > 0`.
    В `Unchanged` — две строки: «Всего рецептов: N» и «Авторская база актуальна».
  - **Шторка меню**: «Корзина» убрана из `ScDrawerEntries` и стоит отдельно — внизу шторки
    над штампом (`TrashDrawerEntry`, `Column(Alignment.BottomCenter)`).
  - **Поля ввода и клавиатура**: `ScTextField` больше не подсовывает подсказку в `value`
    (раньше `value = if (showPlaceholder) placeholder else value` + `readOnly = showPlaceholder` —
    при фокусе переключались `readOnly` и `value`, IME «моргал»): теперь `value` всегда
    настоящий, подсказку рисует `decorationBox` через `Text`. `ImplicitBlurOnImeHide` ждёт
    120 мс (`IME_HIDE_SETTLE_MILLIS`) и перепроверяет `imeVisible` через `rememberUpdatedState` —
    при переходе с поля на поле клавиатура «мигает» и фокус не слетает. Граммовка в редакторе:
    `keyboardType = KeyboardType.Decimal`.
  - **«Проверить новые»** больше не показывает окно «Проверяю новые рецепты…» (`report` убран) —
    ход показывают подпись кнопки «Проверяю…» и `AuthorBaseBusy`.
  - **Мелочи**: `TrashDialogButton` — `textAlign = TextAlign.Center`.
  - **Тесты**: 107 (`RecipeCsvTest` +2, `AuthorDeletedMergeTest` 4 новых, `TrashModelTest`
    `import_restores_a_deleted_recipe_from_the_backup`).
- **Предыдущий: `25fa884` «Корзина, шаринг рецепта, импорт из буфера, стартовая статистика»**
  (запушен вместе с памяткой `298bda2`). В нём — всё, что делалось после `940b32a` (32 файла, 101 тест):
  - **Корзина**: `Recipe.deletedAt` + `isDeleted`, колонка `Удалён` в CSV (необязательная
    при чтении — `OptionalColumns`), `TRASH_TTL_MILLIS` = 30 дней; `RecipeRepository.delete`
    ставит пометку, `restore` снимает, `purgeTrash` тихо чистит при запуске (`LaunchedEffect`
    рядом с `load()`); `TrashScreen`/`TrashKey` (`TrashDestination`) — экран без фильтров:
    список удалённых с подписями «Удалён dd.MM.yyyy» / «Удалится dd.MM.yyyy», тап → диалог
    «Восстановить рецепт?»; пункт «Корзина» в шторке; выдача/счётчики/статистика — без
    удалённых; диалог удаления на «Рецепте» стал один: «…помещён в корзину на месяц…».
  - **Шаринг**: `Recipe.shareText()` (`ui/model/RecipeShare.kt`), `Intent.ACTION_SEND` в `App`.
    `(asm)` в тексте остаётся (законно); категории в тексте нет.
    **Импорт из буфера**: `parseSharedRecipe` (`ui/model/RecipeShareParse.kt`), иконка
    `sc_ic_paste` в `actions` `ScTopAppBar` редактора (только у нового рецепта), `LocalClipboard`,
    диалог «Нечего вставлять»; диалоги «Авторский префикс в названии» и «Не выбрана категория».
  - **Старт**: статистика авторской базы (`AuthorStats`: `Fresh(new, changed)`, `Unchanged(total)`
    = «Всего рецептов: N» (все, кроме удалённых), `NoConnection`; пока проверка — «Проверяю авторскую
    базу…»), гамбургер меню (M3 `IconButton`), убраны кнопки «Опции» и «Рецепт» — средняя стала
    «Новый рецепт»; `StartTagline` — «Твоя кухня -» / «твои правила» (шрифт `ScText.screenTitle`).
  - **Уведомления**: `ScNoticeDialog(text, onClose)` в `ScDialog.kt` (одна кнопка «OK»);
    `ScSnackbar.kt` и токен `ScSnackbarContainer` удалены.
  - **Штамп**: две строки — `ANVstudio.SmallyCook` / `2025–<текущий год>` (`stampText()`,
    год из `Calendar`, не меньше 2025); `StampTextTest`.
  - **Шторка меню**: логотип без слова «Меню» (`DrawerLogoInset`), скругление `CardRadius`
    по правым углам (+`navigationBarsPadding()`), свайпа/ручки НЕТ (откатили); разделы открываются
    с `under = StartKey` (см. «Навигация»), панель «Новый рецепт» — `under = RecipeBaseKey`.
  - **Диалог «Не все поля заполнены»**: описание необязательно; при `(asm)` в названии — своё
    сообщение; отдельно «Не выбрана категория».
  - **Тихий бэкап**: `backupQuietly` в `App` — после `add`/`update` (не после удаления)
    перезаписывает `exportUri`, обновляет `lastExportAt`; ошибка → молча сбрасывает `exportUri`.
  - **Импорт/слияние** (см. «Состояние git» — правила переписаны): **бэкап сильнее удаления**
    (рецепт в файле живой, а у пользователя в корзине — восстанавливается); рецепт,
    помеченный «Удалён» в файле и отсутствующий в базе — кладётся в корзину с датой
    из файла (истёкший срок дочистит `purgeTrash`).
  - **CSV**: дубль `id` — блок пропускается целиком (`skippingDuplicate`); шапка с колонкой
    `Удалён`; ассет обновлён.
  - **Опции**: под счётчиками — строка «Всего рецептов: N» (сумма своих и авторских, без удалённых).
  - **Отступ**: `ListView`-списки (`RecipeBaseScreen`, `TrashScreen`) — `ListTopGap` = 14 dp
    сверху (`contentPadding` LazyColumn) — воздух от шапки до первой карточки.
  - **«Назад» из разделов**: разделы в шторке — `under = StartKey`, `openRecipeBase`/
    `openNewRecipe` кладут `StartKey` в начало стека → «назад» ведёт на «Старт».
- **Не закоммичено:** `CONTEXT.md` (эта памятка), `TODO.md`, `.idea/deploymentTargetSelector.xml`.
- **Предыдущий коммит: `940b32a` «Авторская база из сети, метки «новый»/«изменён»,
  очистка базы, общий снекбар»** (запушен).
- **В коммите `940b32a`:** всё, что делалось после `1b9124c`.
  - **`data/AuthorBase.kt`**: `AUTHOR_BASE_URL` + `download()` (HttpURLConnection, таймауты
    10/15 с, потолок 2 МБ, gzip); `INTERNET` в манифесте — единственное разрешение;
    `RecipeCsv.looksLikeBase` отбивает HTML вместо CSV; `SettingsRepository.lastAuthorSyncAt`.
  - **«Опции» — две карточки базы**: «База рецептов» (счётчики «Своих рецептов: N» /
    «Авторских рецептов: M» под заголовком, «Выгрузить базу» / «Загрузить базу»,
    «Посл. сохр.») и «Авторские рецепты» («Проверить новые» — `RecipeRepository.check`
    без записи; «Загрузить авторскую базу» — слияние с записью; строка результата
    проверки `checkLabel` над «Посл. обновл.»). Занятость обеих кнопок — `AuthorBaseBusy
    { None, Check, Download }`; `DatabaseButton(enabled)`, `ScPressLabel(enabled)`.
  - **«Очистка базы»** — последняя карточка, двойное подтверждение (`ClearStep`),
    `RecipeRepository.clear()`, сброс `lastRecipeId`/`checkLabel`/меток.
  - **Метки в выдаче** (только авторская база): «новый» (`MergeResult.addedIds`),
    «изменён» (`changedIds`); `ScListItem.badge` с измерением ширины `TextMeasurer`;
    DataStore `newRecipeIds` / `changedRecipeIds` (`syncAuthorMarks`, `markRecipeSeen`,
    `clearRecipeMarks`); старый ключ `unseen_recipe_ids` вычищается.
  - **`ScNoticeDialog`** — единое уведомление (бывший `ScSnackbar`): `ScDialog` + одна кнопка «OK»;
    `DatabaseStatus` гасится по `onDatabaseStatusShown(id)` (кнопка «OK» или тап снаружи), поэтому не
    всплывает при возврате на «Опции». `components/ScSnackbar.kt` и `ScSnackbarContainer` удалены.
  - **`ScDashedDivider`** — общий пунктир (удалены копии `IngredientDivider` и
    `EditorIngredientDivider`).
  - `CardPaddingH` = **12 dp** (было 25); `RecipeCounts.pluralRecipes` + `RecipeCountsTest`;
    тесты 76.
  - Проверено на устройстве: загрузка/проверка/очистка, метки «новый»/«изменён», снятие
    меток при открытии, перезапуск.
- **Не закоммичено (осознанно):** `TODO.md` (пользовательская памятка — сам разберётся)
  и `.idea/deploymentTargetSelector.xml` (таймстамп выбора устройства).
- **В коммите `1b9124c`:**
  - **системные панели** (статус-бар и навигация) — `SystemBarStyle.light(scrim, scrim)`;
    на API 29+ `Color.TRANSPARENT` (панель прозрачна, сквозь градиент), на 23–28 —
    `ScGradientTopLight` (светлая плашка), значки тёмные везде.
    В `MainActivity` больше нет константы `StatusBarColor`; импорт `ScGradientTopLight` + `toArgb()`;
  - **«Старт»**: карточка-подложка на весь экран **убрана** — элементы лежат прямо
    на градиенте (`padding(horizontal = ScreenPadding)`). Карточка логотипа осталась.
    Токен `StartCardPadding` удалён;
  - **штамп `ANVstudio.SmallyCook`** — общий компонент `components/ScStamp.kt`
    (константа `StampText`, обычное начертание, тон `ScStampInk` = `#E8E8E8`, сжатый lineHeight).
    Стоит на «Старте» и в подвале шторки меню (раньше — две разные вёрстки);
  - **шапка «Базы рецептов» = одна панель**: `ScTopAppBar` получил слот
    `content: @Composable ColumnScope.() -> Unit` — под заголовком лeжит поиск и выбор
    категории. Тень/фон/скругление переехали с `TopAppBar` на внешний `Column`
    (`TopAppBar` с `containerColor = Color.Transparent`), поэтому тень отбрасывается
    всей панелью сразу. Скругление снизу — `ScDimens.CardRadius` (8 dp) вместо 20 dp;
  - **тень шапки**: свои токены `ScElevationTopBar` (=8 dp) и `ScShadowLayersTopBar` (3 слоя),
    `scShadow(elevation, shape, alpha, layers)` — стопка слоёв, т.к. альфа уже 1f;
  - **категория — не чипы**, а строка «Категория:» + значение, тап → `ScDialog`
    со списком `RecipeCategories`. На «Базе рецептов» это `CategorySelectRow` (в панели),
    в **редакторе** — отдельная карточка `EditorCategoryCard` (`ScCard(onClick = ...)`).
    В редакторе не выбрана → серый плейсхолдер «Не выбрана»;
  - **фаска**: `scBevel(shape, lightAlpha, darkAlpha, width)` и параметры
    `ScPressSurface` (`bevelLightAlpha`, `bevelDarkAlpha`, `bevelWidth`); у кирпичных FAB
    свои `ScBevelWidthFab` (=4 dp), `ScBevelLightAlphaFab` (=0.5f), `ScBevelDarkAlphaFab` (=0.5f);
    серые — общие `ScBevelWidth` 3 dp / 0.5 / 0.1;
  - `ScDimens`: удалены `TopBarHeight` (в карточке шапки не нужен); `TopBarMarginV` удалён;
    `TopBarFadeHeight` удалялся и возвращался — **окончательно удалён** (затухание отменено).
  - **67 юнит-тестов** зелёные.

- **В коммите `d838178` «Авторский режим, id рецептов…»:**
  - **id рецепта** — новая колонка `id` (первая), 22-символьный base64url (`newRecipeId()`);
    `Recipe.id` больше не название; слияние (`mergeRecipes`) по `Recipe::id`;
  - **колонка `Автор`** (8-я): `asm`/пусто; `Recipe.author`, `isAuthorRecipe = author`,
    `displayTitle` (в данных названия чистые), `canModify(authorMode)`;
  - **ассет переделан**: 28 рецептов с `id`, чистыми названиями, `asm` в колонке;
  - **авторский режим**: `AuthorPassword.kt` (SHA-256), `authorMode` в DataStore,
    блок «Авторский» в «Опциях», `add/update/delete` с `authorMode`, карандаш/корзина
    видны только по `canModify`;
  - **база**: переключатель `+ ASM / − ASM` в шапке (`note` + `noteIcon` + `onNoteClick`),
    иконка справки `sc_ic_info` → `ScDialog` с текстом `BASE_HELP`, FAB `AddRecipeFab`
    вместо «+» в шапке, `ListItemGap`;
  - **поля**: `Modifier.innerShadow` (прорезанное окно, токены `FieldInnerShadow*`);
  - **`ScDialog`/`DialogText`/`DialogButtons`/`DialogTitle`/...** вынесены в `components/ScDialog.kt`;
  - **бевел** `Modifier.scBevel` (выпуклая фаска) у всех `ScCard`/`ScPressSurface` по умолчанию
    (исключения: логотип на «Старте», чекбокс);
  - **акцент** `ScPressedPeach` = `#E7D8D2` (молочный кирпич, 20% от `ScFabContainer`);
  - **поле ввода**: `Modifier.scFieldWindow()` (общее окно для `ScTextField` и описания);
  - **Опции**: «Размер текста» — глиф `sc_ic_format_size` 18/24/30 dp, `OptionButtonHeight`,
    карточка-шутка «Тёмная тема», порядок карточек: размер → тёмная → база → авторский;
    «Авторский» → «Авторский режим»;
  - **диалог «Не все поля заполнены»** — одна кнопка «Понятно» (`ScEditorDialog.dismiss`
    стал необязательным), текст «…описание, ингредиенты.»;
  - **67 юнит-тестов** зелёные (+`RecipePermissionTest`, новые в `RecipeCsvTest`/`RecipeMergeTest`/`RecipeDraftTest`).
- **Ранее:** коммит «Recipe editing and copying, own text field, Russian comments, warning cleanup»
  (`c463627`). До него — «Wix Madefor variable font, new text roles…» (`20e388d`):
  шрифт **Wix Madefor Display**, роли `RecipeTitle/ListPositions/Buttons/Main` (и `Heading` удалена), tracking,
  свои жирные иконки `sc_ic_*`, шапка «Рецепта» = «Рецепт» + карточка названия рецепта, описание Justify,
  плюсик в чекбоксе, `BackHandler`, `ScListItem` без subtitle/trailing, `ListItemPaddingV`, `ChipPaddingH` 15.
- **В коммите «Правка/копия рецепта + чистка»:**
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

- **Прозрачная шапка + затухание по альфе (`TopBarFade`, `ScTopBarContainer`)** — пробовали всей сессией:
  шапка `#D0D0D0` темнее фона, 40 dp градиента в прозрачность, растянутый список под шапку
  (`Scaffold` без верхнего padding + спейсер `TopBarHeight`). Итог: **откатили**, шапка снова
  стандартная `TopAppBar` с `surface` и тенью. Причины: (1) без разницы тонов затухание не видно,
  (2) даже видимое — «не прикольно», отказались в пользу классики, (3) список под шапкой
  требовал ручных отступов на каждом экране. Токены `TopBarFadeHeight` / `TopBarHeight` /
  `TopBarMarginV` / `ScTopBarContainer` **удалены**.
- **Шапка-карточка (`ScCard` вместо `TopAppBar`)** — пробовали на один заход: `ScCard` + `Row`
  вместо M3-панели. Не понравилось (заголовок липнет к иконке навигации) — вернули `TopAppBar`.
- **Скругление шапки со всех углов (как у карточки)** — пробовали `RoundedCornerShape(CardRadius)`
  на всех углах: визуально не заработало (M3 `TopAppBar` рисует фон на всю ширину экрана,
  углы не видны). Вернули `bottomStart/bottomEnd`; теперь там `CardRadius` = 8 dp.
- **Своя системная панель навигации / толстые значки** — обсудили и отказались: своя панель
  ломается на чужом устройстве (другая плотность, жесты, прошивка); толщина значков
  не в нашей власти. Только цвет: `SystemBarStyle.light/dark`.
- **Чипы категорий (`ScPressSurface` + `ScPressLabel`) на «Базе» и в редакторе** — заменены на строку
  «Категория:» + `ScDialog` со списком; у `UnitField` в редакторе тот же приём — «выпадающий список».
- **`dropShadow` / `innerShadow`** («анти-элевация» поля поиска, своя тень вместо платформенной) — не понравилось, откатили. Тени — только платформенный `Modifier.shadow`.
  (**Позже вернули `innerShadow` — но уже как «прорезанное окно» поля: `Modifier.innerShadow` стоит ПОСЛЕ `background`. И `innerShadow` есть только в Compose UI 1.13.1+; в 1.10.4 — только `dropShadow`.**)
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
- **Иконки** — свои `res/drawable/sc_ic_*.xml` (Material Symbols `wght700`, viewport 960, `group translateY=960`): `menu, arrow_back, add, delete, edit, share, refresh, close, check, copy, minus, info, format_size`; `ScTopBarAction` принимает `Painter`. Галочка/плюсик в чекбоксе — своя Canvas-рисованная (плюсик). Новую иконку брать с `fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/<имя>/wght700/24px.svg`. **Весов толще `wght700` в short-term раздаче нет (800/900 — 404), `FILL=1` для add/remove не меняет path.**
- **Шрифт** — `WixMadeforFamily` (вариативный `wght` 400..800, `FontVariation.weight`), max вес — ExtraBold 800 (Black нет). Вариант «пошибче» — только смена семейства (были Manrope 800, Nunito 900, Montserrat 900; Wix самый плотный по x-height).
- **Экран «Редактор»** — три режима: новый, правка, копия (см. «Редактор»). Карандаш и копирование на «Рецепте» подключены.
## Корзина (удалённые рецепты)

- **Удаление — пометка, а не стирание.** В CSV новая (необязательная при чтении) колонка
  `Удалён` — epoch millis удаления (`Recipe.deletedAt`, `Recipe.isDeleted`). Удалённый рецепт
  остаётся в `sc_base.csv` (и в выгрузке, и в тихом бэкапе) — поэтому случайное удаление есть
  откуда вернуть.
- `RecipeRepository.delete` ставит `deletedAt = now` (не `filterNot`); `restore(id)` снимает
  пометку; `purgeTrash(now)` тихо стирает из файла рецепты старше `TRASH_TTL_MILLIS` (30 дней) —
  вызывается в `LaunchedEffect(recipesRepository)` при запуске (рядом с `load()`).
- Выдача (`RecipeBaseScreen`), счётчики «Опций» и стартовая статистика исключают `isDeleted`.
- `mergeRecipes` (см. «Состояние git» — правила переписаны): **бэкап сильнее удаления** —
  живой рецепт из файла возвращает рецепт из корзины (`added`, в `addedIds`). **Авторская
  база сильнее устройства**: авторский рецепт, которого в файле нет или который там
  «Удалён», у пользователя пропадает (`MergeResult.removed`). Свой рецепт пользователя
  файл не трогает никогда.
- **Удалённый в самом файле** (`Recipe.isDeleted`, колонка «Удалён»): если рецепта в базе
  нет — **не берётся совсем** (`skipped++`, ни в базу, ни в корзину). Живую локальную
  авторскую запись — удаляет, свой рецепт пользователя не трогает.
  `AuthorDeletedMergeTest` (4 теста).
- **`TrashScreen` / `TrashKey`** — отдельный экран (без фильтров и поиска): список удалённых
  `ScListItem`; тап → диалог «Что сделать с рецептом?» с `Восстановить` / `Удалить окончательно` /
  `Отмена`; «Удалить окончательно» ведёт на переспрос `Точно удалить` → `deleteForever`.
  Пункт `Корзина` в шторке — отдельно от разделов, внизу над штампом (`TrashDrawerEntry`).
- CSV: `COL_DELETED = "Удалён"` последняя в `Columns`, `OptionalColumns` — файлы без неё
  читаются как раньше; шапка ассета обновлена. `TrashModelTest` (4 теста, итого 98).
- **«Назад» из разделов** вёл в пустой стек → выход на рабочий стол. Теперь разделы
  (`RecipeBaseKey`, `OptionsKey`, `TrashKey`) в шторке идут с `under = StartKey`, а
  `openRecipeBase`/`openNewRecipe` кладут `StartKey` в начало стека — «назад» с раздела
  ведёт на «Старт» (со «Старта» — выход из приложения, как и должно быть).
- **Шаринг рецепта** — сделано: `Recipe.shareText()` (`ui/model/RecipeShare.kt`) собирает текст
  «Название (asm при авторском)\n\nИнгредиенты:\n• Мука — 250 г …\n\nОписание»; в `App.kt`
  `onShareClick` → `Intent(ACTION_SEND)` (text/plain) + `Intent.createChooser`. Категории
  в тексте нет (намеренно). Пометка `(asm)` в шаринге остаётся — редактор сам не даст
  сохранить, пока её не снимут.
  - **Импорт** — `parseSharedRecipe(text): RecipeDraft` (`ui/model/RecipeShareParse.kt`):
    обратный разбор `shareText` (название, ингредиенты, описание; категория не заполняется,
    `(asm)` остаётся в названии). Кнопка ВСТАВИТЬ — иконка-действие справа в шапке редактора
    (`ScTopBarAction`, `sc_ic_paste`, только у нового рецепта, `actions` у `ScTopAppBar`): берёт текст
    из буфера (`LocalClipboard`), заменяет форму целиком; пустой буфер → диалог «Нечего вставлять».
    `RecipeShareTest` + `RecipeShareParseTest` (10 тестов).
- **Кнопка «Авторская база»** — сделана (см. «Опции»): качает CSV с Диска по постоянной ссылке
  и вливает слиянием. Теперь тихая, при запуске (см. «Тихая синхронизация»).
- **Авторское редактируется автором (режим автора), пользователь — только копирует.** Проверка — `canModify`.
- `LogoSize` в dp — логотип **не** масштабируется вместе с размером текста.
- Drawer: свайпа нет (сознательно), закрытие — по Back/скрим-тап.
- Выгрузка на Google Диск создаёт Google-документ, не CSV — поведение Drive, не наше.
- Ассета с рецептами нет (был `assets/sc_base.csv` — удалён): в APK рецептов больше не
  едет. Для проверки нужны настоящие данные (свои рецепты из выгрузки или авторская база).
  Чистый старт — `adb shell pm clear com.sc.app` (база создастся пустой).
- Устройство теперь по Wi-Fi может подключиться по **IP-транспорту** (`192.168.50.231:44509`),
  а не по TLS-серийнику — смотреть `adb devices -l`.

## Процесс работы (как мы делали)

- **Устройство пользователя — только SM-N770F (Wi-Fi)**, подключено по ADB
  по TLS-сериалу `adb-RF8NB1H33FV-HrRxdX._adb-tls-connect._tcp` (IP 192.168.50.231).
  Планшет SM-X626B (`R52Y40105MP`) — **не трогать** (просьба пользователя).
- Скриншоты: `adb shell screencap -p /sdcard/x.png` + `adb pull` — складывать
  в `.artifacts/.../scratch/`, затем `read_file` (картинка читается).
- UI проверяли через `ui_state` (дерево) — сверять bounds/тексты.
- **Грабли координат**: `ui_state`/`uiautomator` отдают главное окно в **810×1800**,
  а экран N770F — **1080×2400**, поэтому `adb shell input tap` ждёт координату из дерева,
  умноженную на **4/3**. **У диалогов (своё окно) пересчёт другой:** карточка диалога на
  скриншоте занимает x≈144..936, y по высоте ≈×1.33 от дампа — надёжнее вычислять центр
  по скриншоту (светлая карточка на затемнённом фоне), чем брать bounds из дампа.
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

