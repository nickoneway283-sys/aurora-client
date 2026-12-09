package dev.aurora.module.impl;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.Setting;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;

/** Снижает качество графики для FPS. При выключении возвращает прежние значения. */
public class Optimizer extends Module {
    private final Setting.Bool clouds = add(new Setting.Bool("Disable clouds", true));
    private final Setting.Bool particles = add(new Setting.Bool("Minimal particles", true));
    private final Setting.Bool shadows = add(new Setting.Bool("No entity shadows", true));
    private final Setting.Bool leaves = add(new Setting.Bool("Fast leaves", true));
    private final Setting.Bool blend = add(new Setting.Bool("Grass blend off", true));
    private final Setting.Bool mips = add(new Setting.Bool("No mipmaps", false));
    private final Setting.Bool ao = add(new Setting.Bool("No smooth light", false));
    private final Setting.Bool entities = add(new Setting.Bool("Entity dist 50%", false));

    private final Map<SimpleOption<?>, Object> saved = new LinkedHashMap<>();
    private int ticks;

    public Optimizer() {
        super("Optimizer", "Снижает качество графики для повышения FPS", Category.CLIENT, false);
    }

    @SuppressWarnings("unchecked")
    private <T> void set(SimpleOption<T> opt, boolean on, T value) {
        if (on) {
            saved.putIfAbsent(opt, opt.getValue());
            if (!value.equals(opt.getValue())) opt.setValue(value);
        } else if (saved.containsKey(opt)) {
            T old = (T) saved.remove(opt);
            if (!old.equals(opt.getValue())) opt.setValue(old);
        }
    }

    private void refresh() {
        var o = mc.options;
        set(o.getCloudRenderMode(), clouds.get(), CloudRenderMode.OFF);
        set(o.getParticles(), particles.get(), ParticlesMode.MINIMAL);
        set(o.getEntityShadows(), shadows.get(), Boolean.FALSE);
        set(o.getCutoutLeaves(), leaves.get(), Boolean.FALSE);
        set(o.getBiomeBlendRadius(), blend.get(), 0);
        set(o.getMipmapLevels(), mips.get(), 0);
        set(o.getAo(), ao.get(), Boolean.FALSE);
        set(o.getEntityDistanceScaling(), entities.get(), 0.5);
    }

    @Override
    public void onEnable() {
        ticks = 0;
        refresh();
    }

    @Override
    public void onTick() {
        if (++ticks % 40 == 0) refresh(); // подхватываем изменённые переключатели
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onDisable() {
        for (Map.Entry<SimpleOption<?>, Object> e : saved.entrySet()) {
            SimpleOption<Object> opt = (SimpleOption<Object>) e.getKey();
            if (!e.getValue().equals(opt.getValue())) opt.setValue(e.getValue());
        }
        saved.clear();
    }
}
