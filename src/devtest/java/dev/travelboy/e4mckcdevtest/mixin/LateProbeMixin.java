package dev.travelboy.e4mckcdevtest.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dev probe on Krypton's added setupEncryption (only exists with Krypton). Priority above the compat's. */
@Mixin(value = Connection.class, priority = 2000)
public abstract class LateProbeMixin {
    @Shadow private Channel channel;

    @Inject(method = "setupEncryption(Ljavax/crypto/SecretKey;)V", at = @At("HEAD"), remap = false, require = 0)
    private void e4mckcdevtest$probeKryptonCipher(javax.crypto.SecretKey key, CallbackInfo ci) {
        LoggerFactory.getLogger("e4mckcdevtest").info("krypton setupEncryption on {} pipeline {}", channel.getClass().getSimpleName(), channel.pipeline().names());
    }

    @Inject(method = "setupEncryption(Ljavax/crypto/SecretKey;)V", at = @At("TAIL"), remap = false, require = 0)
    private void e4mckcdevtest$probeKryptonCipherAfter(javax.crypto.SecretKey key, CallbackInfo ci) {
        LoggerFactory.getLogger("e4mckcdevtest").info("after krypton setupEncryption: pipeline {}", channel.pipeline().names());
    }
}
