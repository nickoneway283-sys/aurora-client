package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.Setting;

/** Настройки анимаций: ClickGUI (открытие/закрытие по ESC) и открытие инвентаря. */
public class Animations extends Module {
    private final Setting.Bool inventory = add(new Setting.Bool("Inventory", true));
    private final Setting.Num speed = add(new Setting.Num("Speed", 1.0, 0.5, 2.5, 0.1));

    public Animations() {
        super("Animations", "Анимации ClickGUI и инвентаря", Category.CLIENT, true);
        visibleInList = false;
    }

    @Override
    public void setEnabled(boolean value) {
        if (value) super.setEnabled(true);
    }

    public static boolean inventoryEnabled() {
        Animations a = ModuleManager.get(Animations.class);
        return a == null || a.inventory.get();
    }

    /** Длительность анимации инвентаря в миллисекундах. */
    public static long inventoryMillis() {
        Animations a = ModuleManager.get(Animations.class);
        return (long) (260 / (a == null ? 1.0 : a.speed.get()));
    }
}
