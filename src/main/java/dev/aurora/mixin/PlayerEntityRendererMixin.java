package dev.aurora.mixin;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.aurora.module.ModuleManager;
import dev.aurora.module.impl.CustomModel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Identifier;

/**
 * CustomModel: подмена текстуры скина только для локального игрока.
 * Состояние рендера запоминаем в WeakHashMap — извлечение и отрисовка в новых версиях идут раздельно.
 */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    private static final Map<Object, Boolean> AURORA_SELF = Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;"
            + "Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"))
    private void aurora$mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state,
                             float tickProgress, CallbackInfo ci) {
        if (player == MinecraftClient.getInstance().player) AURORA_SELF.put(state, Boolean.TRUE);
        else AURORA_SELF.remove(state);
    }

    @Inject(method = "getTexture(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)"
            + "Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void aurora$texture(PlayerEntityRenderState state, CallbackInfoReturnable<Identifier> cir) {
        CustomModel cm = ModuleManager.get(CustomModel.class);
        if (cm != null && cm.isEnabled() && AURORA_SELF.containsKey(state)) {
            cir.setReturnValue(cm.texture());
        }
    }
}
