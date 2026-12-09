package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Максимальная яркость: клиентский эффект ночного зрения без иконки и частиц. */
public class Fullbright extends Module {
    public Fullbright() {
        super("Fullbright", "Полная яркость, как при ночном зрении", Category.VISUALS, false);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (cur == null || cur.getDuration() < 300) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }
    }

    @Override
    public void onDisable() {
        if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }
}
