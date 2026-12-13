# e4mc Krypton Compat 1.0.0 (Minecraft 1.21.1 NeoForge)

First release. Makes e4mc (6.0 or newer) and Krypton Reno / Krypton FNP (0.2.28.1-1.21.1) work in the same game.
Active only when both mod ids, `e4mc` and `krypton_fnp`, are loaded. With either one missing, no mixin is applied.

## Fixed: worlds fail to open ("Failed to connect to the server", "Disconnected")

- Both mods `@Redirect` the same call, `Crypt.getCipher(int, Key)` in `ServerLoginPacketListenerImpl.handleKey`, at priority 1000.
- Mixin applies one redirect and skips the other ("@Redirect conflict" in the log).
- The skipped one has `require = 1` (its config's `defaultRequire`), so the injection check fails and `ServerLoginPacketListenerImpl` never loads.
- Without that class no player can log in, so even the integrated server of a single player world never accepts its own player.
- Fix: Krypton's mixin `one.pkg.kfnp.mixin.network.pipeline.encryption.ServerLoginPacketListenerImplMixin` is cancelled with a MixinSquared `MixinCanceller`, so e4mc's redirect applies alone.
- Krypton's encryption is kept for normal connections. A MixinSquared `@TargetHandler` redirect inside e4mc's `getCipher` handler replaces its inner `Crypt.getCipher` call with Krypton's `setupEncryption`.
- A redirect of `Connection.setEncryptionKey` in `handleKey` skips the vanilla cipher on normal connections, so nothing is encrypted twice. On e4mc relay connections the call passes through to e4mc's own hook, as before.

## Fixed: friends joining through an e4mc link get "inflate data is bad"

- Vanilla turns compression on from the "sent" callback of `ClientboundLoginCompressionPacket`, and sends the terminal `ClientboundGameProfilePacket` in the same tick.
- Krypton's frame prepender writes the length as a separate heap buffer when it uses the Java cipher, which is always the case on Windows.
- e4mc's relay channel completes writes of heap buffers off the Netty event loop, so Netty runs that "sent" callback as a later task.
- So on a relay the login-finished packet went out before compression was on. Krypton's compression hook then failed on `addBefore("encoder", ...)` (`NoSuchElementException`), because vanilla had already swapped `encoder` for `outbound_config` after the terminal packet.
- Fix: for relay connections (`DialtoneAddress`), the compression setup is queued on the channel's event loop right behind the compression packet, so it runs in order. The late vanilla callback then only sets the same threshold again.
- Safety net: inside Krypton's compression handler, `addBefore("decoder" / "encoder")` falls back to vanilla's anchors (`addAfter("splitter")` / `addAfter("prepender")`) when the anchor is missing.

## Fixed: client side of relay joins

- Krypton's client login (`ClientLoginMixin`) skips vanilla `setEncryptionKey` and calls its own `setupEncryption`, which bypasses e4mc's "no double encryption" hook.
- On a `DialtoneChannel` the connection is now marked encrypted and no cipher is added, matching the host, which adds none.

## Technical notes

- Mixins: `ServerLoginPacketListenerImpl` and `Connection`, both priority 1500, so e4mc's and Krypton's handlers (priority 1000) are merged first. The config plugin `CompatMixinPlugin` checks the loading mod list and registers the canceller.
- Bundles MixinSquared 0.3.9 (MIT, Bawnorton) as jar-in-jar. Coexists with other mods that use MixinSquared.
- Contains no code from Krypton (LGPL-3.0) or e4mc (MIT). It only calls Krypton's `ClientConnectionEncryptionExtension.setupEncryption` and checks e4mc's `DialtoneAddress` and `DialtoneChannel` types.
- No config, recipes, tags, data files or KubeJS hooks: there is nothing to tune.
- Krypton's own e4mc fix exists in its source (1.21.1 branch, February 2026) but was never released for 1.21.1. If a Krypton build with it comes out, don't combine it with this mod untested: that build turns off the Krypton mixin whose `setupEncryption` this mod calls.

## Tested

With e4mc 6.2.3, Krypton Reno 0.2.28.1 and this mod on NeoForge 21.1.265:

- New single player world: opens. Without this mod, the same setup fails as reported.
- Open to LAN, second player joining directly (encrypted): joins. Both sides add Krypton's cipher once.
- Open to LAN, second player joining through the e4mc link: joins.
- Dedicated server in offline mode: joins.
- Dedicated server in online mode: the encrypted handshake completes with Krypton's cipher on both sides.
- A TerraFirmaCraft modpack of about 160 mods: a new world opens, and e4mc's link comes up.

Not tested: real Mojang accounts on both ends, Linux and macOS (where Krypton may use its native cipher), and other Krypton forks.
