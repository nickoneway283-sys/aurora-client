package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.Setting;
import net.minecraft.client.MinecraftClient;

/** Меняет соотношение сторон картинки мира (растяжение, разрешение не падает). Применяется миксином GameRenderer. */
public class AspectRatio extends Module {
    private static final double[] RATIOS = {4 / 3.0, 1.0, 16 / 9.0, 16 / 10.0};
    private final Setting.Mode ratio = add(new Setting.Mode("Ratio", 0, "4:3", "1:1", "16:9", "16:10"));

    public AspectRatio() {
        super("AspectRatio", "Растягивает картинку под 4:3, 1:1, 16:9 или 16:10", Category.VISUALS, false);
    }

    /** Множитель горизонтального масштаба проекции (1 = без изменений). */
    public static float factor() {
        AspectRatio m = ModuleManager.get(AspectRatio.class);
        if (m == null || !m.isEnabled()) return 1f;
        var w = MinecraftClient.getInstance().getWindow();
        if (w.getHeight() <= 0) return 1f;
        double actual = (double) w.getWidth() / w.getHeight();
        return (float) (actual / RATIOS[m.ratio.index()]);
    }
}
