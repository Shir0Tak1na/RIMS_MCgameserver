package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StarterItemPackTest {
    @TempDir Path temporary;

    @Test void installsNineBundledJsonFilesOnlyWhenDirectoryIsAbsent() throws IOException {
        Path items = temporary.resolve("config/rims/items");
        assertFalse(Files.exists(items));
        assertTrue(StarterItemPack.ensureInstalled(items));
        Set<String> names;
        try (var listing = Files.list(items)) {
            names = listing.map(path -> path.getFileName().toString()).collect(Collectors.toSet());
        }
        assertEquals(Set.of("emt_launcher.json", "coin.json", "stacked_ticket.json", "pollution_sword.json", "erosion_sword.json", "tidy_master.json", "corruption_sword.json", "qilin_bow.json", "disarm_rod.json"), names);
        Path coin = items.resolve("coin.json");
        assertTrue(Files.readString(coin).contains("\"rims:general/coin\""));
    }

    @Test void existingDirectoryIsNeverRewrittenMergedOrRepaired() throws IOException {
        Path items = temporary.resolve("config/rims/items");
        assertTrue(StarterItemPack.ensureInstalled(items));
        Path coin = items.resolve("coin.json");
        Files.writeString(coin, "operator handwriting");
        Path own = items.resolve("my_item.json");
        Files.writeString(own, "my file");
        assertFalse(StarterItemPack.ensureInstalled(items));
        assertEquals("operator handwriting", Files.readString(coin));
        assertEquals("my file", Files.readString(own));
    }

    @Test void pathThatAlreadyExistsAsFileIsLeftAlone() throws IOException {
        Path items = temporary.resolve("not-a-directory");
        Files.writeString(items, "keep");
        assertFalse(StarterItemPack.ensureInstalled(items));
        assertEquals("keep", Files.readString(items));
        assertThrows(NullPointerException.class, () -> StarterItemPack.ensureInstalled(null));
    }
}
