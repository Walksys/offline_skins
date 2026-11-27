package dev.walksys.offlineskins.server;

import dev.walksys.offlineskins.OfflineSkinsMod;
import dev.walksys.offlineskins.network.SkinSyncPayload;
import dev.walksys.offlineskins.network.SkinUploadPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinRelay {
    private static final long RESEND_COOLDOWN_MS = 1_000L;
    private static final Map<SkinKey, StoredAsset> ASSETS = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_UPLOAD = new ConcurrentHashMap<>();

    private SkinRelay() { }

    public static void receiveUpload(SkinUploadPayload payload, ServerPlayer sender, MinecraftServer server) {
        String actualName = sender.getGameProfile().getName();
        if (!SkinValidator.isValidUsername(actualName) || !actualName.equalsIgnoreCase(payload.username())) {
            OfflineSkinsMod.LOGGER.warn("Rejected skin/cape upload with mismatched name from {}", actualName);
            return;
        }
        byte[] png = payload.png();
        boolean valid = payload.remove() || (payload.cape() ? SkinValidator.isValidCapePng(png) : SkinValidator.isValidPng(png));
        if (!valid) {
            OfflineSkinsMod.LOGGER.warn("Rejected invalid {} PNG from {}", payload.cape() ? "cape" : "skin", actualName);
            return;
        }
        String nameKey = actualName.toLowerCase(Locale.ROOT);
        String uploadKey = nameKey + (payload.cape() ? ":cape" : ":skin");
        long now = System.currentTimeMillis();
        Long previous = LAST_UPLOAD.putIfAbsent(uploadKey, now);
        if (previous != null && now - previous < RESEND_COOLDOWN_MS) {
            OfflineSkinsMod.LOGGER.warn("Rate-limited {} upload from {}", payload.cape() ? "cape" : "skin", actualName);
            return;
        }
        LAST_UPLOAD.put(uploadKey, now);
        SkinKey assetKey = new SkinKey(nameKey, payload.cape());
        StoredAsset asset;
        if (payload.remove()) {
            ASSETS.remove(assetKey);
            asset = new StoredAsset(actualName, payload.cape(), payload.slim(), true, new byte[0]);
        } else {
            asset = new StoredAsset(actualName, payload.cape(), payload.slim(), false, png);
            ASSETS.put(assetKey, asset);
        }
        SkinSyncPayload relay = new SkinSyncPayload(asset.username, asset.cape, asset.slim, asset.remove, asset.png);
        for (ServerPlayer recipient : PlayerLookup.all(server)) {
            if (recipient != sender && ServerPlayNetworking.canSend(recipient, OfflineSkinsMod.SYNC_ID)) {
                send(recipient, relay);
            }
        }
    }

    public static void registerLifecycle() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer joining = handler.player;
            server.execute(() -> {
                for (StoredAsset asset : ASSETS.values()) {
                    if (!asset.username.equalsIgnoreCase(joining.getGameProfile().getName())) sendIfSupported(joining, asset);
                }
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            String name = handler.player.getGameProfile().getName().toLowerCase(Locale.ROOT);
            server.execute(() -> {
                ASSETS.keySet().removeIf(key -> key.username.equals(name));
                LAST_UPLOAD.remove(name + ":skin");
                LAST_UPLOAD.remove(name + ":cape");
            });
        });
    }

    private static void send(ServerPlayer player, SkinSyncPayload payload) { FriendlyByteBuf buf=new FriendlyByteBuf(Unpooled.buffer()); SkinSyncPayload.write(buf,payload); ServerPlayNetworking.send(player,OfflineSkinsMod.SYNC_ID,buf); }
    private static void sendIfSupported(ServerPlayer recipient, StoredAsset asset) {
        if (ServerPlayNetworking.canSend(recipient, OfflineSkinsMod.SYNC_ID)) {
            send(recipient, new SkinSyncPayload(asset.username, asset.cape, asset.slim, asset.remove, asset.png));
        }
    }

    private record StoredAsset(String username, boolean cape, boolean slim, boolean remove, byte[] png) {
        private StoredAsset { png = Arrays.copyOf(png, png.length); }
    }
    private record SkinKey(String username, boolean cape) { }
}
