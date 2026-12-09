package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.Setting;

/** Автоматический спринт при движении вперёд (аналог ToggleSprint). */
public class Sprint extends Module {
    private final Setting.Bool hunger = add(new Setting.Bool("Respect hunger", true));
    private boolean held;

    public Sprint() {
        super("Sprint", "Автоматический бег при движении вперёд", Category.CLIENT, false);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        boolean want = mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && !mc.player.isUsingItem()
                && (!hunger.get() || mc.player.getHungerManager().getFoodLevel() > 6);
        if (want) {
            mc.options.sprintKey.setPressed(true);
            held = true;
        } else if (held) {
            mc.options.sprintKey.setPressed(false);
            held = false;
        }
    }

    @Override
    public void onDisable() {
        if (held) mc.options.sprintKey.setPressed(false);
        held = false;
    }
}
