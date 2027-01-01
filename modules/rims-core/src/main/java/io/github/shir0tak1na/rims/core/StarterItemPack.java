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
 * Installs the bundled handwritten starter files only when the whole items directory is absent.
 * Existing operator directories are never merged, overwritten, repaired or deleted.
 */
public final class StarterItemPack {
    private static final String RESOURCE_ROOT = "/io/github/shir0tak1na/rims/core/starter-items/";
    private static final List<String> FILES = List.of(
            "emt_launcher.json", "coin.json", "stacked_ticket.json",
            "pollution_sword.json", "erosion_sword.json", "tidy_master.json", "corruption_sword.json",
            "qilin_bow.json", "disarm_rod.json");

    private StarterItemPack() {}

    /** Returns true only when this call created and populated the directory. */
    public static boolean ensureInstalled(Path itemsDirectory) throws IOException {
        Objects.requireNonNull(itemsDirectory, "itemsDirectory");
        Path directory = itemsDirectory.toAbsolutePath().normalize();
        if (Files.exists(directory)) return false;
        byte[][] payloads = new byte[FILES.size()][];
        for (int i = 0; i < FILES.size(); i++) {
            try (InputStream in = StarterItemPack.class.getResourceAsStream(RESOURCE_ROOT + FILES.get(i))) {
                if (in == null) throw new IllegalStateException("missing bundled starter item: " + FILES.get(i));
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
