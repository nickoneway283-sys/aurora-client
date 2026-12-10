# Open Visual (Fabric 1.21.11)

Визуальная часть клиента: ClickGUI, HUD, уведомления и три пресета оформления.
Читов/модулей, дающих преимущество в игре, здесь нет — только интерфейс.

## Сборка
Нужны JDK 21 и Gradle (или откройте папку в IntelliJ IDEA — она сама подтянет Gradle).

    gradle wrapper --gradle-version 8.14   # один раз, если нет gradlew
    ./gradlew build                        # jar окажется в build/libs/
    ./gradlew runClient                    # запустить Minecraft для теста

Установка: положите jar вместе с Fabric API в папку `mods`.

## Управление
- **Right Shift** — открыть/закрыть ClickGUI (клавишу можно сменить в настройках управления)
- ЛКМ по модулю — вкл/выкл, ПКМ — настройки, СКМ — назначить бинд (DEL — снять)
- Стиль оформления: категория **Client → Interface → Style** (Nursultan / Rockstar / System DLC)

## Структура
- `render/Render2D` — скруглённые прямоугольники, градиенты, тени, контуры, градиентный текст
- `render/Theme` — пресеты стилей (цвета, радиус, вид ArrayList, контуры)
- `render/Animation` — сглаживание, не зависящее от FPS
- `module/impl/*` — HUD-модули (Watermark, ArrayList, Keystrokes, ArmorHud, Potions, Coordinates, Info, Interface)
- `gui/ClickGuiScreen` — окно с сайдбаром и карточками модулей, `gui/Notifications` — тосты

## Как добавить свой модуль
1. Создайте класс в `module/impl`, унаследуйте `Module`, добавьте настройки через `add(new Setting.Bool/Num/Mode(...))`.
2. Переопределите `onRender(DrawContext)` и/или `onTick()`.
3. Зарегистрируйте его в `ModuleManager.init()`.

## Что можно улучшить
- Кастомный шрифт (TTF → bitmap/font provider в ресурспаке), сейчас ванильный.
- Настоящий блюр фона панелей (шейдер), сейчас — полупрозрачная заливка.
- Сохранение конфига (JSON) и перетаскиваемые HUD-элементы.

## Заметки по 1.21.11
- Версии в `gradle.properties` (yarn, Fabric API) могли выйти новыми сборками — сверьтесь с https://fabricmc.net/develop и поправьте номера.
- 1.21.11 — последняя версия с Yarn. Для 26.1+ потребуется миграция на Mojang-маппинги.
- Отличия от порта 1.21.4: HUD через `HudElementRegistry`, `Click`/`KeyInput` в экране, `Matrix3x2fStack`, `KeyBinding.Category`.

## Новые модули
- **Viewmodel** (категория Visuals) — положение, размер и поворот рук от первого лица (миксин `HeldItemRendererMixin`).
- **CustomModel** (Visuals) — подмена вашего скина на встроенный (Cat / Rabbit / Custom), видно только вам и только от 3-го лица (F5).
  Свой скин: замените `assets/aurora/textures/skins/custom.png` (PNG 64x64) и выберите Model → Custom.
- Если какой-то миксин не подошёл к версии игры, он пропускается без вылета (`"required": false`), и модуль просто ничего не делает.

## Обновление: функции
- **Шрифты** (Client → Interface → Font): Default, Inter, Fira Sans, Carlito, DejaVu, Comic, Mono (все с кириллицей).
- **Стили** названы цифрами 1–4. **Свои цвета**: Interface → Custom colors, затем Color 1/2 hue и Saturation.
- **Перетаскивание HUD**: откройте чат (T) или ClickGUI — вокруг элементов появятся рамки, тяните левой кнопкой мыши.
- **Конфиги**: Client → Configs, выберите Slot 1–5 и нажмите Save или Load. Автосохранение при закрытии GUI и после перетаскивания, загрузка при старте.
  Файлы: `.minecraft/config/catvisuals/`.
- **TargetHud** (3 стиля), **Sprint**, **ArmorWarning**, **Optimizer** (отключает облака, частицы, тени, «качество» листвы и травы и т.д., при выключении всё возвращает).
- **Predictions** (трезубец, жемчуг Эндера, зелья), **ChinaHat** (4 стиля), **FT Helper** (радиус и таймер Трапки/Пласта/Дезориентации).
  Эти три рисуются проекцией на экран, а не в мире: линии могут быть «видны сквозь стены» и слегка смещаться при спринте (меняется FOV).
- **FT Helper**: радиусы и время по умолчанию приблизительные, поправьте в настройках модуля под ваш сервер.

## Новое в этой версии
- Шрифты: Arial (основной), Verdana, Courier New (встроены бесплатные аналоги; свои TTF — см. assets/aurora/font/README.txt).
- Описания функций на русском при наведении; 4 стиля Watermark; палитра цветов (чёрный доступен).
- Анимации: открытие/закрытие ClickGUI, открытие инвентаря (модуль Animations).
- Команда в чате: `.cfg dir` (открыть папку), `.cfg list`, `.cfg save <имя>`, `.cfg load <имя>`.
- Новые функции: AspectRatio, TargetEsp, JumpCircle, BlockOutline, BreakHighlight, CustomParticles, Trails, Fullbright, HitColor, Cosmetics.

## Перенесено из присланных кодов
- Главное меню и AltManager (офлайн-ники) — свой экран вместо ванильного TitleScreen.
- Keybinds (панель клавиш), MusicInfo (плеер, нужна библиотека mediaplayerinfo), Snow (частицы Simple/Bounce/Rise).
- TargetHud: стили 4 и 5. TargetEsp: стили Helix и Atoms.

## Open Visual
Новый стиль «Open Visual» (стиль 1 в Interface): ClickGUI одним окном с вкладками, карточками и поиском; точки внизу окна — быстрый выбор цвета акцента. Названия настроек на русском.

## Обновление
- Логотип вместо кота (render/Logo.java), RadiusHelper и Predictions перенесены из присланных файлов, ArrayList зеркалится у правого края.

## Cosmetics bundle integration
- The previous projected-screen Cosmetics effect has been replaced with the supplied 3D cosmetic catalogue.
- Enable **Visuals → Cosmetics**, then choose an item in the **Cosmetic** setting. Select **None** to clear it.
- The catalogue's Bedrock/Gecko-style geometry and embedded textures are loaded lazily and cached; the cosmetic is rendered on your own player model in third person.
- Font providers use higher-quality TTF rasterization, and HUD text width measurements are cached to reduce repeated per-frame work.
