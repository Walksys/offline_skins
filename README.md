# Offline Skins

Fabric mod for **Minecraft Java Edition 1.21.11 only**, built with Java 21 and official Mojang mappings. Mod id: `offlineskins`; package: `com.example.offlineskins`.

The checked build pins Gradle Wrapper **8.14.3**, Fabric Loom **1.13.6**, Fabric Loader **0.20.1**, and Fabric API **0.141.6+1.21.11**. Loom 1.13.6 is used with its `fabric-loom` plugin marker and official Mojang mappings. These are chosen compatible versions, not Minecraft-mandated minimums. This cape-capable build deliberately keeps the initial mod version at **1.0.0**.

## Build

Install Java 21, then run `./gradlew build` in this folder. The distributable jar is written to `build/libs/offline-skins-1.0.0.jar`. The wrapper files are included. The project passed `./gradlew clean build` in the implementation environment.

## Project tree

```text
offline-skins/
├── .gitignore
├── LICENSE
├── README.md
├── build.gradle
├── gradle.properties
├── settings.gradle
├── gradlew
├── gradlew.bat
├── gradle/wrapper/gradle-wrapper.jar
├── gradle/wrapper/gradle-wrapper.properties
└── src/
    ├── main/
    │   ├── java/com/example/offlineskins/OfflineSkinsMod.java
    │   ├── java/com/example/offlineskins/network/SkinSyncPayload.java
    │   ├── java/com/example/offlineskins/network/SkinUploadPayload.java
    │   ├── java/com/example/offlineskins/server/SkinRelay.java
    │   ├── java/com/example/offlineskins/server/SkinValidator.java
    │   └── resources/
    │       ├── assets/offlineskins/lang/en_us.json
    │       ├── fabric.mod.json
    │       └── offlineskins.client.mixins.json
    └── client/
        └── java/com/example/offlineskins/
            ├── client/OfflineSkinsClient.java
            ├── client/SkinFileLoader.java
            ├── client/SkinRegistry.java
            └── mixin/client/
                ├── PlayerInfoMixin.java
                └── SkinTextureDownloaderAccessor.java
```

## Install and skin files

Install the same mod jar and Fabric API on each client. For multiplayer sharing, install the jar and Fabric API on the dedicated server too. The integrated server used by a LAN host runs when the host has the mod installed.

On first client launch the mod creates `<game directory>/offline_skins/`. Put a standard skin PNG there using the target player's in-game username, for example `offline_skins/Steve123.png`. To add a cape, use the same username plus `_cape`, for example `offline_skins/Steve123_cape.png`. The cape is rendered over the player's skin; use the cape image itself, not an archive or a player skin. Skin images must be 64x64 or legacy 64x32 PNGs; cape images must be 64x32 PNGs. Every file must be at most 64 KiB. Matching ignores filename case. Invalid files log a warning and do not crash the client. A 64x32 legacy skin is expanded by Minecraft's own 1.21.11 legacy-skin processor; capes are loaded in their native 64x32 layout. F6 forces a reload; file changes are also polled automatically.

Model selection: `<username>_slim.png` forces slim arms and `<username>_classic.png` forces wide/classic arms. Either override takes precedence over `<username>.png`. Without a suffix override, the implementation checks pixel `(54,20)`: fully transparent means slim; any non-zero alpha means classic. The rule is deliberately deterministic; use a suffix if the pixel is ambiguous or an editor has flattened transparency. If more than one variant exists, `_slim` wins over `_classic`, which wins over the plain filename.

## Offline multiplayer

When this mod is also on the server, clients upload their own validated skin and cape in bounded custom payloads after joining. The server validates the sender name, image dimensions, PNG decoding, payload size and per-asset resend interval; it never accepts an arbitrary claimed username. It relays accepted skins and capes to other modded clients and sends its in-memory set to new clients. The server associates these assets with the in-game username, not an online Mojang UUID, and removes them when that player disconnects. This works on supported modded offline-mode servers; both clients and the server need this same mod build for relay.

