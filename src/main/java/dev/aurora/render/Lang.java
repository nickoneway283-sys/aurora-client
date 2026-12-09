package dev.aurora.render;

import java.util.HashMap;
import java.util.Map;

/** Русские названия настроек и режимов (ключи в конфигах остаются английскими). */
public final class Lang {
    private static final Map<String, String> RU = new HashMap<>();

    private Lang() {}

    private static void p(String en, String ru) {
        RU.put(en, ru);
    }

    static {
        // настройки
        p("Around me", "Вокруг меня"); p("BPS", "Скорость"); p("Custom colors", "Свои цвета"); p("Dim background", "Затемнение фона");
        p("Dimension conversion", "Пересчёт измерений"); p("Disable clouds", "Убрать облака"); p("Ender pearl", "Эндер-жемчуг");
        p("Entity dist 50%", "Дальность сущностей 50%"); p("FPS", "FPS"); p("Fast leaves", "Быстрая листва");
        p("Grass blend off", "Без смешивания травы"); p("Inventory", "Инвентарь"); p("Minimal particles", "Минимум частиц");
        p("No entity shadows", "Без теней сущностей"); p("No mipmaps", "Без мипмапов"); p("No smooth light", "Без плавного света");
        p("On hit", "При ударе"); p("On landing", "При приземлении"); p("On other players", "На других игроках");
        p("Other players", "Другие игроки"); p("Ping", "Пинг"); p("Potions", "Зелья"); p("Pulse", "Пульсация");
        p("Radius rings", "Кольца радиуса"); p("Red to green", "Красный → зелёный"); p("Respect hunger", "Учитывать голод");
        p("Rotate", "Вращение"); p("Shadows", "Тени"); p("Show armor", "Показывать броню"); p("Show percent", "Показывать проценты");
        p("Snowball / egg", "Снежок / яйцо"); p("Theme color", "Цвет темы"); p("Timer list", "Список таймеров");
        p("Trident", "Трезубец"); p("Username", "Ник"); p("Clock", "Время"); p("Load", "Загрузить"); p("Save", "Сохранить");
        p("Color 1", "Цвет 1"); p("Color 2", "Цвет 2"); p("Color", "Цвет"); p("Font", "Шрифт"); p("Mode", "Режим");
        p("Model", "Модель"); p("Ratio", "Соотношение"); p("Shape", "Форма"); p("Slot", "Слот"); p("Style", "Стиль");
        p("Type", "Тип"); p("Accent speed", "Скорость акцента"); p("Amount", "Количество"); p("Background", "Фон");
        p("Disorient radius", "Радиус дезориентации"); p("Disorient time (s)", "Время дезориентации (с)");
        p("Duration (s)", "Длительность (с)"); p("Height", "Высота"); p("Intensity", "Яркость"); p("Length (s)", "Длина (с)");
        p("Lifetime (s)", "Время жизни (с)"); p("Plast radius", "Радиус пласта"); p("Plast time (s)", "Время пласта (с)");
        p("Radius", "Радиус"); p("Rotate X", "Поворот X"); p("Rotate Y", "Поворот Y"); p("Rotate Z", "Поворот Z");
        p("Scale", "Масштаб"); p("Size", "Размер"); p("Speed", "Скорость"); p("Trap radius", "Радиус трапки");
        p("Trap time (s)", "Время трапки (с)"); p("Warn below %", "Предупреждать ниже, %");
        // значения режимов
        p("Simple", "Простой"); p("Bounce", "Отскоки"); p("Rise", "Взлёт"); p("Cat", "Кот"); p("Rabbit", "Заяц");
        p("Custom", "Свой"); p("Stars", "Звёзды"); p("Hearts", "Сердечки"); p("Squares", "Квадраты"); p("Snow", "Снег");
        p("Snowflakes", "Снежинки"); p("Orbs", "Сферы"); p("Circle", "Круг"); p("Skull", "Череп"); p("Cross", "Крест");
        p("Diamond", "Ромб"); p("Lightning", "Молния"); p("Crown", "Корона"); p("Flower", "Цветок"); p("Dollar", "Доллар");
        p("Line", "Линия"); p("Ribbon", "Лента"); p("Dots", "Точки"); p("Ring", "Кольцо"); p("Double", "Двойное");
        p("Disc", "Диск"); p("Crystals", "Кристаллы"); p("Marker", "Маркер"); p("Helix", "Спираль"); p("Atoms", "Атомы");
        p("Halo", "Нимб"); p("Horns", "Рожки"); p("Cat ears", "Кошачьи уши"); p("Wings", "Крылья"); p("Orbit", "Орбита");
        p("Minecraft", "Minecraft");
    }

    public static String t(String s) {
        return RU.getOrDefault(s, s);
    }
}
