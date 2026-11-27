package dev.walksys.offlineskins.client;

import dev.walksys.offlineskins.OfflineSkinsMod;
import dev.walksys.offlineskins.network.SkinSyncPayload;
import dev.walksys.offlineskins.network.SkinUploadPayload;
import dev.walksys.offlineskins.mixin.client.OptionsAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class OfflineSkinsClient implements ClientModInitializer {
    private static SkinFileLoader loader;
    private static String localName;
    private static final Map<SkinFileLoader.SkinFileKey, String> appliedSignatures = new HashMap<>();
    private static KeyMapping reloadKey;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        loader = new SkinFileLoader(Minecraft.getInstance().gameDirectory.toPath());
        localName = Minecraft.getInstance().getUser().getName();
        reloadLocal(true);
        Category category = Category.register(Identifier.fromNamespaceAndPath(OfflineSkinsMod.MOD_ID, "main"));
        reloadKey = new KeyMapping("key.offlineskins.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, category);
        OptionsAccessor options = (OptionsAccessor) Minecraft.getInstance().options;
        KeyMapping[] keyMappings = options.offlineskins$getKeyMappings();
        options.offlineskins$setKeyMappings(Arrays.copyOf(keyMappings, keyMappings.length + 1));
        options.offlineskins$getKeyMappings()[keyMappings.length] = reloadKey;
        registerCommands();
        ClientPlayNetworking.registerGlobalReceiver(SkinSyncPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().execute(() -> {
                    if (payload.remove()) SkinRegistry.removeRemote(payload.username(), payload.cape());
                    else SkinRegistry.registerRemote(payload.username(), payload.png(), payload.slim(), payload.cape());
                }));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            localName = client.getUser().getName();
            reloadLocal(true);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            localName = null;
            appliedSignatures.clear();
            Minecraft.getInstance().execute(SkinRegistry::clearAll);
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (reloadKey.consumeClick()) reloadLocal(true);
            if (localName != null && ++ticks % 20 == 0) reloadLocal(false);
        });
        OfflineSkinsMod.LOGGER.info("Local skin folders: {} and {}", loader.skinFolder(), loader.capeFolder());
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("skin")
                        .then(ClientCommands.literal("set")
                                .then(ClientCommands.argument("player", StringArgumentType.word())
                                        .executes(context -> setFromPlayer(
                                                context.getSource().getClient(),
                                                StringArgumentType.getString(context, "player")))))
                        .then(ClientCommands.literal("delete")
                                .executes(context -> deleteCommandSkin(context.getSource().getClient())))));
    }

    private static int setFromPlayer(Minecraft client, String sourceName) {
        if (localName == null || client.getConnection() == null) {
            client.gui.setOverlayMessage(Component.literal("Join a world or server before using /skin set."), false);
            return 0;
        }
        if (client.getConnection().getPlayerInfo(sourceName) == null) {
            client.gui.setOverlayMessage(Component.literal("That player is not in the current world/server."), false);
            return 0;
        }
        var skin = SkinRegistry.getSharedImage(sourceName, false);
        if (skin.isEmpty()) {
            client.gui.setOverlayMessage(Component.literal("No shareable PNG skin is available for that player. They need to join with Offline Skins and a skin PNG."), false);
            return 0;
        }
        SkinRegistry.registerCommand(localName, skin.get().png(), skin.get().slim(), false);
        sendAsset(localName, false, skin.get().slim(), false, skin.get().png());

        SkinRegistry.clearCommandCape(localName);
        var cape = SkinRegistry.getSharedImage(sourceName, true);
        if (cape.isPresent()) {
            SkinRegistry.registerCommand(localName, cape.get().png(), false, true);
            sendAsset(localName, true, false, false, cape.get().png());
        } else {
            sendFallbackOrRemove(localName, true);
        }
        client.gui.setOverlayMessage(Component.literal("Applied " + sourceName + "'s shared skin to your player and sent it to modded players."), false);
        return 1;
    }

    private static int deleteCommandSkin(Minecraft client) {
        if (localName == null) return 0;
        boolean hadOverride = SkinRegistry.hasCommandOverride(localName, false)
                || SkinRegistry.hasCommandOverride(localName, true);
        if (!hadOverride) {
            client.gui.setOverlayMessage(Component.literal("You have no /skin set override to delete."), false);
            return 0;
        }
        SkinRegistry.clearCommand(localName);
        sendFallbackOrRemove(localName, false);
        sendFallbackOrRemove(localName, true);
        client.gui.setOverlayMessage(Component.literal("Removed your /skin set override. Your own folder skin/cape or normal appearance is restored."), false);
        return 1;
    }

    private static void sendFallbackOrRemove(String username, boolean cape) {
        var local = SkinRegistry.getLocalImage(username, cape);
        if (local.isPresent()) {
            sendAsset(username, cape, local.get().slim(), false, local.get().png());
        } else {
            sendAsset(username, cape, false, true, new byte[0]);
        }
    }

    private static void sendAsset(String username, boolean cape, boolean slim, boolean remove, byte[] png) {
        if (Minecraft.getInstance().getConnection() != null
                && ClientPlayNetworking.canSend(SkinUploadPayload.TYPE)) {
            ClientPlayNetworking.send(new SkinUploadPayload(username, cape, slim, remove, png));
        }
    }

    private static void reloadLocal(boolean force) {
        Map<SkinFileLoader.SkinFileKey, SkinFileLoader.LoadedSkin> current = loader.findAll();
        Set<SkinFileLoader.SkinFileKey> liveKeys = new HashSet<>(current.keySet());
        for (SkinFileLoader.SkinFileKey previouslyApplied : new HashSet<>(appliedSignatures.keySet())) {
            if (!liveKeys.contains(previouslyApplied)) {
                SkinRegistry.removeLocal(previouslyApplied.username(), previouslyApplied.cape());
                appliedSignatures.remove(previouslyApplied);
                if (localName != null && previouslyApplied.username().equals(localName.toLowerCase(Locale.ROOT))
                        && !SkinRegistry.hasCommandOverride(localName, previouslyApplied.cape())) {
                    sendAsset(localName, previouslyApplied.cape(), false, true, new byte[0]);
                }
                OfflineSkinsMod.LOGGER.info("Removed local {} override for {}", previouslyApplied.cape() ? "cape" : "skin", previouslyApplied.username());
            }
        }
        for (Map.Entry<SkinFileLoader.SkinFileKey, SkinFileLoader.LoadedSkin> entry : current.entrySet()) {
            SkinFileLoader.SkinFileKey key = entry.getKey();
            SkinFileLoader.LoadedSkin skin = entry.getValue();
            String signature = skin.signature();
            if (!force && signature.equals(appliedSignatures.get(key))) continue;
            SkinRegistry.registerLocal(skin.owner(), skin.bytes(), skin.slim(), skin.cape());
            appliedSignatures.put(key, signature);
            OfflineSkinsMod.LOGGER.info("Loaded local {} {} for {}", skin.cape() ? "cape" : "skin", skin.path().getFileName(), skin.owner());
            if (localName != null && key.username().equals(localName.toLowerCase(Locale.ROOT))
                    && Minecraft.getInstance().getConnection() != null
                    && ClientPlayNetworking.canSend(SkinUploadPayload.TYPE)) {
                sendAsset(localName, skin.cape(), skin.slim(), false, skin.bytes());
            }
        }
    }
}
