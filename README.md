# Games

Umasankar's games, kept apart from the LAIKA apps and signed with their own key.

- **Tonic** (`tonic/`): a capsule puzzle with music and levels, one or two players.
- **Twain** (`twain/`): ten two-player games on one phone or two.
- **Monsoon** (`monsoon/`): an original 16-bit style jungle run, one player, offline.

Neither game asks for the door into the LAIKA apps or reads the list of other apps. They use the Wi-Fi only to find
a second phone on the same network.

## Workflows

- **Make the games signing key**: run once. It makes the key, locked with the secret `KEYSTORE_PASSWORD`, and leaves
  it as `KEYSTORE_BASE64.txt` on the run's page for a day. Save that text as the secret `KEYSTORE_BASE64`.
- **Build a game**: tests, builds, signs with the games key and publishes a release (`tonic-v…`, `twain-v…`, `monsoon-v…`).
- **Build Monsoon test**: on a push to the `monsoon` branch, tests and a signed test APK kept on the run's page.
- **Check the games**: on every push, tests and an unsigned build of each game.

Each game's `preview/` folder is a plain-JVM build of its core: tests, screenshots and sound previews without
an Android SDK.
