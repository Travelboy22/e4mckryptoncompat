package dev.travelboy.e4mckryptoncompat;

import com.bawnorton.mixinsquared.canceller.MixinCancellerRegistrar;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Turns the compat on only when both e4mc and Krypton are installed.
 * With both present it registers a canceller for Krypton's server login cipher mixin,
 * whose redirect collides with e4mc's and stops the login handler class from loading.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    public static final Logger LOGGER = LoggerFactory.getLogger("e4mckryptoncompat");
    private static boolean active;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        boolean e4mc = mods.getModFileById("e4mc") != null;
        boolean krypton = mods.getModFileById("krypton_fnp") != null;
        active = e4mc && krypton && !Boolean.getBoolean("e4mckryptoncompat.disable");
        if (active) {
            MixinCancellerRegistrar.register(new KryptonLoginCanceller());
            LOGGER.info("e4mc and Krypton both present: Krypton's login cipher now runs through e4mc's hook");
        } else {
            LOGGER.info("e4mc present: {}, Krypton present: {}. Nothing to reconcile, compat stays off", e4mc, krypton);
        }
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return active;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) { }
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) { }
}
