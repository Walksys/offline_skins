package dev.walksys.offlineskins.server;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;

public final class SkinValidator {
    private static final int MAX_BYTES = 64 * 1024;
    private SkinValidator() { }

    public static boolean isValidPng(byte[] bytes) {
        return isValidImage(bytes, false);
    }

    public static boolean isValidCapePng(byte[] bytes) {
        return isValidImage(bytes, true);
    }

    private static boolean isValidImage(byte[] bytes, boolean cape) {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES) return false;
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) return false;
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return false;
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!"png".equalsIgnoreCase(reader.getFormatName())) return false;
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width != 64 || (cape ? height != 32 : height != 64 && height != 32)) return false;
                return reader.read(0) != null;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches("[A-Za-z0-9_]{1,16}");
    }
}
