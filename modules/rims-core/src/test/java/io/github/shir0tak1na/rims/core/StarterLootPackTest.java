package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader;
import io.github.shir0tak1na.rims.data.loot.LootTags;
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
        assertEquals(Set.of("demo_colors.json", "draw.json", "pubb_interference.json", "tags.json"), names);
        assertTrue(Files.readString(loot.resolve("pubb_interference.json")).contains("\"rims:pubb/interference\""));
        assertTrue(Files.readString(loot.resolve("pubb_interference.json")).contains("\"schemaVersion\": 2"));
        assertTrue(Files.readString(loot.resolve("demo_colors.json")).contains("\"rims:pubb/demo\""));
        assertTrue(Files.readString(loot.resolve("demo_colors.json")).contains("\"schemaVersion\": 2"));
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

    @Test void bundledPoolTravelsTheWholeSliceFromFilesToAPublishedTable() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertTrue(LootStarterPack.ensureInstalled(loot));
        LootPackLoader.LoadResult loaded = LootPackLoader.load(loot);
        assertTrue(loaded.isClean(), () -> loaded.problems().toString());
        assertEquals(3, loaded.filesRead());
        LootCatalogHost host = new LootCatalogHost(() ->
                new LootCatalogHost.LoadReport(loaded.pools(), loaded.counts(), List.of(), loaded.filesRead()));
        LootCatalogHost.ReloadResult published = host.reload();
        assertTrue(published.accepted(), () -> published.diagnostics().toString());
        assertEquals(1, published.activeGeneration());
        assertEquals(3, published.activePools());
        LootTable table = host.current().orElseThrow();
        LootCatalog catalogue = table.catalog();
        assertEquals(List.of("rims:pubb/demo", "rims:pubb/draw", "rims:pubb/interference"),
                List.copyOf(catalogue.pools().keySet()));
        assertEquals(List.of("rims:pubb/draw"), table.roots());
        List<LootEntry> entries = catalogue.pools().get("rims:pubb/interference").entries();
        // The single tag entry is spliced in place, so entry order is the tag declaration order.
        assertEquals(List.of(
                "rims:interfere_pollution", "rims:interfere_erosion", "rims:interfere_shuffler",
                "rims:interfere_corruption", "rims:interfere_qilin", "rims:interfere_disarm"),
                entries.stream().map(entry -> ((LootEntry.ItemEntry) entry).itemId()).toList());
        assertTrue(entries.stream().allMatch(entry -> entry.weight() == 1));
        assertEquals(6, table.counts("rims:pubb/interference").size());
        assertTrue(table.counts("rims:pubb/interference").stream()
                .allMatch(range -> range.equals(CountRange.exact(1))));
        assertEquals(published.contentHash(), table.contentHash());
        assertEquals(host.contentHash().orElseThrow(), table.contentHash());
    }

    @Test void starterTagsFileDeclaresTheSixInterferenceWeapons() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertTrue(LootStarterPack.ensureInstalled(loot));
        String json = Files.readString(loot.resolve("tags.json"));
        LootTags.Result tags = LootTags.parse("tags.json", json);
        assertTrue(tags.isClean(), () -> tags.problems().toString());
        assertEquals(List.of("rims:interfere_pollution", "rims:interfere_erosion", "rims:interfere_shuffler",
                "rims:interfere_corruption", "rims:interfere_qilin", "rims:interfere_disarm"),
                tags.items("rims:pubb/interference_weapons"));
    }
}
