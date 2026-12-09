package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.Setting;
import net.minecraft.util.Identifier;

/**
 * Подменяет вид вашего персонажа (вид от 3-го лица, F5) на встроенный скин.
 * Видно только вам — другие игроки видят ваш обычный скин.
 * Свой скин: замените файл assets/aurora/textures/skins/custom.png (PNG 64x64) в jar или ресурспаком.
 */
public class CustomModel extends Module {
    public final Setting.Mode model = add(new Setting.Mode("Model", 0, "Cat", "Rabbit", "Custom"));

    public CustomModel() {
        super("CustomModel", "Replace your skin with a custom one (client-side)", Category.VISUALS, false);
    }

    public Identifier texture() {
        return Identifier.of("aurora", "textures/skins/" + model.get().toLowerCase() + ".png");
    }
}
