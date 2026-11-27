# Offline Skins

![Offline Skins icon](src/main/resources/assets/offlineskins/icon.png)

Offline Skins is a Fabric mod for Minecraft Java Edition. It loads username-named PNG skins and capes from separate folders and can relay each player's assets to other modded clients through a modded server.

## One release, six Minecraft builds

The single [Offline Skins 1.0.0 GitHub Release](https://github.com/Walksys/offline_skins/releases/tag/v1.0.0) contains a separate mod JAR for each supported Minecraft version. **There is no single JAR that works with every version.** Download only the JAR whose Minecraft version matches your game. Matching source archives and SHA-256 checksums are included in that same release.

| Minecraft | Java | Mod JAR in the release | Source |
|---|---:|---|---|
| 1.20.1 | 17 | `offline-skins-1.0.0-1.20.1.jar` | [release/mc-1.20.1](https://github.com/Walksys/offline_skins/tree/release/mc-1.20.1) |
| 1.21.1 | 21 | `offline-skins-1.0.0-1.21.1.jar` | [release/mc-1.21.1](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.1) |
| 1.21.4 | 21 | `offline-skins-1.0.0-1.21.4.jar` | [release/mc-1.21.4](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.4) |
| 1.21.5 | 21 | `offline-skins-1.0.0-1.21.5.jar` | [release/mc-1.21.5](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.5) |
| 1.21.11 | 21 | `offline-skins-1.0.0-1.21.11.jar` | [release/mc-1.21.11](https://github.com/Walksys/offline_skins/tree/release/mc-1.21.11) |
| 26.1 | 25 | `offline-skins-1.0.0-26.1.jar` | [main](https://github.com/Walksys/offline_skins/tree/main) |

Each build has its own matching `-sources.jar` in the release. The default `main` branch contains the Minecraft 26.1 build; the other Minecraft versions have dedicated source branches.

## Install

1. Install the Minecraft Java Edition version and Java version shown in the table above, along with Fabric Loader and Fabric API.
2. Download the matching JAR from the [1.0.0 Release](https://github.com/Walksys/offline_skins/releases/tag/v1.0.0) and place it in the Fabric `mods` folder.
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

Do not put PNGs in the `mods` folder or inside the mod JAR. Skin PNGs must be 64×64 or legacy 64×32. Cape PNGs must be 64×32. Each image must be no larger than 64 KiB. Invalid files are ignored and logged. Optional skin model suffixes are `_slim` and `_classic`, for example `skin/Steve123_slim.png`.

Local files override the named player's appearance only on your client. A file for another username is not uploaded as that player's identity.

## Commands

`/skin set <player>` copies a shareable PNG skin known to the mod for a player currently in the world or server. The source player must use Offline Skins and have a valid skin PNG available locally or through the server. A shareable cape is copied when available. Your selected appearance is sent to other modded clients through the server.

`/skin delete` removes your `/skin set` override and restores your own matching local skin and cape, if present, or the normal Minecraft appearance. The command does not fetch arbitrary Mojang account skins by username.

## Multiplayer and offline-mode servers

For live sharing, install the same Minecraft-version build on the server and on every participating client. Each client uploads only the skin and cape whose filenames match its own in-game username. The server validates those assets and relays them to other modded clients. Offline mode uses the sender's in-game name; an online Mojang UUID is not required. Players without the mod do not receive these custom textures. The server keeps each asset in memory only while its owner remains connected.

A client-side file for someone else's username is never relayed as that player's own identity. On each client, a local file takes precedence over a received asset.

## Build from source

The `main` branch targets Minecraft 26.1 and requires Java 25. Check out the source branch listed in the table for another Minecraft version. Run `./gradlew clean test build` from that version's project directory. Each release build was compiled for its exact Minecraft target.

## Project links

- Source code: https://github.com/Walksys/offline_skins
- Single release with all version JARs: https://github.com/Walksys/offline_skins/releases/tag/v1.0.0
- Issue tracker: https://github.com/Walksys/offline_skins/issues
