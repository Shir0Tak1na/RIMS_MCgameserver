package io.github.shir0tak1na.rims.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;

/**
 * Installs the bundled handwritten starter loot pools only when the whole loot directory is absent.
 * Existing operator directories are never merged, overwritten, repaired or deleted.
 */
public final class LootStarterPack {
    private static final String RESOURCE_ROOT = "/io/github/shir0tak1na/rims/core/starter-loot/";
    private static final List<String> FILES =
            List.of("tags.json", "pubb_interference.json", "demo_colors.json", "draw.json");

    private LootStarterPack() {}

    /** Returns true only when this call created and populated the directory. */
    public static boolean ensureInstalled(Path lootDirectory) throws IOException {
        Objects.requireNonNull(lootDirectory, "lootDirectory");
        Path directory = lootDirectory.toAbsolutePath().normalize();
        if (Files.exists(directory)) return false;
        byte[][] payloads = new byte[FILES.size()][];
        for (int i = 0; i < FILES.size(); i++) {
            try (InputStream in = LootStarterPack.class.getResourceAsStream(RESOURCE_ROOT + FILES.get(i))) {
                if (in == null) throw new IllegalStateException("missing bundled starter loot pool: " + FILES.get(i));
                payloads[i] = in.readAllBytes();
            }
        }
        Files.createDirectories(directory);
        for (int i = 0; i < FILES.size(); i++) {
            Path target = directory.resolve(FILES.get(i));
            try {
                Files.write(target, payloads[i], StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            } catch (FileAlreadyExistsException concurrentWriter) {
                return false;
            }
        }
        return true;
    }
}
