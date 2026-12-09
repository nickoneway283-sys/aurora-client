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
    public static final String NAME = "Cat Visuals";

    private static KeyBinding openGui;

    @Override
    public void onInitializeClient() {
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

        // HudRenderCallback устарел: HUD теперь регистрируется как элемент
        HudElementRegistry.addLast(Identifier.of("aurora", "hud"), (ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            ModuleManager.onRender(ctx);
            Notifications.render(ctx);
        });
    }
}