The client applies every valid username-named skin or cape file in `offline_skins` to that name's player, preferring local files over relayed assets. These files are private overrides and are never uploaded as another player's identity. Only files matching your own in-game name are eligible for server relay. A server without this mod cannot relay assets, and players without the mod will not receive custom skins/capes through this feature. Custom-payload behavior on non-Fabric servers can vary; this mod skips its optional upload when Fabric reports that the server cannot receive the payload, but a completely unmodified server should be tested with the exact server software/proxy.

## Troubleshooting

- Confirm Minecraft is exactly 1.21.11, Java is 21, and Fabric API is installed on the client (and server for relay).
- Check the game log for `Offline Skins` validation warnings. Keep files at or under 64 KiB; use 64x64 or 64x32 for skins and 64x32 for capes.
- Use `_slim.png` or `_classic.png` to override arm geometry detection.
- Press F6 after replacing a file. For live sharing, both players and the server must have the mod; the server must accept the mod's Fabric custom payloads.
- Resource packs or other skin-changing mods may conflict with the targeted `PlayerInfo.getSkin()` mixin.
- Offline server UUIDs are irrelevant to this mod: it associates transmitted skins with the sender's game-profile name.
- Use `<username>_cape.png` for a cape; `_cape` is a filename suffix, not the PNG's internal name.

## Mixins

`PlayerInfoMixin` is the only mixin that changes game behavior. It decorates the vanilla result of `PlayerInfo.getSkin()`, substituting a local or relayed body skin and/or cape independently while preserving the other vanilla texture and model properties. `SkinTextureDownloaderAccessor` is a small invoker mixin that calls the vanilla 1.21.11 64x32 conversion routine; it does not change that routine. Both are listed in the client-only mixin configuration. Client classes and entrypoints are separated from common/server code, so a dedicated server does not load the client mixins.

## Verification checklist

Before changing versions, confirm these exact 1.21.11 details in the installed artifacts:

1. `PlayerInfo.getSkin()` and the `PlayerSkin.insecure(...)` / `ClientAsset.ResourceTexture` types, because skin metadata changed in recent Minecraft releases.
2. `SkinTextureDownloader.processLegacySkin(NativeImage, String)` and its static visibility/remapping, because legacy 64x32 expansion must match vanilla exactly.
3. `DynamicTexture(Supplier<String>, NativeImage)`, `TextureManager.register(Identifier, AbstractTexture)` and `release(Identifier)`, to ensure custom textures are registered and disposed correctly.
4. `PayloadTypeRegistry.playC2S()` / `playS2C()` and `CustomPacketPayload` / `StreamCodec` types, because typed play payloads replace older channel APIs.
5. `ServerPlayNetworking.registerGlobalReceiver`, `canSend`, `send`, and `ServerPlayConnectionEvents.JOIN` / `DISCONNECT`, to verify optional transfers and cleanup.
6. The supported `@Inject` target for `PlayerInfo.getSkin()` under official Mojang mappings, because mixin selectors need correct production remapping.
7. `KeyMapping.Category.register(...)` and Fabric `KeyBindingHelper.registerKeyBinding(...)`, because the 1.21.11 key category API takes a category object rather than the older string constructor.
8. Fabric Loom's official-mappings and mixin-refmap settings against the exact Gradle wrapper and Minecraft version; Gradle/Loom/API releases are compatible choices rather than Minecraft-mandated versions.

