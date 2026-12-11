package dev.travelboy.e4mckryptoncompat.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.netty.channel.EventLoop;
import link.e4mc.dialtone.DialtoneAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.util.CryptException;
import one.pkg.kfnp.shared.network.ClientConnectionEncryptionExtension;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;
import java.security.Key;

/**
 * Server side of the login, two fixes.
 *
 * <p>Encryption: e4mc keeps its own getCipher redirect (it skips encryption on relay
 * connections). For every other connection, the vanilla cipher call inside e4mc's handler is
 * replaced by Krypton's cipher setup, which is what Krypton's cancelled mixin used to do.
 * Priority 1500 so e4mc's handler (priority 1000) is already merged when this applies.
 *
 * <p>Compression on relay connections: vanilla turns compression on from the "sent" callback of the
 * compression packet, and sends the login-finished packet in the same tick. e4mc's relay channel completes
 * writes of heap buffers off the event loop, so Netty runs that callback as a later task. Krypton's frame
 * prepender produces heap buffers when it uses the Java cipher (always on Windows), so on a relay the
 * login-finished packet is encoded before compression is on, and the friend's client fails with
 * "inflate data is bad". For relay connections we queue the compression setup on the event loop right
 * behind the compression packet, so it runs in order. The late vanilla callback then only re-sets the threshold.
 */
@Mixin(value = ServerLoginPacketListenerImpl.class, priority = 1500)
public abstract class ServerLoginPacketListenerImplMixin {
    @Shadow @Final Connection connection;

    @TargetHandler(mixin = "link.e4mc.mixin.ServerLoginPacketListenerImplMixin", name = "getCipher")
    @Redirect(method = "@MixinSquared:Handler",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Crypt;getCipher(ILjava/security/Key;)Ljavax/crypto/Cipher;"))
    private Cipher e4mckryptoncompat$useKryptonCipher(int mode, Key key) throws CryptException {
        try {
            // Installs Krypton's encoder and decoder once; the second call (other direction) is a no-op.
            ((ClientConnectionEncryptionExtension) this.connection).setupEncryption((SecretKey) key);
        } catch (GeneralSecurityException e) {
            throw new CryptException(e);
        }
        return null;
    }

    @Redirect(method = "handleKey",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setEncryptionKey(Ljavax/crypto/Cipher;Ljavax/crypto/Cipher;)V"))
    private void e4mckryptoncompat$skipVanillaCipher(Connection connection, Cipher decrypt, Cipher encrypt) {
        if (connection.getRemoteAddress() instanceof DialtoneAddress) {
            // Relay connection: let e4mc's own hook in setEncryptionKey mark it encrypted and add nothing.
            connection.setEncryptionKey(decrypt, encrypt);
        }
        // Otherwise Krypton's cipher is already in the pipeline; the vanilla one would encrypt twice.
    }

    @WrapOperation(method = "verifyLoginAndFinishConnectionSetup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V"))
    private void e4mckryptoncompat$compressInOrderOnRelay(Connection connection, Packet<?> packet, PacketSendListener listener, Operation<Void> original) {
        original.call(connection, packet, listener);
        if (packet instanceof ClientboundLoginCompressionPacket compression && connection.getRemoteAddress() instanceof DialtoneAddress) {
            int threshold = compression.getCompressionThreshold();
            EventLoop loop = connection.channel().eventLoop();
            if (loop.inEventLoop()) {
                // send() wrote the packet inline, so it is already out: turn compression on now.
                connection.setupCompression(threshold, true);
            } else {
                // send() queued the write; this task runs right after it, before the next packet.
                loop.execute(() -> connection.setupCompression(threshold, true));
            }
        }
    }
}
