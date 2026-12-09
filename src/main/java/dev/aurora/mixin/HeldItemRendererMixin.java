package dev.aurora.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.aurora.module.ModuleManager;
import dev.aurora.module.impl.Viewmodel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Viewmodel: сдвиг/масштаб/поворот руки перед ванильной отрисовкой. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void aurora$viewmodel(AbstractClientPlayerEntity player, float tickProgress, float pitch,
                                  Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                  MatrixStack matrices, @Coerce Object queue, int light, CallbackInfo ci) {
        Viewmodel vm = ModuleManager.get(Viewmodel.class);
        if (vm == null || !vm.isEnabled()) return;

        float side = hand == Hand.OFF_HAND ? -1f : 1f; // вторая рука зеркалится
        matrices.translate(vm.x.get() * side, vm.y.get(), vm.z.get());
        float s = (float) vm.scale.get();
        matrices.scale(s, s, s);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) vm.rotX.get()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) vm.rotY.get() * side));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) vm.rotZ.get() * side));
    }
}
