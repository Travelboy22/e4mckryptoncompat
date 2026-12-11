package dev.travelboy.e4mckcdevtest.mixin;

import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Offline dev accounts always fail the client's Mojang session call ("Invalid session"), which ends the
 * login before the key exchange. Skipping it lets the real key exchange and ciphers run in tests.
 */
@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class SkipClientSessionCheckMixin {
    @Inject(method = "authenticateServer", at = @At("HEAD"), cancellable = true)
    private void e4mckcdevtest$skip(String serverHash, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(null);
    }
}
