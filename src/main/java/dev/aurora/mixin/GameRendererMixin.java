package dev.aurora.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.aurora.module.impl.AspectRatio;
import net.minecraft.client.render.GameRenderer;

/** AspectRatio: растягивает проекцию по горизонтали — картинка рендерится в полном разрешении. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void aurora$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        float k = AspectRatio.factor();
        if (k != 1f && cir.getReturnValue() != null) cir.getReturnValue().scale(k, 1f, 1f);
    }
}
