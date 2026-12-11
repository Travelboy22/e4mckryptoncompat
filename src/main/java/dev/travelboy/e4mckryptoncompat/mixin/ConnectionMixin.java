package dev.travelboy.e4mckryptoncompat.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelPipeline;
import link.e4mc.dialtone.DialtoneChannel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.crypto.SecretKey;

/**
 * Two fixes on Connection, both only active with e4mc and Krypton installed.
 *
 * <p>Compression: Krypton's setupCompression inserts its handlers before "decoder" and "encoder". On an
 * e4mc relay channel the host runs this while the outbound encoder is swapped for "outbound_config"
 * (protocol change in progress), so "encoder" is missing and Krypton throws. The client was already told
 * to expect compression, so the join fails with "inflate data is bad". When an anchor is missing we insert
 * at the equivalent spot vanilla uses: after "splitter" for decompression, after "prepender" for compression.
 *
 * <p>Encryption, client side. Krypton's client login skips vanilla setEncryptionKey and calls its own setupEncryption,
 * which bypasses e4mc's "no double encryption" hook. On an e4mc relay channel the host adds no cipher,
 * so the joining client must not add one either. Mirrors what e4mc does to vanilla setEncryptionKey.
 */
@Mixin(value = Connection.class, priority = 1500)
public abstract class ConnectionMixin {
    @Shadow private Channel channel;
    @Shadow private boolean encrypted;

    @TargetHandler(mixin = "one.pkg.kfnp.mixin.network.pipeline.compression.ConnectionMixin", name = "setCompressionThreshold")
    @Redirect(method = "@MixinSquared:Handler",
            at = @At(value = "INVOKE", target = "Lio/netty/channel/ChannelPipeline;addBefore(Ljava/lang/String;Ljava/lang/String;Lio/netty/channel/ChannelHandler;)Lio/netty/channel/ChannelPipeline;", remap = false))
    private ChannelPipeline e4mckryptoncompat$addCompressionSafely(ChannelPipeline pipeline, String baseName, String name, ChannelHandler handler) {
        if (pipeline.get(baseName) != null) {
            return pipeline.addBefore(baseName, name, handler);
        }
        String vanillaAnchor = "decoder".equals(baseName) ? "splitter" : "prepender";
        return pipeline.addAfter(vanillaAnchor, name, handler);
    }

    @Inject(method = "setupEncryption(Ljavax/crypto/SecretKey;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void e4mckryptoncompat$noCipherOnRelay(SecretKey key, CallbackInfo ci) {
        if (this.channel instanceof DialtoneChannel) {
            this.encrypted = true;
            ci.cancel();
        }
    }
}
