# e4mc Krypton Compat

A small NeoForge 1.21.1 mod by Travelboy22 that lets **e4mc** and **Krypton FNP (Krypton Reno)** run in the same game.

Without it, worlds fail to open with "Failed to connect to the server", and friends joining over the e4mc relay get
"inflate data is bad". Krypton keeps its faster encryption and compression; e4mc relay connections work as e4mc intends.
It does nothing unless both mods are installed. Install it wherever e4mc and Krypton are both installed: the host's game,
each friend's game, and a dedicated server only if that server runs both.

Tested with e4mc 6.2.3 and Krypton FNP 0.2.28.1-1.21.1 on NeoForge 21.1.265.
The full cause analysis is in `_FINALS/specs/e4mc-krypton-compat.md` in the modding folder, and the technical
changes are in `CHANGELOG.md`.

Branch: `1.21.1` only (NeoForge). There is no 1.20.1 version.

## What it changes
- Cancels Krypton's server login cipher mixin (it collides with e4mc's and stops the login class from loading) and runs
  Krypton's cipher setup from inside e4mc's hook instead.
- On e4mc relay connections: the joining client adds no cipher (the host adds none), and the host turns compression on in
  the right order.

Bundles MixinSquared (MIT, by Bawnorton). Contains no code from Krypton or e4mc.

## Building and testing
- `1.21.1/gradlew build` makes `build/libs/e4mckryptoncompat-<version>+1.21.1.jar`.
- Dev runs include e4mc and Krypton. `-PnoCompat` switches this mod off (reproduces the bug); `-PnoKrypton` / `-PnoE4mc`
  leave a mod out.
- `src/devtest` is a dev-only helper mod (never in the jar). It skips the client's Mojang session check so offline dev
  accounts reach the encrypted key exchange, and logs pipeline handler names.

License: MIT.
