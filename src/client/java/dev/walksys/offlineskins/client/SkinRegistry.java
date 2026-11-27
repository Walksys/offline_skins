package dev.walksys.offlineskins.client;

import dev.walksys.offlineskins.OfflineSkinsMod;
import dev.walksys.offlineskins.mixin.client.SkinTextureDownloaderAccessor;
import dev.walksys.offlineskins.server.SkinValidator;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinRegistry {
    private static final Map<String, PlayerAssets> COMMAND = new ConcurrentHashMap<>();
    private static final Map<String, PlayerAssets> LOCAL = new ConcurrentHashMap<>();
    private static final Map<String, PlayerAssets> REMOTE = new ConcurrentHashMap<>();

    private SkinRegistry() { }

    public static void registerLocal(String username, byte[] png, boolean slim, boolean cape) {
        register(username, png, slim, cape, LOCAL, "local");
    }

    public static void registerCommand(String username, byte[] png, boolean slim, boolean cape) {
        register(username, png, slim, cape, COMMAND, "command");
    }

    public static void registerRemote(String username, byte[] png, boolean slim, boolean cape) {
        register(username, png, slim, cape, REMOTE, "remote");
    }

    private static void register(String username, byte[] png, boolean slim, boolean cape,
                                 Map<String, PlayerAssets> target, String source) {
        boolean valid = cape ? SkinValidator.isValidCapePng(png) : SkinValidator.isValidPng(png);
        if (!SkinValidator.isValidUsername(username) || !valid) {
            OfflineSkinsMod.LOGGER.warn("Refusing invalid {} {} for {}", source, cape ? "cape" : "skin", username);
            return;
        }
        String key = username.toLowerCase(Locale.ROOT);
        String kind = cape ? "cape" : "body";
        Identifier id = Identifier.fromNamespaceAndPath(OfflineSkinsMod.MOD_ID, "skin/" + source + "/" + kind + "/" + key);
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
            PlayerAssets existing = target.getOrDefault(key, PlayerAssets.EMPTY);
            TextureData data = new TextureData(id, slim, png);
            PlayerAssets updated = cape ? new PlayerAssets(existing.body, data) : new PlayerAssets(data, existing.cape);
            target.put(key, updated);
            TextureData old = cape ? existing.cape : existing.body;
            if (old != null && !old.texture.equals(id)) minecraft.getTextureManager().release(old.texture);
        } catch (Throwable exception) {
            if (image != null) image.close();
            OfflineSkinsMod.LOGGER.warn("Could not decode/register {} for {}", kind, username, exception);
            remove(username, cape, target);
        }
    }

    public static Optional<SharedImage> getSharedImage(String username, boolean cape) {
        if (username == null) return Optional.empty();
        String key = username.toLowerCase(Locale.ROOT);
        TextureData data = find(COMMAND, key, cape);
        if (data == null) data = find(LOCAL, key, cape);
        if (data == null) data = find(REMOTE, key, cape);
        return data == null ? Optional.empty() : Optional.of(new SharedImage(data.png, data.slim));
    }

    private static TextureData find(Map<String, PlayerAssets> source, String key, boolean cape) {
        PlayerAssets assets = source.get(key);
        return assets == null ? null : cape ? assets.cape : assets.body;
    }

    public static Optional<SharedImage> getLocalImage(String username, boolean cape) {
        if (username == null) return Optional.empty();
        TextureData data = find(LOCAL, username.toLowerCase(Locale.ROOT), cape);
        return data == null ? Optional.empty() : Optional.of(new SharedImage(data.png, data.slim));
    }

    public static void clearCommandCape(String username) { remove(username, true, COMMAND); }

    public static boolean hasCommandOverride(String username, boolean cape) {
        return find(COMMAND, username.toLowerCase(Locale.ROOT), cape) != null;
    }

    public static PlayerSkin apply(String username, PlayerSkin vanilla) {
        if (username == null || vanilla == null) return vanilla;
        String key = username.toLowerCase(Locale.ROOT);
        TextureData body = first(key, false);
        TextureData cape = first(key, true);
        if (body == null && cape == null) return vanilla;
        ClientAsset.Texture bodyAsset = body == null ? vanilla.body() : asset(body.texture);
        ClientAsset.Texture capeAsset = cape == null ? vanilla.cape() : asset(cape.texture);
        PlayerModelType model = body == null ? vanilla.model() : body.slim ? PlayerModelType.SLIM : PlayerModelType.WIDE;
        return PlayerSkin.insecure(bodyAsset, capeAsset, vanilla.elytra(), model);
    }

    private static TextureData first(String key, boolean cape) {
        TextureData data = find(COMMAND, key, cape);
        if (data == null) data = find(LOCAL, key, cape);
        if (data == null) data = find(REMOTE, key, cape);
        return data;
    }

    private static ClientAsset.ResourceTexture asset(Identifier texture) {
        return new ClientAsset.ResourceTexture(texture, texture);
    }

    public static void removeLocal(String username, boolean cape) { remove(username, cape, LOCAL); }
    public static void removeRemote(String username, boolean cape) { remove(username, cape, REMOTE); }

    public static void clearCommand(String username) {
        remove(username, false, COMMAND);
        remove(username, true, COMMAND);
    }

    private static void remove(String username, boolean cape, Map<String, PlayerAssets> target) {
        if (username == null) return;
        String key = username.toLowerCase(Locale.ROOT);
        PlayerAssets existing = target.get(key);
        if (existing == null) return;
        TextureData removed = cape ? existing.cape : existing.body;
        PlayerAssets updated = cape ? new PlayerAssets(existing.body, null) : new PlayerAssets(null, existing.cape);
        if (updated.body == null && updated.cape == null) target.remove(key);
        else target.put(key, updated);
        if (removed != null) Minecraft.getInstance().getTextureManager().release(removed.texture);
    }

    public static void clearAll() {
        releaseAll(COMMAND);
        releaseAll(LOCAL);
        releaseAll(REMOTE);
        COMMAND.clear();
        LOCAL.clear();
        REMOTE.clear();
    }

    private static void releaseAll(Map<String, PlayerAssets> source) {
        for (PlayerAssets assets : source.values()) {
            if (assets.body != null) Minecraft.getInstance().getTextureManager().release(assets.body.texture);
            if (assets.cape != null) Minecraft.getInstance().getTextureManager().release(assets.cape.texture);
        }
    }

    public record SharedImage(byte[] png, boolean slim) {
        public SharedImage { png = png.clone(); }
        @Override public byte[] png() { return png.clone(); }
    }
    private record TextureData(Identifier texture, boolean slim, byte[] png) {
        private TextureData { png = png.clone(); }
    }
    private record PlayerAssets(TextureData body, TextureData cape) {
        private static final PlayerAssets EMPTY = new PlayerAssets(null, null);
    }
}
