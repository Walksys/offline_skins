package com.example.offlineskins.client;

import com.example.offlineskins.OfflineSkinsMod;
import com.example.offlineskins.mixin.client.SkinTextureDownloaderAccessor;
import com.example.offlineskins.server.SkinValidator;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinRegistry {
    private static final Map<String, PlayerAssets> LOCAL = new ConcurrentHashMap<>();
    private static final Map<String, PlayerAssets> REMOTE = new ConcurrentHashMap<>();

    private SkinRegistry() { }

    public static void registerLocal(String username, byte[] png, boolean slim, boolean cape) {
        register(username, png, slim, cape, true);
    }

    public static void registerRemote(String username, byte[] png, boolean slim, boolean cape) {
        register(username, png, slim, cape, false);
    }

    private static void register(String username, byte[] png, boolean slim, boolean cape, boolean local) {
        boolean valid = cape ? SkinValidator.isValidCapePng(png) : SkinValidator.isValidPng(png);
        if (!SkinValidator.isValidUsername(username) || !valid) {
            OfflineSkinsMod.LOGGER.warn("Refusing invalid {} {} for {}", local ? "local" : "received", cape ? "cape" : "skin", username);
            return;
        }
        String key = username.toLowerCase(Locale.ROOT);
        String kind = cape ? "cape" : "body";
        Identifier id = Identifier.fromNamespaceAndPath(OfflineSkinsMod.MOD_ID,
                "skin/" + (local ? "local/" : "remote/") + kind + "/" + key);
        NativeImage image = null;
        try {
            image = NativeImage.read(png);
            if (!cape && image.getHeight() == 32) {
                image = SkinTextureDownloaderAccessor.offlineskins$processLegacySkin(image, slim ? "slim" : "default");
            }
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.getTextureManager().release(id);
            minecraft.getTextureManager().register(id, new DynamicTexture(() -> "Offline " + kind + " " + username, image));
            image = null;
            PlayerAssets existing = (local ? LOCAL : REMOTE).getOrDefault(key, PlayerAssets.EMPTY);
            TextureData data = new TextureData(id, slim);
            PlayerAssets updated = cape ? new PlayerAssets(existing.body, data) : new PlayerAssets(data, existing.cape);
            (local ? LOCAL : REMOTE).put(key, updated);
            TextureData old = cape ? existing.cape : existing.body;
            if (old != null && !old.texture.equals(id)) minecraft.getTextureManager().release(old.texture);
        } catch (Throwable exception) {
            if (image != null) image.close();
            OfflineSkinsMod.LOGGER.warn("Could not decode/register offline {} for {}", kind, username, exception);
            remove(username, cape, local);
        }
    }

    public static PlayerSkin apply(String username, PlayerSkin vanilla) {
        if (username == null || vanilla == null) return vanilla;
        String key = username.toLowerCase(Locale.ROOT);
        PlayerAssets local = LOCAL.getOrDefault(key, PlayerAssets.EMPTY);
        PlayerAssets remote = REMOTE.getOrDefault(key, PlayerAssets.EMPTY);
        TextureData body = local.body != null ? local.body : remote.body;
        TextureData cape = local.cape != null ? local.cape : remote.cape;
        if (body == null && cape == null) return vanilla;
        ClientAsset.Texture bodyAsset = body == null ? vanilla.body() : asset(body.texture);
        ClientAsset.Texture capeAsset = cape == null ? vanilla.cape() : asset(cape.texture);
        PlayerModelType model = body == null ? vanilla.model()
                : body.slim ? PlayerModelType.SLIM : PlayerModelType.WIDE;
        return PlayerSkin.insecure(bodyAsset, capeAsset, vanilla.elytra(), model);
    }

    private static ClientAsset.ResourceTexture asset(Identifier texture) {
        // In 1.21.11, the one-argument ResourceTexture constructor derives "textures/<id>.png".
        // DynamicTexture is registered under the direct id, so provide that texture path explicitly.
        return new ClientAsset.ResourceTexture(texture, texture);
    }

    public static void removeLocal(String username, boolean cape) { remove(username, cape, true); }

    private static void remove(String username, boolean cape, boolean local) {
        if (username == null) return;
        String key = username.toLowerCase(Locale.ROOT);
        Map<String, PlayerAssets> target = local ? LOCAL : REMOTE;
        PlayerAssets existing = target.get(key);
        if (existing == null) return;
        TextureData removed = cape ? existing.cape : existing.body;
        PlayerAssets updated = cape ? new PlayerAssets(existing.body, null) : new PlayerAssets(null, existing.cape);
        if (updated.body == null && updated.cape == null) target.remove(key);
        else target.put(key, updated);
        if (removed != null) Minecraft.getInstance().getTextureManager().release(removed.texture);
    }

    public static void clearAll() {
        releaseAll(LOCAL);
        releaseAll(REMOTE);
        LOCAL.clear();
        REMOTE.clear();
    }

    private static void releaseAll(Map<String, PlayerAssets> source) {
        for (PlayerAssets assets : source.values()) {
            if (assets.body != null) Minecraft.getInstance().getTextureManager().release(assets.body.texture);
            if (assets.cape != null) Minecraft.getInstance().getTextureManager().release(assets.cape.texture);
        }
    }

    private record TextureData(Identifier texture, boolean slim) { }
    private record PlayerAssets(TextureData body, TextureData cape) {
        private static final PlayerAssets EMPTY = new PlayerAssets(null, null);
    }
}
