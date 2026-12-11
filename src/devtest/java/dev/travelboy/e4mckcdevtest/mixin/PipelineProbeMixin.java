package dev.travelboy.e4mckcdevtest.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dev probe: logs the channel type and handler names whenever compression or encryption is set up. */
@Mixin(value = Connection.class, priority = 500)
public abstract class PipelineProbeMixin {
    @Shadow private Channel channel;

    @Inject(method = "setupCompression", at = @At("TAIL"))
    private void e4mckcdevtest$probeCompressionAfter(int threshold, boolean validate, CallbackInfo ci) {
        LoggerFactory.getLogger("e4mckcdevtest").info("after setupCompression: pipeline {}", channel.pipeline().names());
    }

    @Inject(method = "setEncryptionKey", at = @At("HEAD"))
    private void e4mckcdevtest$probeVanillaCipher(javax.crypto.Cipher d, javax.crypto.Cipher e, CallbackInfo ci) {
        LoggerFactory.getLogger("e4mckcdevtest").info("vanilla setEncryptionKey on {} pipeline {}", channel.getClass().getSimpleName(), channel.pipeline().names());
    }

    @Inject(method = "setupCompression", at = @At("HEAD"))
    private void e4mckcdevtest$probeCompression(int threshold, boolean validate, CallbackInfo ci) {
        LoggerFactory.getLogger("e4mckcdevtest").info("setupCompression({}) on {} thread {} pipeline {}",
                threshold, channel.getClass().getSimpleName(), Thread.currentThread().getName(), channel.pipeline().names());
    }
}
