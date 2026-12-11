package dev.travelboy.e4mckryptoncompat;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

/**
 * Cancels the one Krypton mixin that redirects the same Crypt.getCipher call in
 * ServerLoginPacketListenerImpl.handleKey as e4mc. Its job is taken over by
 * {@link dev.travelboy.e4mckryptoncompat.mixin.ServerLoginPacketListenerImplMixin}.
 */
public final class KryptonLoginCanceller implements MixinCanceller {
    static final String KRYPTON_LOGIN_CIPHER = "one.pkg.kfnp.mixin.network.pipeline.encryption.ServerLoginPacketListenerImplMixin";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return KRYPTON_LOGIN_CIPHER.equals(mixinClassName);
    }
}
