package dev.aurora.render;

import dev.aurora.setting.Setting;

/** Цвет эффекта: либо цвет темы клиента (с анимацией), либо выбранный в палитре. */
public final class Colors {
    private Colors() {}

    public static int of(Setting.Bool theme, Setting.ColorPick pick, float phase) {
        return theme.get() ? Theme.accent(phase) : pick.get();
    }
}
