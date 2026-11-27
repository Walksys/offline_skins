package dev.walksys.offlineskins.client;

import dev.walksys.offlineskins.OfflineSkinsMod;
import dev.walksys.offlineskins.server.SkinValidator;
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
    private static final Pattern SKIN_FILE = Pattern.compile("(?i)^([a-z0-9_]{1,16})(?:_(slim|classic))?\\.png$");
    private static final Pattern CAPE_FILE = Pattern.compile("(?i)^([a-z0-9_]{1,16})(?:_cape)?\\.png$");
    private final Path root;
    private final Path skinFolder;
    private final Path capeFolder;

    public SkinFileLoader(Path gameDirectory) {
        root = gameDirectory.resolve("offline_skins");
        skinFolder = root.resolve("skin");
        capeFolder = root.resolve("cape");
        try {
            Files.createDirectories(skinFolder);
            Files.createDirectories(capeFolder);
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not create offline skin/cape folders under {}", root, exception);
        }
    }

    public Path folder() { return root; }
    public Path skinFolder() { return skinFolder; }
    public Path capeFolder() { return capeFolder; }

    public Map<SkinFileKey, LoadedSkin> findAll() {
        Map<SkinFileKey, LoadedSkin> result = new LinkedHashMap<>();
        scanSkins(skinFolder, result, 20);
        scanCapes(capeFolder, result, 20);
        // Backward compatibility for files placed directly in offline_skins before split folders existed.
        scanLegacyRoot(result);
        return result;
    }

    private void scanSkins(Path directory, Map<SkinFileKey, LoadedSkin> result, int folderPriority) {
        if (!Files.isDirectory(directory)) return;
        try (var paths = Files.list(directory)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)).toList()) {
                Matcher matcher = SKIN_FILE.matcher(path.getFileName().toString());
                if (!matcher.matches()) continue;
                String username = matcher.group(1);
                String variant = matcher.group(2);
                boolean forced = variant != null;
                boolean slim = "slim".equalsIgnoreCase(variant);
                int priority = folderPriority + ("slim".equalsIgnoreCase(variant) ? 3 : "classic".equalsIgnoreCase(variant) ? 2 : 1);
                loadAndKeep(path, username, false, slim, forced, priority, result);
            }
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not scan skin folder {}", directory, exception);
        }
    }

    private void scanCapes(Path directory, Map<SkinFileKey, LoadedSkin> result, int folderPriority) {
        if (!Files.isDirectory(directory)) return;
        try (var paths = Files.list(directory)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)).toList()) {
                Matcher matcher = CAPE_FILE.matcher(path.getFileName().toString());
                if (!matcher.matches()) continue;
                loadAndKeep(path, matcher.group(1), true, false, true, folderPriority, result);
            }
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not scan cape folder {}", directory, exception);
        }
    }

    private void scanLegacyRoot(Map<SkinFileKey, LoadedSkin> result) {
        if (!Files.isDirectory(root)) return;
        try (var paths = Files.list(root)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)).toList()) {
                String filename = path.getFileName().toString();
                Matcher capeMatcher = Pattern.compile("(?i)^([a-z0-9_]{1,16})_cape\\.png$").matcher(filename);
                if (capeMatcher.matches()) {
                    loadAndKeep(path, capeMatcher.group(1), true, false, true, 10, result);
                    continue;
                }
                Matcher skinMatcher = SKIN_FILE.matcher(filename);
                if (!skinMatcher.matches()) continue;
                String variant = skinMatcher.group(2);
                loadAndKeep(path, skinMatcher.group(1), false, "slim".equalsIgnoreCase(variant), variant != null,
                        10 + ("slim".equalsIgnoreCase(variant) ? 3 : "classic".equalsIgnoreCase(variant) ? 2 : 1), result);
            }
        } catch (IOException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not scan legacy skin folder {}", root, exception);
        }
    }

    private void loadAndKeep(Path path, String username, boolean cape, boolean forcedSlim, boolean forced,
                             int priority, Map<SkinFileKey, LoadedSkin> result) {
        Optional<LoadedSkin> loaded = load(path, username, cape, forcedSlim, forced, priority);
        if (loaded.isEmpty()) return;
        SkinFileKey key = new SkinFileKey(username.toLowerCase(Locale.ROOT), cape);
        LoadedSkin previous = result.get(key);
        if (previous == null || priority > previous.priority()) result.put(key, loaded.get());
    }

    private Optional<LoadedSkin> load(Path path, String owner, boolean cape, boolean forcedSlim,
                                      boolean forced, int priority) {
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
            return Optional.of(new LoadedSkin(path, bytes, slim, Files.getLastModifiedTime(path).toMillis(), size, owner, cape, priority));
        } catch (IOException | RuntimeException exception) {
            OfflineSkinsMod.LOGGER.warn("Could not load image {}", path, exception);
            return Optional.empty();
        }
    }

    private boolean detectSlim(byte[] bytes) {
        try (NativeImage image = NativeImage.read(bytes)) {
            return (image.getPixelRGBA(54, 20) >>> 24) == 0;
        } catch (Exception exception) {
            OfflineSkinsMod.LOGGER.warn("Could not inspect skin model pixels in {}", root, exception);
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
