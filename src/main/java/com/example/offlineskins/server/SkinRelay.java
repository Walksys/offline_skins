package com.example.offlineskins.server;

import com.example.offlineskins.OfflineSkinsMod;
import com.example.offlineskins.network.SkinSyncPayload;
import com.example.offlineskins.network.SkinUploadPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinRelay {
    private static final long RESEND_COOLDOWN_MS = 5_000L;
    private static final Map<SkinKey, StoredAsset> ASSETS = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_UPLOAD = new ConcurrentHashMap<>();

    private SkinRelay() { }

    public static void receiveUpload(SkinUploadPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer sender = context.player();
        String actualName = sender.getGameProfile().name();
        if (!SkinValidator.isValidUsername(actualName) || !actualName.equalsIgnoreCase(payload.username())) {
            OfflineSkinsMod.LOGGER.warn("Rejected skin/cape upload with mismatched name from {}", actualName);
            return;
        }
        byte[] png = payload.png();
        boolean valid = payload.cape() ? SkinValidator.isValidCapePng(png) : SkinValidator.isValidPng(png);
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
        String contentHash = hash(png);
        StoredAsset asset = new StoredAsset(actualName, payload.cape(), payload.slim(), png, contentHash);
        ASSETS.keySet().removeIf(key -> key.username.equals(nameKey) && key.cape == payload.cape());
        ASSETS.put(new SkinKey(nameKey, payload.cape()), asset);
        SkinSyncPayload relay = new SkinSyncPayload(asset.username, asset.cape, asset.slim, asset.png);
        for (ServerPlayer recipient : PlayerLookup.all(context.server())) {
            if (recipient != sender && ServerPlayNetworking.canSend(recipient, SkinSyncPayload.TYPE)) {
                ServerPlayNetworking.send(recipient, relay);
            }
        }
    }

    public static void registerLifecycle() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer joining = handler.player;
            server.execute(() -> {
                for (StoredAsset asset : ASSETS.values()) {
                    if (!asset.username.equalsIgnoreCase(joining.getGameProfile().name())) sendIfSupported(joining, asset);
                }
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            String name = handler.player.getGameProfile().name().toLowerCase(Locale.ROOT);
            server.execute(() -> {
                ASSETS.keySet().removeIf(key -> key.username.equals(name));
                LAST_UPLOAD.remove(name + ":skin");
                LAST_UPLOAD.remove(name + ":cape");
            });
        });
    }

    private static void sendIfSupported(ServerPlayer recipient, StoredAsset asset) {
        if (ServerPlayNetworking.canSend(recipient, SkinSyncPayload.TYPE)) {
            ServerPlayNetworking.send(recipient, new SkinSyncPayload(asset.username, asset.cape, asset.slim, asset.png));
        }
    }

    private static String hash(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private record StoredAsset(String username, boolean cape, boolean slim, byte[] png, String contentHash) {
        private StoredAsset { png = Arrays.copyOf(png, png.length); }
    }
    private record SkinKey(String username, boolean cape) { }
}
