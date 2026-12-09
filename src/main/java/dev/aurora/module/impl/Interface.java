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
    private final Setting.Num hue1, hue2, sat;

    public Interface() {
        super("Interface", "Style, font and colors", Category.CLIENT, true);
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
        hue1 = add(new Setting.Num("Color 1 hue", 280, 0, 360, 1));
        hue2 = add(new Setting.Num("Color 2 hue", 330, 0, 360, 1));
        sat = add(new Setting.Num("Saturation", 0.75, 0.2, 1.0, 0.05));
        hue1.visible = custom::get;
        hue2.visible = custom::get;
        sat.visible = custom::get;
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
            Theme.customA = Theme.hsv((float) hue1.get(), (float) sat.get(), 1f);
            Theme.customB = Theme.hsv((float) hue2.get(), (float) sat.get(), 1f);
        }
    }
}
