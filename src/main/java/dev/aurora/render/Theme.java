package dev.aurora.render;

/**
 * Пресеты оформления. Цвета/радиусы подобраны «по духу» популярных клиентов,
 * это оригинальные значения, а не копия чужих ассетов.
 */
public enum Theme {
    //            название       акцент A    акцент B    фон окна    сайдбар     карточка    HUD-фон     R  стиль списка        контур
    OPEN("Open Visual", 0xFFFF8A75, 0xFFE5566B, 0xF2131318, 0xFF0D0D11, 0xFF1C1B22, 0xD9101014, 10, ListStyle.TAG_LEFT, false),
    CAT("Cat Visuals",    0xFFC084FC, 0xFFF472B6, 0xF2181420, 0xFF120F19, 0xFF211B2D, 0xB4141020, 8, ListStyle.PILL,      false),
    NURSULTAN("Nursultan",   0xFF8B5CF6, 0xFF38BDF8, 0xF2121218, 0xFF0D0D12, 0xFF1A1A24, 0xB40D0D14, 6, ListStyle.BAR_RIGHT, false),
    ROCKSTAR("Rockstar",     0xFFFF4D94, 0xFFFFA24D, 0xEE1B1320, 0xFF140E19, 0xFF251A2C, 0xA0140E19, 9, ListStyle.PILL,      false),
    SYSTEM("System DLC",     0xFF00E5FF, 0xFF00FF9C, 0xF00B1114, 0xFF070B0D, 0xFF121B20, 0xC0070B0D, 2, ListStyle.LINE_LEFT, true);

    public enum ListStyle { BAR_RIGHT, PILL, LINE_LEFT, TAG_LEFT }

    public static final int TEXT = 0xFFFFFFFF;
    public static final int DIM = 0xFF9AA0B4;
    public static final int DIM_DARK = 0xFF5A6074;
    public static final int GREEN = 0xFF5BE38A;
    public static final int RED = 0xFFFF5C6C;

    public final String display;
    public final int a, b;
    public final int bg, sidebar, card, hudBg;
    public final int radius;
    public final ListStyle listStyle;
    public final boolean outline;

    Theme(String display, int a, int b, int bg, int sidebar, int card, int hudBg,
          int radius, ListStyle listStyle, boolean outline) {
        this.display = display;
        this.a = a;
        this.b = b;
        this.bg = bg;
        this.sidebar = sidebar;
        this.card = card;
        this.hudBg = hudBg;
        this.radius = radius;
        this.listStyle = listStyle;
        this.outline = outline;
    }

    private static Theme current = OPEN;
    /** Множитель скорости анимации акцента (настраивается в модуле Interface). */
    public static float speed = 1f;

    public static Theme current() {
        return current;
    }

    public static void set(Theme t) {
        current = t;
    }

    /** Анимированный градиентный акцент. offset сдвигает фазу (для эффекта «волны»). */
    public static boolean custom;
    public static int customA = 0xFFC084FC, customB = 0xFFF472B6;

    public static int colorA() {
        return custom ? customA : current.a;
    }

    public static int colorB() {
        return custom ? customB : current.b;
    }

    /** ARGB в {h 0..360, s, v}. */
    public static float[] toHsv(int argb) {
        float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 1e-5f) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h *= 60f;
            if (h < 0) h += 360f;
        }
        return new float[]{h, max <= 0 ? 0 : d / max, max};
    }

    /** HSV (h 0..360, s,v 0..1) в ARGB. */
    public static int hsv(float h, float s, float v) {
        h = ((h % 360f) + 360f) % 360f / 60f;
        int i = (int) h;
        float f = h - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static int accent(float offset) {
        double p = System.currentTimeMillis() / 1600.0 * Math.PI * 2 * speed + offset;
        float t = (float) (Math.sin(p) * 0.5 + 0.5);
        return Render2D.lerp(colorA(), colorB(), t);
    }
}
