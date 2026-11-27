package com.example.offlineskins.client;

import com.example.offlineskins.OfflineSkinsMod;
import com.example.offlineskins.server.SkinValidator;
import com.mojang.blaze3d.platform.NativeImage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SkinFileLoader {
    private static final long MAX_BYTES = 64 * 1024;
    private static final Pattern FILE_NAME = Pattern.compile("(?i)^([a-z0-9_]{1,16})(?:_(slim|classic|cape))?\\.png$");
    private final Path folder;

    public SkinFileLoader(Path gameDirectory) {
        folder = gameDirectory.resolve("offline_skins");
        try {
            Files.createDirectories(folder);
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not create offline skin folder {}", folder, exception);
        }
    }

    public Path folder() { return folder; }

    public Map<SkinFileKey, LoadedSkin> findAll() {
        Map<SkinFileKey, LoadedSkin> result = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) return result;
        try (var paths = Files.list(folder)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)).toList()) {
                Matcher matcher = FILE_NAME.matcher(path.getFileName().toString());
                if (!matcher.matches()) continue;
                String username = matcher.group(1);
                String variant = matcher.group(2);
                boolean cape = "cape".equalsIgnoreCase(variant);
                Optional<LoadedSkin> loaded = load(path, "slim".equalsIgnoreCase(variant), variant != null, cape);
                if (loaded.isEmpty()) continue;
                int priority = "slim".equalsIgnoreCase(variant) ? 3 : "classic".equalsIgnoreCase(variant) ? 2 : 1;
                SkinFileKey key = new SkinFileKey(username.toLowerCase(Locale.ROOT), cape);
                LoadedSkin previous = result.get(key);
                if (previous == null || priority > previous.priority()) {
                    LoadedSkin value = loaded.get();
                    result.put(key, new LoadedSkin(value.path(), value.bytes(), value.slim(), value.modified(), value.size(), username, cape, priority));
                }
            }
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not scan offline skin folder {}", folder, exception);
        }
        return result;
    }

    private Optional<LoadedSkin> load(Path path, boolean forcedSlim, boolean forced, boolean cape) {
        try {
            long size = Files.size(path);
            if (size <= 0 || size > MAX_BYTES) {
                OfflineSkinsMod.LOGGER.warn("Ignoring image {}: file must be between 1 byte and 64 KiB", path);
                return Optional.empty();
            }
            byte[] bytes = Files.readAllBytes(path);
            boolean valid = cape ? SkinValidator.isValidCapePng(bytes) : SkinValidator.isValidPng(bytes);
            if (!valid) {
                OfflineSkinsMod.LOGGER.warn("Ignoring {}: expected {}", path, cape ? "a valid 64x32 cape PNG" : "a valid 64x64 or 64x32 skin PNG");
                return Optional.empty();
            }
            boolean slim = cape ? false : forced ? forcedSlim : detectSlim(bytes);
            return Optional.of(new LoadedSkin(path, bytes, slim, Files.getLastModifiedTime(path).toMillis(), size, "", cape, 0));
        } catch (IOException | RuntimeException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not load image {}", path, exception);
            return Optional.empty();
        }
    }

    private boolean detectSlim(byte[] bytes) {
        try (NativeImage image = NativeImage.read(bytes)) {
            return (image.getPixel(54, 20) >>> 24) == 0;
        } catch (Exception exception) {
            OfflineSkinsMod.LOGGER.warn("Could not inspect skin model pixels in {}", folder, exception);
            return false;
        }
    }

    public record SkinFileKey(String username, boolean cape) { }
    public record LoadedSkin(Path path, byte[] bytes, boolean slim, long modified, long size,
                             String owner, boolean cape, int priority) {
        public LoadedSkin { bytes = bytes.clone(); }
        @Override public byte[] bytes() { return bytes.clone(); }
        public String signature() {
            return modified + ":" + size + ":" + Integer.toHexString(java.util.Arrays.hashCode(bytes)) + ":" + slim + ":" + cape;
        }
    }
}
