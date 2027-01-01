package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Draws the shipped {@code rims:pubb/demo} pool for real: the starter pack is installed and loaded by the
 * production loader, then 100k weighted draws pin the colour distribution to 1/16 of the outcomes.
 */
class LootDrawDemoTest {
    /** Declared entry order of the demo pool file. */
    private static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    @TempDir Path temporary;

    private LootTable publishedStarterTable() throws IOException {
        Path loot = temporary.resolve("config/rims/loot");
        assertTrue(LootStarterPack.ensureInstalled(loot));
        LootPackLoader.LoadResult loaded = LootPackLoader.load(loot);
        assertTrue(loaded.isClean(), () -> loaded.problems().toString());
        LootCatalogHost host = new LootCatalogHost(() -> new LootCatalogHost.LoadReport(
                loaded.pools(), loaded.counts(), List.of(), loaded.filesRead()));
        LootCatalogHost.ReloadResult published = host.reload();
        assertTrue(published.accepted(), () -> published.diagnostics().toString());
        return host.current().orElseThrow();
    }

    @Test void demoPoolDrawsEveryColorWithinOnePercentOfUniform() throws IOException {
        LootTable table = publishedStarterTable();
        Map<String, Integer> observed = new LinkedHashMap<>();
        int draws = 100_000;
        SplittableRandom random = new SplittableRandom(413L);
        for (int index = 0; index < draws; index++) {
            LootTable.DrawResult result = table.draw(random, "rims:pubb/demo");
            assertEquals(List.of("rims:pubb/demo"), result.path(), () -> result.path().toString());
            assertTrue(result.count() >= 1 && result.count() <= 3, () -> "count " + result.count());
            observed.merge(result.itemId(), 1, Integer::sum);
        }
        assertEquals(COLORS.size(), observed.size(), () -> observed.keySet().toString());
        assertEquals(draws, observed.values().stream().mapToInt(Integer::intValue).sum());
        for (String color : COLORS) {
            String itemId = "minecraft:" + color + "_concrete";
            int hits = observed.getOrDefault(itemId, 0);
            double relative = Math.abs(hits / (double) draws - 1.0 / COLORS.size()) / (1.0 / COLORS.size());
            assertTrue(relative <= 0.01, () -> itemId + " drew " + hits + " of " + draws
                    + ", relative error " + relative);
        }
    }

    @Test void demoPoolIsSixteenWeightOneColorsWithOneToThreeCounts() throws IOException {
        LootTable table = publishedStarterTable();
        LootPool demo = table.catalog().pools().get("rims:pubb/demo");
        assertEquals(16, demo.entries().size());
        List<String> itemIds = new ArrayList<>();
        for (LootEntry entry : demo.entries()) {
            LootEntry.ItemEntry item = assertInstanceOf(LootEntry.ItemEntry.class, entry);
            assertEquals(1, item.weight());
            itemIds.add(item.itemId());
        }
        assertEquals(COLORS.stream().map(color -> "minecraft:" + color + "_concrete").toList(), itemIds);
        assertEquals(java.util.Collections.nCopies(16, new CountRange(1, 3)), table.counts("rims:pubb/demo"));
        // The shipped rims:pubb/draw pool references both leaves, so it is the only root.
        assertEquals(List.of("rims:pubb/draw"), table.roots());
        assertTrue(table.catalog().pools().containsKey(RimsLootCommands.DRAW_ROOT_POOL));
    }
}