Useful versioned references: [Fabric 1.21.11 networking guide](https://docs.fabricmc.net/1.21.11/develop/networking), [Fabric 1.21.11 Loom documentation](https://docs.fabricmc.net/1.21.11/develop/loom/), [Fabric API 0.141.6+1.21.11 Javadocs](https://maven.fabricmc.net/docs/fabric-api-0.141.6+1.21.11/), and [official Mojang 1.21.11 client mappings](https://piston-data.mojang.com/v1/objects/031a68bebf55d824f66d6573d8c752f0e1bf232a/client.txt).

## Assumptions and limitations

- The username means the current game-profile name, not a Mojang account identifier.
- Suffix filenames are checked before the plain username filename and constitute an explicit model override.
- The pixel heuristic is a deterministic fallback, not authoritative for skins whose transparency was edited away.
- Server-side PNG validation checks the format and dimensions before decoding pixel data; it does not authenticate the skin's origin.
- The project passes a full `./gradlew clean build`, and the built jar contains both client mixins plus their generated intermediary refmap. This confirms compilation and packaging, but an interactive Minecraft client/LAN runtime test was not performed in this environment.

## Install and use (English)

1. Use **Minecraft: Java Edition 1.21.11** with Java 21, Fabric Loader, and Fabric API. This project does not target Bedrock Edition.
2. Download `offline-skins-1.0.0.jar` from the [GitHub Releases page](https://github.com/Walksys/offline_skins/releases) and place it in that Minecraft profile's `mods` folder. Do not put skin/cape PNG files in `mods` or inside the JAR.
3. Launch the game once. The mod creates `offline_skins` beside `mods` in the selected game directory. Put your PNG files in that folder:
   - Skin: `<ExactPlayerName>.png`, e.g. `Walksys.png` (64x64 or legacy 64x32).
   - Cape: `<ExactPlayerName>_cape.png`, e.g. `Walksys_cape.png` (64x32).
   - Optional arm model: `<ExactPlayerName>_slim.png` or `<ExactPlayerName>_classic.png`.
4. Filenames are case-insensitive and files are limited to 64 KiB. The name must match the in-game profile name. Press the mod's reload key (default F6; it can be rebound under **Options → Controls → Key Binds**) or wait for the automatic reload.
5. A local file named for another player changes that player's appearance only on your client. To share your own skin and cape with other modded players on a supported offline-mode server, install this same mod on your client, their clients, and the server. Clients without the mod do not receive the custom textures. The server caches the assets only until the player disconnects.

## التثبيت والاستخدام (العربية)

1. تحتاج إلى **Minecraft Java Edition 1.21.11** مع Java 21 وFabric Loader وFabric API. هذا المود ليس لإصدار Bedrock.
2. نزّل `offline-skins-1.0.0.jar` من [صفحة Releases على GitHub](https://github.com/Walksys/offline_skins/releases)، وضعه في مجلد `mods` الخاص بملف تشغيل Fabric. لا تضع صور الجلد أو الكاب داخل مجلد `mods` أو داخل ملف JAR.
3. شغّل اللعبة مرة واحدة؛ سينشئ المود مجلد `offline_skins` بجانب `mods` داخل مجلد اللعبة المحدد في المشغّل. ضع ملفات PNG داخله:
   - الجلد: `<اسم_اللاعب>.png`، مثال `Walksys.png`؛ المقاس 64×64 أو 64×32 للجلد القديم.
   - الكاب: `<اسم_اللاعب>_cape.png`، مثال `Walksys_cape.png`؛ المقاس 64×32.
   - اختياريًا لتحديد شكل الذراعين: `<اسم_اللاعب>_slim.png` أو `<اسم_اللاعب>_classic.png`.
4. مطابقة الاسم لا تفرّق بين الأحرف الكبيرة والصغيرة، ويجب أن يطابق اسم اللاعب داخل اللعبة. الحد الأقصى لكل صورة 64 KiB. اضغط F6 لإعادة التحميل؛ ويمكن تغيير الزر من **Options → Controls → Key Binds**، أو انتظر إعادة التحميل التلقائية.
5. إذا وضعت ملفًا باسم لاعب آخر، فسيظهر التغيير لك أنت فقط. لمزامنة جلدك وكابك مع لاعبين آخرين في خادم offline مدعوم، يجب تثبيت **نفس المود** على جهازك وأجهزة اللاعبين الآخرين والخادم. اللاعب الذي لا يثبت المود لن تصله الصور. يحتفظ الخادم بالصور حتى مغادرة اللاعب.

## Open source

Licensed under MIT. Source code, issues, and releases: [github.com/Walksys/offline_skins](https://github.com/Walksys/offline_skins). The icon included in the mod is the image supplied by the project owner.
