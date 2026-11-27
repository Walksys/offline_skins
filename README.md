# Offline Skins

![Offline Skins icon](src/main/resources/assets/offlineskins/icon.png)

Offline Skins is a Fabric mod for Minecraft Java Edition. It loads username-named PNG skins and capes from separate folders and can relay each player's own assets to other modded clients through a modded server.

This release targets **Minecraft Java Edition 1.21.11** only.

- **Minecraft:** Java Edition 1.21.11
- **Java:** 21
- **Mod loader:** Fabric Loader
- **Required library:** Fabric API
- **License:** MIT
- **Source:** https://github.com/Walksys/offline_skins

## Install

1. Install Minecraft Java Edition 1.21.11, Java 21, Fabric Loader, and Fabric API.
2. Download the Minecraft 1.21.11 JAR from [GitHub Releases](https://github.com/Walksys/offline_skins/releases) and put it in the Fabric `mods` folder.
3. Launch the game once. The mod creates this directory structure in the game directory:

   ```text
   offline_skins/
   ├── skin/
   └── cape/
   ```

4. Place PNGs in the matching folder. Use the player's in-game username as the filename; names are matched without regard to letter case.

   ```text
   offline_skins/skin/Steve123.png
   offline_skins/cape/Steve123.png
   ```

5. Press **F6** to reload the files, or wait for the automatic scan. The key can be rebound under **Options → Controls → Key Binds**.

Do not put PNGs in the `mods` folder or inside the mod JAR. Skin PNGs must be 64×64 or legacy 64×32. Cape PNGs must be 64×32. Each image must be no larger than 64 KiB. Invalid files are ignored and logged. Optional skin model suffixes are `_slim` and `_classic`, for example `skin/Steve123_slim.png`.

Local files override the named player's appearance only on your client. A file for another username is not uploaded as that player's identity.

## Commands

`/skin set <player>` copies the shareable skin currently known by the mod for a player present in the current world or server. The source player must be using Offline Skins and have a valid skin PNG loaded locally or shared by the server. If a shareable cape is available, it is copied too. Your selected appearance is sent to other modded clients through the server.

`/skin delete` removes your `/skin set` override and restores your own matching local skin and cape, if present, or the normal Minecraft appearance.

The command does not fetch arbitrary Mojang account skins from a username. A normal online or offline player whose skin is not available to Offline Skins as a PNG cannot be copied with this command.

## Multiplayer and offline-mode servers

For live sharing, install the same mod build on the server and on every participating client. Each client uploads only the skin and cape whose filenames match its own in-game username. The server validates those assets and relays them to other modded clients. Offline mode uses the sender's in-game name; an online Mojang UUID is not required. Players without the mod do not receive these custom textures. The server keeps each asset in memory only while its owner remains connected.

A client-side file for someone else's username is never relayed as that player's own identity. On each client, a local file takes precedence over a received asset.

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

Install Java 21 and run `./gradlew clean test build`. The distributable JAR is written to `build/libs/`. This release uses Gradle Wrapper 8.14.3, Fabric Loom 1.13.6, Fabric Loader 0.20.1, and Fabric API 0.141.6+1.21.11.

## Project links

- Source code: https://github.com/Walksys/offline_skins
- Releases: https://github.com/Walksys/offline_skins/releases
- Issue tracker: https://github.com/Walksys/offline_skins/issues
