# Offline Skins

![Offline Skins icon](src/main/resources/assets/offlineskins/icon.png)

Fabric mod for **Minecraft Java Edition 26.1**. It loads local player skins and capes and can relay each player's own assets to other modded clients on a modded offline-mode server.

- **Minecraft:** Java Edition 26.1 only in this release
- **Java:** 25
- **Mod loader:** Fabric Loader
- **Required library:** Fabric API
- **License:** MIT
- **Source:** https://github.com/Walksys/offline_skins

## Install

1. Install Minecraft Java Edition 26.1, Java 25, Fabric Loader, and Fabric API.
2. Download `offline-skins-1.0.0.jar` from [GitHub Releases](https://github.com/Walksys/offline_skins/releases) and put it in the `mods` folder of the Fabric game directory.
3. Launch the game once. The mod creates this directory structure:

   ```text
   <game directory>/offline_skins/
   ├── skin/
   └── cape/
   ```

4. Put PNG images into the matching folder. The filename must be the player's in-game username, ignoring upper/lowercase:

   ```text
   offline_skins/skin/Steve123.png
   offline_skins/cape/Steve123.png
   ```

5. Press **F6** to reload now, or wait for the automatic file scan. The key can be rebound in **Options → Controls → Key Binds**.

Do not put PNG images in `mods` or inside the JAR. Skin PNGs must be 64×64 or legacy 64×32. Cape PNGs must be 64×32. Each image must be no larger than 64 KiB. Invalid files are ignored and logged without crashing the client. Optional skin model suffixes are `_slim` and `_classic`, for example `skin/Steve123_slim.png`.

Files placed in these per-player folders override that player's appearance only on the local client. You can therefore install a skin/cape for yourself or for another player you want to see differently.

## Commands

`/skin set <player>` copies a shareable PNG skin known to the mod for a player currently in the world or server. The source player must use Offline Skins and have a valid skin PNG available locally or through the server. A shareable cape is copied when available. The selected appearance is sent to other modded clients through a modded server.

`/skin delete` removes your `/skin set` override and restores your own matching local skin and cape, if present, or the normal Minecraft appearance. The command does not fetch arbitrary Mojang account skins by username.

## Multiplayer and offline-mode servers

For live sharing, install the same mod build on the server and on every participating client. Each client uploads only the skin and cape whose filenames match its own in-game username. The server validates those assets and relays them to other modded clients. In offline mode, the sender's in-game name is used to associate the assets; an online Mojang UUID is not required. Players without the mod do not receive these custom textures. The server keeps an asset in memory only while its owner remains connected.

Local files for another player's username are never relayed as if they were that player's own identity. A local file takes precedence over a received skin or cape on that client.

## Version releases

Each Minecraft version is built against its own Fabric API and toolchain. Use the JAR matching the Minecraft version in your launcher; do not mix builds between versions.

| Minecraft | Java | GitHub release | Source |
|---|---:|---|---|
| 1.20.1 | 17 | [1.0.0](https://github.com/Walksys/offline_skins/releases/tag/mc-1.20.1-v1.0.0) | [release/mc-1.20.1](https://github.com/Walksys/offline_skins/tree/release/mc-1.20.1) |
| 1.21.1 | 21 | [1.0.0](https://github.com/Walksys/offline_skins/releases/tag/mc-1.21.1-v1.0.0) | [release/mc-1.21.1](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.1) |
| 1.21.4 | 21 | [1.0.0](https://github.com/Walksys/offline_skins/releases/tag/mc-1.21.4-v1.0.0) | [release/mc-1.21.4](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.4) |
| 1.21.5 | 21 | [1.0.0](https://github.com/Walksys/offline_skins/releases/tag/mc-1.21.5-v1.0.0) | [release/mc-1.21.5](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.5) |
| 1.21.11 | 21 | [1.1.0](https://github.com/Walksys/offline_skins/releases/tag/v1.1.0) | [main](https://github.com/Walksys/offline_skins/tree/main) |
| 26.1 | 25 | [1.0.0](https://github.com/Walksys/offline_skins/releases/tag/mc-26.1-v1.0.0) | [release/mc-26.1](https://github.com/Walksys/offline_skins/tree/release/mc-26.1) |

## Build from source

Install Java 25 and run `./gradlew clean test build`. The distributable JAR is written to `build/libs/offline-skins-1.0.0.jar`. The build uses Gradle Wrapper 9.5.0, Fabric Loom 1.17.19 (non-remapping), Fabric Loader 0.20.1, and Fabric API 0.145.1+26.1.

## Project links

- Source code: https://github.com/Walksys/offline_skins
- Releases: https://github.com/Walksys/offline_skins/releases
- Issue tracker: https://github.com/Walksys/offline_skins/issues
