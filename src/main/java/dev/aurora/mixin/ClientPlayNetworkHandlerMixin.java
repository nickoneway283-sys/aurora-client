package dev.aurora.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.aurora.config.Commands;
import net.minecraft.client.network.ClientPlayNetworkHandler;

/** Перехватывает «.cfg ...» в чате, чтобы команда не уходила на сервер. */
@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void aurora$cfg(String content, CallbackInfo ci) {
        if (content != null && content.toLowerCase().startsWith(".cfg")) {
            Commands.handle(content);
            ci.cancel();
        }
    }
}
