package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Fonts;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;

/** Глобальные настройки: стиль (1..4), шрифт, цвета, анимации, тени. */
public class Interface extends Module {
    public static boolean shadows = false;
    public static boolean dim = true;

    private final Setting.Mode style;
    private final Setting.Mode font;
    private final Setting.Num speed;
    private final Setting.Bool shadowSetting;
    private final Setting.Bool dimSetting;
    private final Setting.Bool custom;
    private final Setting.ColorPick col1, col2;

    public Interface() {
        super("Interface", "Стиль, шрифт и цвета клиента", Category.CLIENT, true);
        visibleInList = false;

        Theme[] themes = Theme.values();
        String[] names = new String[themes.length];
        for (int i = 0; i < themes.length; i++) names[i] = String.valueOf(i + 1);

        style = add(new Setting.Mode("Style", 0, names));
        font = add(new Setting.Mode("Font", 0, Fonts.NAMES));
        speed = add(new Setting.Num("Accent speed", 1.0, 0.2, 3.0, 0.1));
        shadowSetting = add(new Setting.Bool("Shadows", false));
        dimSetting = add(new Setting.Bool("Dim background", true));
        custom = add(new Setting.Bool("Custom colors", false));
        col1 = add(new Setting.ColorPick("Color 1", 0xFFC084FC));
        col2 = add(new Setting.ColorPick("Color 2", 0xFFF472B6));
        col1.visible = custom::get;
        col2.visible = custom::get;
    }

    /** Быстрый выбор акцента из ClickGUI (точки внизу окна). a == 0 — вернуть цвета стиля. */
    public void preset(int a, int b) {
        if (a == 0) {
            custom.set(false);
            return;
        }
        custom.set(true);
        col1.setColor(a);
        col2.setColor(b);
    }

    public boolean presetActive(int a) {
        if (a == 0) return !custom.get();
        return custom.get() && col1.get() == Theme.hsv(Theme.toHsv(a)[0], Theme.toHsv(a)[1], Theme.toHsv(a)[2]);
    }

    /** Модуль настроек нельзя выключить. */
    @Override
    public void setEnabled(boolean value) {
        if (value) super.setEnabled(true);
    }

    @Override
    public void onTick() {
        Theme.set(Theme.values()[style.index()]);
        Fonts.set(font.index());
        Theme.speed = (float) speed.get();
        shadows = shadowSetting.get();
        dim = dimSetting.get();
        Theme.custom = custom.get();
        if (Theme.custom) {
            Theme.customA = col1.get();
            Theme.customB = col2.get();
        }
    }
}
