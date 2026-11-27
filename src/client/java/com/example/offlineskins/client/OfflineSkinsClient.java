package com.example.offlineskins.client;

import com.example.offlineskins.OfflineSkinsMod;
import com.example.offlineskins.network.SkinSyncPayload;
import com.example.offlineskins.network.SkinUploadPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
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
        reloadKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.offlineskins.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, category));
        ClientPlayNetworking.registerGlobalReceiver(SkinSyncPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().execute(() -> SkinRegistry.registerRemote(payload.username(), payload.png(), payload.slim(), payload.cape())));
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
        OfflineSkinsMod.LOGGER.info("Local skin folder: {}", loader.folder());
    }

    private static void reloadLocal(boolean force) {
        Map<SkinFileLoader.SkinFileKey, SkinFileLoader.LoadedSkin> current = loader.findAll();
        Set<SkinFileLoader.SkinFileKey> liveKeys = new HashSet<>(current.keySet());
        for (SkinFileLoader.SkinFileKey previouslyApplied : new HashSet<>(appliedSignatures.keySet())) {
            if (!liveKeys.contains(previouslyApplied)) {
                SkinRegistry.removeLocal(previouslyApplied.username(), previouslyApplied.cape());
                appliedSignatures.remove(previouslyApplied);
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
            OfflineSkinsMod.LOGGER.info("Loaded local {} {} for {} (private client override)",
                    skin.cape() ? "cape" : "skin", skin.path().getFileName(), skin.owner());
            if (localName != null && key.username().equals(localName.toLowerCase(Locale.ROOT))
                    && Minecraft.getInstance().getConnection() != null
                    && ClientPlayNetworking.canSend(SkinUploadPayload.TYPE)) {
                ClientPlayNetworking.send(new SkinUploadPayload(localName, skin.cape(), skin.slim(), skin.bytes()));
            }
        }
    }
}
