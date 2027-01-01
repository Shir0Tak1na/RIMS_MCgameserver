package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the operator-visible /rimsloot wording, including the v2 count summary and /rimsloot show. */
class RimsLootFormatTest {
    private static LootPool pool(String id, LootEntry... entries) {
        return new LootPool(id, List.of(entries));
    }

    @Test void listHeaderPinsGenerationPoolsAndHash() {
        assertEquals("[RIMS] Loot catalogue: generation 3, pools 2, hash abc123",
                RimsLootFormat.listHeader(3, 2, "abc123"));
    }

    @Test void listLinePinsTheEntryCountAndAUniformCountRange() {
        assertEquals("[RIMS]   rims:pubb/rare/weapon (2 entries, count [1,1])",
                RimsLootFormat.listPool(pool("rims:pubb/rare/weapon",
                        new LootEntry.ItemEntry("rims:a/x", 1), new LootEntry.ItemEntry("rims:a/y", 2)),
                        List.of(CountRange.exact(1), CountRange.exact(1))));
        assertEquals("[RIMS]   rims:pubb/rare/weapon (1 entry, count [16,32])",
                RimsLootFormat.listPool(pool("rims:pubb/rare/weapon", new LootEntry.ItemEntry("rims:a/x", 1)),
                        List.of(new CountRange(16, 32))));
    }

    @Test void listLineListsEveryDistinctRangeForMixedCounts() {
        assertEquals("[RIMS]   rims:pubb/rare/weapon (3 entries, counts [1,1], [16,32])",
                RimsLootFormat.listPool(pool("rims:pubb/rare/weapon",
                        new LootEntry.ItemEntry("rims:a/x", 1), new LootEntry.ItemEntry("rims:a/y", 2),
                        new LootEntry.ItemEntry("rims:a/z", 3)),
                        List.of(CountRange.exact(1), new CountRange(16, 32), CountRange.exact(1))));
    }

    @Test void listLineFallsBackToTheDefaultCountWhenNoRangeIsKnown() {
        assertEquals("[RIMS]   rims:pubb/rare/weapon (2 entries, count [1,1])",
                RimsLootFormat.listPool(pool("rims:pubb/rare/weapon",
                        new LootEntry.ItemEntry("rims:a/x", 1), new LootEntry.ItemEntry("rims:a/y", 2)),
                        List.of()));
    }

    @Test void showHeaderAndEntriesPinIdWeightCountAndOrder() {
        LootPool pool = pool("rims:pubb/rare/weapon",
                new LootEntry.ItemEntry("rims:interfere_pollution", 1),
                new LootEntry.PoolReference("rims:pubb/rare/weapon_rare_only", 2),
                new LootEntry.ItemEntry("minecraft:arrow", 10));
        List<CountRange> counts = List.of(new CountRange(2, 4), CountRange.exact(1), new CountRange(16, 32));
        assertEquals("[RIMS] pool rims:pubb/rare/weapon (3 entries, counts [2,4], [1,1], [16,32])",
                RimsLootFormat.showHeader(pool, counts));
        assertEquals(List.of(
                "[RIMS]   1. item rims:interfere_pollution weight 1 count [2,4]",
                "[RIMS]   2. pool rims:pubb/rare/weapon_rare_only weight 2 count [1,1]",
                "[RIMS]   3. item minecraft:arrow weight 10 count [16,32]"),
                RimsLootFormat.showEntries(pool, counts));
    }

    @Test void showEntriesPadsAMissingRangeAndIsReadOnly() {
        LootPool pool = pool("rims:pubb/a", new LootEntry.ItemEntry("rims:a/x", 3));
        List<String> lines = RimsLootFormat.showEntries(pool, List.of());
        assertEquals(List.of("[RIMS]   1. item rims:a/x weight 3 count [1,1]"), lines);
        assertThrows(UnsupportedOperationException.class, () -> lines.add("nope"));
    }

    @Test void failureLinesAreStable() {
        assertEquals("[RIMS] Unknown loot pool rims:pubb/none. Use /rimsloot list to see the declared pool ids.",
                RimsLootFormat.unknownPool("rims:pubb/none"));
        assertEquals("[RIMS] No loot catalogue is active. Check the server log or ask an operator to run"
                + " /rimsloot reload.", RimsLootFormat.noActiveTable());
    }

    @Test void drawLineIsIdenticalForTheConsoleAndForAPlayerChat() {
        // The console/RCON copy of one draw is exactly this line; a player receives the same text in chat.
        assertEquals("[RIMS] draw #1 -> minecraft:white_concrete x3",
                RimsLootFormat.drawLine(1, "minecraft:white_concrete", 3));
        assertEquals("[RIMS] draw #64 -> rims:pubb/demo x1",
                RimsLootFormat.drawLine(64, "rims:pubb/demo", 1));
    }

    @Test void playerDropNoticeIsReservedForAFullInventory() {
        assertEquals("[RIMS]   inventory full; dropped minecraft:white_concrete x3",
                RimsLootFormat.drawDroppedLine("minecraft:white_concrete", 3));
    }

    @Test void drawRefusalLinesAreStable() {
        assertEquals("[RIMS] Cannot draw: declare a rims:pubb/draw pool, or keep exactly one root pool."
                + " Roots (2): rims:pubb/demo, rims:pubb/interference",
                RimsLootFormat.drawRootUnresolved(List.of("rims:pubb/demo", "rims:pubb/interference")));
        assertEquals("[RIMS] Cannot draw: every declared pool is referenced by another pool.",
                RimsLootFormat.drawRootUnresolved(List.of()));
        assertEquals("[RIMS] Drawn item rims:absent is not a registered item; nothing was granted.",
                RimsLootFormat.drawUnknownItem("rims:absent"));
        assertEquals("[RIMS] draw #2 failed: unknown loot pool rims:pubb/absent",
                RimsLootFormat.drawFailedLine(2, "unknown loot pool rims:pubb/absent"));
    }
}
