package dev.aurora.render;

import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Выбор шрифта интерфейса. Файлы шрифтов лежат в assets/aurora/font. */
public final class Fonts {
    public static final String[] NAMES = {"Default", "Inter", "Fira Sans", "Carlito", "DejaVu", "Comic", "Mono"};
    private static final String[] IDS = {null, "inter", "fira", "carlito", "dejavu", "comic", "mono"};
    private static Style style = Style.EMPTY;
    private static int index;

    private Fonts() {}

    public static void set(int i) {
        if (i == index) return;
        index = i;
        String id = IDS[Math.max(0, Math.min(IDS.length - 1, i))];
        style = id == null ? Style.EMPTY : Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("aurora", id)));
    }

    public static Text text(String s) {
        return Text.literal(s).setStyle(style);
    }
}
