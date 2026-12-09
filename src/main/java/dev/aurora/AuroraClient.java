package dev.aurora;

import org.lwjgl.glfw.GLFW;

import dev.aurora.config.ConfigManager;
import dev.aurora.gui.ClickGuiScreen;
import dev.aurora.module.impl.FtHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import dev.aurora.gui.Notifications;
import dev.aurora.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public class AuroraClient implements ClientModInitializer {
    public static final String NAME = "Open Visual";

    private static KeyBinding openGui;

    @Override
    public void onInitializeClient() {
        dev.aurora.render.Fonts.set(0);
        ModuleManager.init();
        ConfigManager.load("autosave");

        // FT Helper: использование предмета / установка блока (только клиентская сторона)
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient()) {
                FtHelper.onUse(player.getStackInHand(hand), new Vec3d(player.getX(), player.getY(), player.getZ()));
            }
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient()) {
                BlockPos bp = hit.getBlockPos().offset(hit.getSide());
                FtHelper.onUse(player.getStackInHand(hand), new Vec3d(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5));
            }
            return ActionResult.PASS;
        });

        // с 1.21.9 категория клавиш — отдельный объект и регистрируется один раз
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("aurora", "main"));
        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aurora.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.wasPressed()) {
                client.setScreen(new ClickGuiScreen());
            }
            if (client.player != null) ModuleManager.onTick();
        });

        // свой экран вместо ванильного главного меню
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.TitleScreen) {
                client.execute(() -> {
                    if (client.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen) {
                        client.setScreen(new dev.aurora.gui.MainMenuScreen());
                    }
                });
            }
        });

        // анимация открытия инвентаря: плавный выезд снизу + затухание
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>)) return;
            if (!dev.aurora.module.impl.Animations.inventoryEnabled()) return;
            final long start = System.currentTimeMillis();
            final long dur = dev.aurora.module.impl.Animations.inventoryMillis();
            final boolean[] pushed = {false};
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, td) -> {
                float p = Math.min(1f, (System.currentTimeMillis() - start) / (float) dur);
                if (p >= 1f) return;
                float e = (1f - p) * (1f - p);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(0f, e * 24f);
                pushed[0] = true;
            });
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, ctx, mx, my, td) -> {
                if (!pushed[0]) return;
                pushed[0] = false;
                ctx.getMatrices().popMatrix();
                float p = Math.min(1f, (System.currentTimeMillis() - start) / (float) dur);
                int a = (int) ((1f - p) * 120);
                if (a > 0) ctx.fill(0, 0, s.width, s.height, a << 24);
            });
        });

        // HudRenderCallback устарел: HUD теперь регистрируется как элемент
        HudElementRegistry.addLast(Identifier.of("aurora", "hud"), (ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            ModuleManager.onRender(ctx);
            Notifications.render(ctx);
        });
    }
}
