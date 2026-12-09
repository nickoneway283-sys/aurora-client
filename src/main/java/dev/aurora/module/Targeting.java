package dev.aurora.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Общая цель (существо под прицелом) для TargetHud, TargetEsp, HitColor и частиц. */
public final class Targeting {
    private static LivingEntity target;
    private static long lastSeen;
    private static int lastHurt;
    private static boolean justHit;

    private Targeting() {}

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        justHit = false;
        if (mc.player == null) {
            target = null;
            return;
        }
        long now = System.currentTimeMillis();
        Entity e = mc.targetedEntity;
        if (e instanceof LivingEntity le && le != mc.player) {
            if (le != target) lastHurt = le.hurtTime;
            target = le;
            lastSeen = now;
        }
        if (target != null && (target.isRemoved() || now - lastSeen > 4000)) target = null;
        if (target != null) {
            if (target.hurtTime > lastHurt) justHit = true;
            lastHurt = target.hurtTime;
        }
    }

    public static LivingEntity get() {
        return target;
    }

    /** Цель получила урон в этом тике. */
    public static boolean justHit() {
        return justHit;
    }
}
