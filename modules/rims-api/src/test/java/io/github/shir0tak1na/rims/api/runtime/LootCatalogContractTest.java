package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LootCatalogContractTest {
    private static LootEntry item(String id, int weight) {
        return new LootEntry.ItemEntry(id, weight);
    }

    private static LootEntry ref(String id, int weight) {
        return new LootEntry.PoolReference(id, weight);
    }

    private static LootPool pool(String id, LootEntry... entries) {
        return new LootPool(id, List.of(entries));
    }

    private static LootPool repeatedItems(String id, int count) {
        List<LootEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(item("rims:coin", 1));
        }
        return new LootPool(id, entries);
    }

    private static DataValidationException reject(List<LootPool> drafts, DataValidationError error, String path) {
        DataValidationException ex = assertThrows(DataValidationException.class, () -> LootCatalog.compile(drafts));
        assertInstanceOf(IllegalArgumentException.class, ex);
        assertSame(error, ex.error());
        assertEquals(error.name(), ex.code());
        assertEquals(path, ex.path());
        assertTrue(ex.getMessage().startsWith(error.name() + " at " + path + ": "), ex.getMessage());
        return ex;
    }

    private static String chainId(String prefix, int index) {
        return String.format("rims:%s%02d", prefix, index);
    }

    private static List<LootPool> chain(int nodeCount) {
        List<LootPool> pools = new ArrayList<>();
        for (int i = 0; i < nodeCount - 1; i++) {
            pools.add(pool(chainId("n", i), ref(chainId("n", i + 1), 1)));
        }
        pools.add(pool(chainId("n", nodeCount - 1), item("rims:coin", 1)));
        return pools;
    }

    private static List<LootPool> sharedDeepDag(int sEdges) {
        List<LootPool> pools = new ArrayList<>();
        pools.add(pool("rims:a", ref(chainId("s", 0), 1)));
        for (int i = 0; i <= sEdges; i++) {
            if (i < sEdges) {
                pools.add(pool(chainId("s", i), ref(chainId("s", i + 1), 1)));
            } else {
                pools.add(pool(chainId("s", i), item("rims:leaf", 1)));
            }
        }
        for (int i = 0; i <= 34; i++) {
            if (i < 34) {
                pools.add(pool(chainId("z", i), ref(chainId("z", i + 1), 1)));
            } else {
                pools.add(pool(chainId("z", i), item("rims:coin", 1), ref(chainId("s", 0), 1)));
            }
        }
        return pools;
    }

    @Test
    void acceptsNamespacedIdsAtMaximumLengthInEveryRole() {
        String maxId = "a:" + "b".repeat(254);
        assertEquals(256, maxId.length());
        LootCatalog maxPool = LootCatalog.compile(List.of(pool(maxId, item("rims:gem", 1))));
        assertTrue(maxPool.pool(maxId).isPresent());
        LootCatalog maxItem = LootCatalog.compile(List.of(pool("rims:items", item(maxId, 1))));
        assertEquals(List.of(item(maxId, 1)), maxItem.pool("rims:items").orElseThrow().entries());
        LootCatalog maxRef = LootCatalog.compile(List.of(
                pool(maxId, item("rims:gem", 1)), pool("rims:root", ref(maxId, 1))));
        assertEquals(List.of(ref(maxId, 1)), maxRef.pool("rims:root").orElseThrow().entries());
        LootCatalog punctuation = LootCatalog.compile(List.of(
                pool("a0_.-:z9_./-", item("0_.-:z9_./-", 1))));
        assertEquals(1, punctuation.poolCount());
    }

    @Test
    void rejectsMalformedIdsInEveryRole() {
        List<String> invalid = new ArrayList<>(List.of(
                "", ":", "rims", "rims:", ":gem", "Rims:gem", "rims:Gem", "rims:g em",
                "rims:ge!m", "rims:a:b", "rims:gém", "r/ims:gem", "rims:gem" + (char) 10,
                "a:" + "b".repeat(255)));
        for (String id : invalid) {
            reject(List.of(pool(id, item("rims:gem", 1))), DataValidationError.INVALID_POOL_ID, "pools[0].id");
            reject(List.of(pool("rims:items", item(id, 1))), DataValidationError.INVALID_ITEM_ID, "rims:items.entries[0].itemId");
            reject(List.of(pool("rims:root", ref(id, 1))), DataValidationError.INVALID_REFERENCE_ID, "rims:root.entries[0].poolId");
        }
    }

    @Test
    void lootPoolIsDefensivelyCopiedAndCompiledCatalogIsDeeplyImmutable() {
        List<LootEntry> entries = new ArrayList<>();
        entries.add(item("rims:coin", 2));
        LootPool mutablePool = new LootPool("rims:root", entries);
        entries.clear();
        assertEquals(List.of(item("rims:coin", 2)), mutablePool.entries());
        assertThrows(UnsupportedOperationException.class, () -> mutablePool.entries().add(item("rims:gem", 1)));
        assertThrows(UnsupportedOperationException.class, () -> mutablePool.entries().set(0, item("rims:gem", 1)));
        assertThrows(UnsupportedOperationException.class, () -> mutablePool.entries().clear());

        List<LootPool> drafts = new ArrayList<>();
        drafts.add(mutablePool);
        LootCatalog catalog = LootCatalog.compile(drafts);
        String hash = catalog.contentHash();
        drafts.clear();
        assertEquals(1, catalog.poolCount());
        assertEquals(hash, catalog.contentHash());
        assertEquals(List.of(item("rims:coin", 2)), catalog.pool("rims:root").orElseThrow().entries());
        assertThrows(UnsupportedOperationException.class, () -> catalog.pools().clear());
        assertThrows(UnsupportedOperationException.class, () -> catalog.pools().remove("rims:root"));
        assertThrows(UnsupportedOperationException.class, () -> catalog.pools().put("rims:new", mutablePool));
        assertThrows(UnsupportedOperationException.class, () -> catalog.pools().entrySet().iterator().remove());
        assertThrows(UnsupportedOperationException.class, () -> catalog.pool("rims:root").orElseThrow().entries().clear());
        assertTrue(catalog.pool("rims:missing").isEmpty());
        assertThrows(NullPointerException.class, () -> catalog.pool(null));
    }

    @Test
    void rejectsNullDraftsNullPoolsAndNullEntries() {
        assertThrows(NullPointerException.class, () -> LootCatalog.compile(null));
        LootPool valid = pool("rims:a", item("rims:x", 1));
        reject(Arrays.asList(valid, null), DataValidationError.NULL_POOL, "pools[1]");
        assertThrows(NullPointerException.class, () -> new LootPool(null, List.of()));
        assertThrows(NullPointerException.class, () -> new LootPool("rims:a", null));
        assertThrows(NullPointerException.class, () -> new LootPool("rims:a", Arrays.asList(item("rims:x", 1), null)));
    }

    @Test
    void rejectsEmptyAndDuplicatePoolsUsingInputOrderForLocalErrors() {
        reject(List.of(pool("rims:empty")), DataValidationError.EMPTY_POOL, "rims:empty");
        reject(List.of(
                pool("rims:same", item("rims:x", 1)),
                pool("rims:same")),
                DataValidationError.DUPLICATE_POOL, "pools[1].id");
        reject(List.of(
                pool("rims:a", item("rims:x", 1)),
                pool("rims:b", item("rims:y", 1)),
                pool("rims:a", item("rims:z", 1))),
                DataValidationError.DUPLICATE_POOL, "pools[2].id");
    }

    @Test
    void acceptsInclusiveWeightBoundsForItemsAndReferences() {
        LootCatalog catalog = LootCatalog.compile(List.of(
                pool("rims:target", item("rims:leaf", LootCatalog.MAX_WEIGHT)),
                pool("rims:root",
                        item("rims:coin", LootCatalog.MIN_WEIGHT),
                        ref("rims:target", LootCatalog.MIN_WEIGHT),
                        ref("rims:target", LootCatalog.MAX_WEIGHT))));
        assertEquals(2, catalog.poolCount());
        assertEquals(3, catalog.pool("rims:root").orElseThrow().entries().size());
    }

    @Test
    void rejectsOutOfRangeWeightsAndChecksWeightBeforeEntryId() {
        for (int bad : new int[] {0, -1, LootCatalog.MAX_WEIGHT + 1, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            reject(List.of(pool("rims:weights", item("rims:coin", bad))),
                    DataValidationError.INVALID_WEIGHT, "rims:weights.entries[0].weight");
            reject(List.of(
                    pool("rims:target", item("rims:leaf", 1)),
                    pool("rims:parent", item("rims:coin", 1), ref("rims:target", bad))),
                    DataValidationError.INVALID_WEIGHT, "rims:parent.entries[1].weight");
        }
        reject(List.of(pool("rims:weights", item("NOT AN ID", 0))),
                DataValidationError.INVALID_WEIGHT, "rims:weights.entries[0].weight");
    }

    @Test
    void enforcesPoolAndPerPoolEntryLimits() {
        List<LootPool> maxPools = new ArrayList<>();
        for (int i = 0; i < LootCatalog.MAX_POOLS; i++) {
            maxPools.add(pool("rims:p" + i, item("rims:coin", 1)));
        }
        assertEquals(LootCatalog.MAX_POOLS, LootCatalog.compile(maxPools).poolCount());
        maxPools.add(pool("rims:overflow", item("rims:coin", 1)));
        reject(maxPools, DataValidationError.TOO_MANY_POOLS, "pools");

        LootCatalog maxEntries = LootCatalog.compile(List.of(repeatedItems("rims:many", LootCatalog.MAX_ENTRIES_PER_POOL)));
        assertEquals(LootCatalog.MAX_ENTRIES_PER_POOL, maxEntries.pool("rims:many").orElseThrow().entries().size());
        reject(List.of(repeatedItems("rims:too-many", LootCatalog.MAX_ENTRIES_PER_POOL + 1)),
                DataValidationError.TOO_MANY_ENTRIES, "rims:too-many");
    }

    @Test
    void enforcesCumulativeEntryLimit() {
        List<LootPool> exact = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            exact.add(repeatedItems("rims:p" + i, 1000));
        }
        LootCatalog accepted = LootCatalog.compile(exact);
        assertEquals(10, accepted.poolCount());
        assertEquals(1000, accepted.pool("rims:p9").orElseThrow().entries().size());

        List<LootPool> over = new ArrayList<>(exact);
        over.add(repeatedItems("rims:p10", 1000));
        reject(over, DataValidationError.TOO_MANY_TOTAL_ENTRIES, "rims:p10");

        List<LootPool> justOver = new ArrayList<>(exact);
        justOver.set(0, repeatedItems("rims:p0", 1001));
        reject(justOver, DataValidationError.TOO_MANY_TOTAL_ENTRIES, "rims:p9");
    }

    @Test
    void rejectsMissingReferencesAndChecksThemAfterAllLocalValidations() {
        DataValidationException missing = reject(List.of(pool("rims:root", item("rims:coin", 1), ref("rims:nope", 2))),
                DataValidationError.MISSING_POOL_REFERENCE, "rims:root.entries[1]");
        assertTrue(missing.getMessage().contains("rims:nope"));
        reject(List.of(
                pool("rims:z", item("rims:coin", 0)),
                pool("rims:a", ref("rims:nope", 1))),
                DataValidationError.INVALID_WEIGHT, "rims:z.entries[0].weight");
        reject(List.of(
                pool("rims:z", ref("rims:nope-z", 1)),
                pool("rims:a", ref("rims:nope-a", 1))),
                DataValidationError.MISSING_POOL_REFERENCE, "rims:a.entries[0]");
    }

    @Test
    void rejectsSelfTwoNodeAndThreeNodeCyclesWithTheFullChain() {
        DataValidationException self = reject(List.of(pool("rims:a", ref("rims:a", 1))),
                DataValidationError.CYCLIC_POOL_REFERENCE, "rims:a");
        assertTrue(self.getMessage().contains("rims:a -> rims:a"), self.getMessage());

        DataValidationException two = reject(List.of(
                pool("rims:a", item("rims:coin", 1), ref("rims:b", 1)),
                pool("rims:b", ref("rims:a", 1))),
                DataValidationError.CYCLIC_POOL_REFERENCE, "rims:a");
        assertTrue(two.getMessage().contains("rims:a -> rims:b -> rims:a"), two.getMessage());

        DataValidationException three = reject(List.of(
                pool("rims:c", ref("rims:a", 1)),
                pool("rims:b", ref("rims:c", 1)),
                pool("rims:a", ref("rims:b", 1))),
                DataValidationError.CYCLIC_POOL_REFERENCE, "rims:a");
        assertEquals("CYCLIC_POOL_REFERENCE at rims:a: reference cycle rims:a -> rims:b -> rims:c -> rims:a",
                three.getMessage());
    }

    @Test
    void acceptsDiamondAndOtherSharedReferences() {
        LootCatalog diamond = LootCatalog.compile(List.of(
                pool("rims:top", ref("rims:left", 1), ref("rims:right", 2)),
                pool("rims:left", ref("rims:bottom", 3)),
                pool("rims:right", ref("rims:bottom", 4)),
                pool("rims:bottom", item("rims:leaf", 5))));
        assertEquals(4, diamond.poolCount());
        assertEquals(List.of(ref("rims:left", 1), ref("rims:right", 2)), diamond.pool("rims:top").orElseThrow().entries());
        assertEquals(List.of(ref("rims:bottom", 3)), diamond.pool("rims:left").orElseThrow().entries());
    }

    @Test
    void enforcesNestingDepthBoundaryAt64Edges() {
        LootCatalog atLimit = LootCatalog.compile(chain(65));
        assertEquals(65, atLimit.poolCount());
        DataValidationException tooDeep = reject(chain(66), DataValidationError.NESTING_TOO_DEEP, "rims:n00");
        assertEquals("NESTING_TOO_DEEP at rims:n00: longest reference path from rims:n00 has 65 edges; maximum is 64",
                tooDeep.getMessage());
    }

    @Test
    void sharedDeepDescendantCannotHideAnOverlongPathRegression() {
        // rims:a -> s00..s29 is short, and s00..s29 is itself <= 64. The path
        // z00 -> ... -> z34 -> s00 -> ... -> s29 is exactly 35 + 29 = 64 edges.
        LootCatalog atLimit = LootCatalog.compile(sharedDeepDag(29));
        assertTrue(atLimit.pool("rims:z00").isPresent());
        assertEquals(66, atLimit.poolCount());

        // One extra edge on the shared s-chain leaves both earlier roots valid,
        // but makes z00's longest path 65 edges. A visited-only check misses it.
        DataValidationException tooDeep = reject(sharedDeepDag(30), DataValidationError.NESTING_TOO_DEEP, "rims:z00");
        assertTrue(tooDeep.getMessage().contains("has 65 edges"), tooDeep.getMessage());
    }
}
