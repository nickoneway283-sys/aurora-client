package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;

/** Глобальные настройки оформления: стиль (Nursultan / Rockstar / System DLC), скорость анимаций, тени. */
public class Interface extends Module {
    public static boolean shadows = false;
    public static boolean dim = true;

    private final Setting.Mode style;
    private final Setting.Num speed;
    private final Setting.Bool shadowSetting;
    private final Setting.Bool dimSetting;

    public Interface() {
        super("Interface", "Client style and animations", Category.CLIENT, true);
        visibleInList = false;

        Theme[] themes = Theme.values();
        String[] names = new String[themes.length];
        for (int i = 0; i < themes.length; i++) names[i] = themes[i].display;

        style = add(new Setting.Mode("Style", 0, names));
        speed = add(new Setting.Num("Accent speed", 1.0, 0.2, 3.0, 0.1));
        shadowSetting = add(new Setting.Bool("Shadows", false));
        dimSetting = add(new Setting.Bool("Dim background", true));
    }

    /** Модуль настроек нельзя выключить. */
    @Override
    public void setEnabled(boolean value) {
        if (value) super.setEnabled(true);
    }

    @Override
    public void onTick() {
        Theme.set(Theme.values()[style.index()]);
        Theme.speed = (float) speed.get();
        shadows = shadowSetting.get();
        dim = dimSetting.get();
    }
}
