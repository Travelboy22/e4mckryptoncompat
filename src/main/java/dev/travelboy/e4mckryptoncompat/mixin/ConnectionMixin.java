package dev.travelboy.e4mckryptoncompat.mixin;

import io.netty.channel.Channel;
import link.e4mc.dialtone.DialtoneChannel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.crypto.SecretKey;

/**
 * Client side. Krypton's client login skips vanilla setEncryptionKey and calls its own setupEncryption,
 * which bypasses e4mc's "no double encryption" hook. On an e4mc relay channel the host adds no cipher,
 * so the joining client must not add one either. Mirrors what e4mc does to vanilla setEncryptionKey.
 */
@Mixin(value = Connection.class, priority = 1500)
public abstract class ConnectionMixin {
    @Shadow private Channel channel;
    @Shadow private boolean encrypted;

    @Inject(method = "setupEncryption(Ljavax/crypto/SecretKey;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void e4mckryptoncompat$noCipherOnRelay(SecretKey key, CallbackInfo ci) {
        if (this.channel instanceof DialtoneChannel) {
            this.encrypted = true;
            ci.cancel();
        }
    }
}
