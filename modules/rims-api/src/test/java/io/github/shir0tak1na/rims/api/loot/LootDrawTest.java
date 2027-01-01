package io.github.shir0tak1na.rims.api.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Locks the weighted draw contract of {@link LootTable}: nesting, counts, roots and reproducibility. */
class LootDrawTest {
    private static LootPool pool(String id, LootEntry... entries) {
        return new LootPool(id, List.of(entries));
    }

    /** Three levels: root selects a category, the category selects the pool that declares the item. */
    private static LootTable nested() {
        LootCatalog catalog = LootCatalog.compile(List.of(
                pool("rims:draw/root",
                        new LootEntry.PoolReference("rims:draw/category", 9),
                        new LootEntry.PoolReference("rims:draw/rare", 1)),
                pool("rims:draw/category", new LootEntry.PoolReference("rims:draw/leaf", 1)),
                pool("rims:draw/rare", new LootEntry.PoolReference("rims:draw/leaf_rare", 1)),
                pool("rims:draw/leaf", new LootEntry.ItemEntry("rims:common_sword", 1)),
                pool("rims:draw/leaf_rare", new LootEntry.ItemEntry("rims:rare_sword", 1))));
        return LootTable.compile(catalog, Map.of(
                "rims:draw/leaf", List.of(CountRange.exact(4)),
                "rims:draw/leaf_rare", List.of(new CountRange(1, 2))));
    }

    @Test void drawReportsTheWholeRootToHitPoolChain() {
        LootTable table = nested();
        LootTable.DrawResult result = table.draw(new SplittableRandom(11L), "rims:draw/root");
        assertEquals(3, result.path().size(), () -> result.path().toString());
        assertEquals("rims:draw/root", result.path().get(0));
        assertEquals("rims:draw/category", result.path().get(1));
        assertEquals("rims:draw/leaf", result.path().getLast());
        assertEquals("rims:common_sword", result.itemId());
        assertEquals(4, result.count());
        assertThrows(UnsupportedOperationException.class, () -> result.path().add("rims:draw/extra"));
    }

    @Test void distantWeightsSelectTheHeavyBranchMostOfTheTime() {
        LootTable table = nested();
        SplittableRandom random = new SplittableRandom(20270101L);
        int draws = 10_000;
        int rare = 0;
        for (int index = 0; index < draws; index++) {
            LootTable.DrawResult result = table.draw(random, "rims:draw/root");
            assertEquals(3, result.path().size());
            String hitPool = result.path().getLast();
            if (result.itemId().equals("rims:rare_sword")) {
                rare++;
                assertEquals("rims:draw/leaf_rare", hitPool);
            } else {
                assertEquals("rims:common_sword", result.itemId());
                assertEquals("rims:draw/leaf", hitPool);
            }
        }
        double share = rare / (double) draws;
        // 1 in 10 by weight; the band is wide enough that a correct table cannot fall out of it.
        assertTrue(share > 0.08 && share < 0.12, () -> "rare share " + share);
    }

    @Test void exactAndRangedCountsAreBothDrawnWithinBounds() {
        LootCatalog catalog = LootCatalog.compile(List.of(
                pool("rims:counts",
                        new LootEntry.ItemEntry("rims:fixed", 1),
                        new LootEntry.ItemEntry("rims:ranged", 1))));
        LootTable table = LootTable.compile(catalog,
                Map.of("rims:counts", List.of(CountRange.exact(7), new CountRange(2, 5))));
        SplittableRandom random = new SplittableRandom(707L);
        Set<Integer> ranged = new HashSet<>();
        int fixedDraws = 0;
        for (int index = 0; index < 400; index++) {
            LootTable.DrawResult result = table.draw(random, "rims:counts");
            assertTrue(result.count() >= 1 && result.count() <= 64, () -> "count " + result.count());
            if (result.itemId().equals("rims:fixed")) {
                fixedDraws++;
                assertEquals(7, result.count());
            } else {
                assertEquals("rims:ranged", result.itemId());
                assertTrue(result.count() >= 2 && result.count() <= 5, () -> "count " + result.count());
                ranged.add(result.count());
            }
        }
        assertTrue(fixedDraws > 0);
        assertEquals(Set.of(2, 3, 4, 5), ranged);
    }

    @Test void rootsAreTheUnreferencedPoolsSortedById() {
        LootCatalog catalog = LootCatalog.compile(List.of(
                pool("rims:a", new LootEntry.ItemEntry("rims:x", 1)),
                pool("rims:b", new LootEntry.PoolReference("rims:a", 1)),
                pool("rims:c", new LootEntry.ItemEntry("rims:y", 1))));
        LootTable table = LootTable.compile(catalog, Map.of());
        assertEquals(List.of("rims:b", "rims:c"), table.roots());
        assertThrows(UnsupportedOperationException.class, () -> table.roots().add("rims:z"));

        LootCatalog flat = LootCatalog.compile(List.of(
                pool("rims:z", new LootEntry.ItemEntry("rims:x", 1)),
                pool("rims:a", new LootEntry.ItemEntry("rims:y", 1))));
        assertEquals(List.of("rims:a", "rims:z"), LootTable.compile(flat, Map.of()).roots());
    }

    @Test void unknownRootPoolIsRejectedWithItsId() {
        LootTable table = nested();
        IllegalArgumentException rejected = assertThrows(IllegalArgumentException.class,
                () -> table.draw(new SplittableRandom(1L), "rims:draw/absent"));
        assertTrue(rejected.getMessage().contains("rims:draw/absent"), rejected::getMessage);
        assertThrows(NullPointerException.class, () -> table.draw(null, "rims:draw/root"));
        assertThrows(NullPointerException.class, () -> table.draw(new SplittableRandom(1L), null));
        assertFalse(table.roots().contains("rims:draw/leaf"));
    }

    @Test void theSameSeedReplaysTheSameDrawSequence() {
        LootTable table = nested();
        SplittableRandom first = new SplittableRandom(424242L);
        SplittableRandom second = new SplittableRandom(424242L);
        List<String> draws = new ArrayList<>();
        for (int index = 0; index < 200; index++) {
            draws.add(render(table.draw(first, "rims:draw/root")));
        }
        List<String> replayed = new ArrayList<>();
        for (int index = 0; index < 200; index++) {
            replayed.add(render(table.draw(second, "rims:draw/root")));
        }
        assertEquals(draws, replayed);
        // A different seed must not accidentally reproduce the same sequence, or the check above is empty.
        List<String> other = new ArrayList<>();
        SplittableRandom different = new SplittableRandom(424243L);
        for (int index = 0; index < 200; index++) {
            other.add(render(table.draw(different, "rims:draw/root")));
        }
        assertFalse(draws.equals(other));
    }

    @Test void drawResultRejectsMalformedValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new LootTable.DrawResult("rims:x", 0, List.of("rims:a")));
        assertThrows(IllegalArgumentException.class,
                () -> new LootTable.DrawResult("rims:x", 65, List.of("rims:a")));
        assertThrows(IllegalArgumentException.class,
                () -> new LootTable.DrawResult("rims:x", 1, List.of()));
        assertThrows(NullPointerException.class, () -> new LootTable.DrawResult(null, 1, List.of("rims:a")));
        assertEquals(List.of("rims:a"), new LootTable.DrawResult("rims:x", 2, List.of("rims:a")).path());
    }

    private static String render(LootTable.DrawResult result) {
        return result.itemId() + " x" + result.count() + " " + String.join(">", result.path());
    }
}