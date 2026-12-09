package dev.aurora.module.impl;

import dev.aurora.config.ConfigManager;
import dev.aurora.gui.Notifications;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.Setting;

/** Пять слотов конфигов: config/catvisuals/slot1.json ... slot5.json. Автосохранение — autosave.json. */
public class Configs extends Module {
    private final Setting.Mode slot = add(new Setting.Mode("Slot", 0, "1", "2", "3", "4", "5"));

    public Configs() {
        super("Configs", "Сохранение и загрузка настроек (5 слотов)", Category.CLIENT, true);
        visibleInList = false;
        add(new Setting.Button("Save", () -> {
            boolean ok = ConfigManager.save("slot" + (slot.index() + 1));
            Notifications.push(ok ? "Saved to slot " + (slot.index() + 1) : "Save failed", ok);
        }));
        add(new Setting.Button("Load", () -> {
            boolean ok = ConfigManager.load("slot" + (slot.index() + 1));
            Notifications.push(ok ? "Loaded slot " + (slot.index() + 1) : "Slot is empty", ok);
        }));
    }

    @Override
    public void setEnabled(boolean value) {
        if (value) super.setEnabled(true);
    }
}
