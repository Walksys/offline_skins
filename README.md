# Offline Skins

![Offline Skins icon](src/main/resources/assets/offlineskins/icon.png)

Fabric mod for **Minecraft Java Edition 26.1**. It loads username-named PNG skins and capes from separate folders and can relay each player's assets to other modded clients through a modded server.

- **Minecraft:** Java Edition 26.1
- **Java:** 25
- **Mod loader:** Fabric Loader
- **Required library:** Fabric API
- **License:** MIT
- **Source:** https://github.com/Walksys/offline_skins
- **Release:** [Offline Skins 1.0.0 for Minecraft 26.1](https://github.com/Walksys/offline_skins/releases/tag/mc-26.1-v1.0.0)

## Install

1. Install Minecraft Java Edition 26.1, Java 25, Fabric Loader, and Fabric API.
2. Download `offline-skins-1.0.0.jar` from the [26.1 GitHub Release](https://github.com/Walksys/offline_skins/releases/tag/mc-26.1-v1.0.0) and put it in the Fabric `mods` folder.
3. Launch the game once. The mod creates these folders in the game directory:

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

Do not put PNGs in `mods` or inside the mod JAR. Skin PNGs must be 64×64 or legacy 64×32. Cape PNGs must be 64×32. Each image must be no larger than 64 KiB. Invalid files are ignored and logged. Optional skin model suffixes are `_slim` and `_classic`, for example `skin/Steve123_slim.png`.

Local files override the named player's appearance only on your client. A file for another username is not uploaded as that player's identity.

## Commands

`/skin set <player>` copies a shareable PNG skin known to the mod for a player currently in the world or server. The source player must use Offline Skins and have a valid skin PNG available locally or through the server. A shareable cape is copied when available. Your selected appearance is sent to other modded clients through the server.

`/skin delete` removes your `/skin set` override and restores your own matching local skin and cape, if present, or the normal Minecraft appearance. The command does not fetch arbitrary Mojang account skins by username.

## Multiplayer and offline-mode servers

For live sharing, install this same Minecraft 26.1 build on the server and every participating client. Each client uploads only the skin and cape whose filenames match its own in-game username. The server validates those assets and relays them to other modded clients. Offline mode uses the sender's in-game name; an online Mojang UUID is not required. Players without the mod do not receive these custom textures. The server keeps each asset in memory only while its owner remains connected.

A client-side file for someone else's username is never relayed as that player's own identity. On each client, a local file takes precedence over a received asset.

## Build from source

Install Java 25 and run `./gradlew clean test build`. The distributable JAR is written to `build/libs/offline-skins-1.0.0.jar`. This release uses Gradle Wrapper 9.5.0, Fabric Loom 1.17.19 (non-remapping), Fabric Loader 0.20.1, and Fabric API 0.145.1+26.1.

## Project links

- Source code: https://github.com/Walksys/offline_skins
- Releases: https://github.com/Walksys/offline_skins/releases
- Issue tracker: https://github.com/Walksys/offline_skins/issues
