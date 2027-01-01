package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StarterLootPackTest {
    @TempDir Path temporary;

    @Test void installsTheBundledPoolOnlyWhenTheDirectoryIsAbsent() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertFalse(Files.exists(loot));
        assertTrue(LootStarterPack.ensureInstalled(loot));
        Set<String> names;
        try (var listing = Files.list(loot)) {
            names = listing.map(path -> path.getFileName().toString()).collect(Collectors.toSet());
        }
        assertEquals(Set.of("pubb_interference.json"), names);
        assertTrue(Files.readString(loot.resolve("pubb_interference.json")).contains("\"rims:pubb/interference\""));
    }

    @Test void existingDirectoryIsNeverRewrittenMergedOrRepaired() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertTrue(LootStarterPack.ensureInstalled(loot));
        Path pool = loot.resolve("pubb_interference.json");
        Files.writeString(pool, "operator handwriting");
        Path own = loot.resolve("my_pool.json");
        Files.writeString(own, "my file");
        assertFalse(LootStarterPack.ensureInstalled(loot));
        assertEquals("operator handwriting", Files.readString(pool));
        assertEquals("my file", Files.readString(own));
    }

    @Test void pathThatAlreadyExistsAsFileIsLeftAlone() throws IOException {
        Path loot = temporary.resolve("not-a-directory");
        Files.writeString(loot, "keep");
        assertFalse(LootStarterPack.ensureInstalled(loot));
        assertEquals("keep", Files.readString(loot));
        assertThrows(NullPointerException.class, () -> LootStarterPack.ensureInstalled(null));
    }

    @Test void bundledPoolTravelsTheWholeSliceFromFilesToAPublishedCatalogue() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertTrue(LootStarterPack.ensureInstalled(loot));
        LootPackLoader.LoadResult loaded = LootPackLoader.load(loot);
        assertTrue(loaded.isClean(), () -> loaded.problems().toString());
        assertEquals(1, loaded.filesRead());
        LootCatalogHost host = new LootCatalogHost(
                () -> new LootCatalogHost.LoadReport(loaded.pools(), List.of(), loaded.filesRead()));
        LootCatalogHost.ReloadResult published = host.reload();
        assertTrue(published.accepted(), () -> published.diagnostics().toString());
        assertEquals(1, published.activeGeneration());
        assertEquals(1, published.activePools());
        LootCatalog catalogue = host.current().orElseThrow();
        assertEquals(List.of("rims:pubb/interference"), List.copyOf(catalogue.pools().keySet()));
        List<LootEntry> entries = catalogue.pools().get("rims:pubb/interference").entries();
        assertEquals(6, entries.size());
        assertEquals(List.of(
                "rims:interfere_corruption", "rims:interfere_disarm", "rims:interfere_erosion",
                "rims:interfere_pollution", "rims:interfere_qilin", "rims:interfere_shuffler"),
                entries.stream().map(entry -> ((LootEntry.ItemEntry) entry).itemId()).sorted().toList());
        assertTrue(entries.stream().allMatch(entry -> entry.weight() == 1));
        assertEquals(published.contentHash(), catalogue.contentHash());
        assertEquals(host.contentHash().orElseThrow(), catalogue.contentHash());
    }
}
