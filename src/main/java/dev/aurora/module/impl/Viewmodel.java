package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.Setting;

/** Визуальная настройка положения, размера и поворота рук/предметов от первого лица. Применяется миксином. */
public class Viewmodel extends Module {
    public final Setting.Num x = add(new Setting.Num("X", 0, -1.5, 1.5, 0.05));
    public final Setting.Num y = add(new Setting.Num("Y", 0, -1.5, 1.5, 0.05));
    public final Setting.Num z = add(new Setting.Num("Z", 0, -1.5, 1.5, 0.05));
    public final Setting.Num scale = add(new Setting.Num("Scale", 1.0, 0.3, 1.6, 0.05));
    public final Setting.Num rotX = add(new Setting.Num("Rotate X", 0, -90, 90, 1));
    public final Setting.Num rotY = add(new Setting.Num("Rotate Y", 0, -90, 90, 1));
    public final Setting.Num rotZ = add(new Setting.Num("Rotate Z", 0, -90, 90, 1));

    public Viewmodel() {
        super("Viewmodel", "Положение, размер и поворот рук от первого лица", Category.VISUALS, false);
    }
}
