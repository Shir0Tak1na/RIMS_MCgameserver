package io.github.shir0tak1na.rims.spike.pinning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LootCatalogValidationTest {
    private static LootEntry.ItemEntry item(String id, int weight) {
        return new LootEntry.ItemEntry(id, weight);
    }

    private static LootEntry.PoolReference ref(String id, int weight) {
        return new LootEntry.PoolReference(id, weight);
    }

    private static LootPool pool(String id, LootEntry... entries) {
        return new LootPool(id, List.of(entries));
    }

    private static void rejects(String expectedCode, Runnable action) {
        CatalogValidationException error = assertThrows(CatalogValidationException.class, action::run);
        assertEquals(expectedCode, error.code(), error.getMessage());
        assertTrue(error.getMessage().contains(expectedCode));
    }

    @Test
    void validatesBoundaryWeightsAndAssignsCanonicalHash() {
        LootCatalog first = LootCatalog.compile(List.of(
                pool("rims:root", item("minecraft:apple", LootCatalog.MIN_WEIGHT), ref("rims:leaf", LootCatalog.MAX_WEIGHT)),
                pool("rims:leaf", item("minecraft:golden_apple", 100))
        ));
        LootCatalog reorderedDraft = LootCatalog.compile(List.of(
                pool("rims:leaf", item("minecraft:golden_apple", 100)),
                pool("rims:root", item("minecraft:apple", LootCatalog.MIN_WEIGHT), ref("rims:leaf", LootCatalog.MAX_WEIGHT))
        ));
        assertEquals(2, first.poolCount());
        assertEquals(first.contentHash(), reorderedDraft.contentHash());
        assertTrue(first.contentHash().matches("[0-9a-f]{64}"));
        assertEquals(List.of("rims:leaf", "rims:root"), new ArrayList<>(first.pools().keySet()));
        assertEquals(1, first.pool("rims:root").entries().get(0).weight());
        assertEquals(LootCatalog.MAX_WEIGHT, first.pool("rims:root").entries().get(1).weight());
    }

    @Test
    void hashChangesForWeightItemOrderOrStructure() {
        LootCatalog baseline = LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", 1), item("minecraft:bread", 2))));
        LootCatalog weightChanged = LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", 2), item("minecraft:bread", 2))));
        LootCatalog itemChanged = LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", 1), item("minecraft:carrot", 2))));
        LootCatalog orderChanged = LootCatalog.compile(List.of(pool("rims:a", item("minecraft:bread", 2), item("minecraft:apple", 1))));
        assertNotEquals(baseline.contentHash(), weightChanged.contentHash());
        assertNotEquals(baseline.contentHash(), itemChanged.contentHash());
        assertNotEquals(baseline.contentHash(), orderChanged.contentHash());
        assertNotEquals(baseline.contentHash(), LootCatalog.compile(List.of()).contentHash());
    }

    @Test
    void compiledCatalogIsDeeplyImmutableAgainstInputMutation() {
        List<LootPool> drafts = new ArrayList<>(List.of(pool("rims:a", item("minecraft:apple", 5))));
        LootCatalog catalog = LootCatalog.compile(drafts);
        String before = catalog.contentHash();
        drafts.clear();
        assertEquals(1, catalog.poolCount());
        assertEquals(before, catalog.contentHash());
        assertThrows(UnsupportedOperationException.class, () -> catalog.pools().clear());
        assertThrows(UnsupportedOperationException.class, () -> catalog.pool("rims:a").entries().clear());
    }

    @Test
    void rejectsMalformedIdsDuplicatesAndEmptyPools() {
        rejects("INVALID_POOL_ID", () -> LootCatalog.compile(List.of(pool("Rims:A", item("minecraft:apple", 1)))));
        rejects("DUPLICATE_POOL", () -> LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", 1)), pool("rims:a", item("minecraft:bread", 1)))));
        rejects("EMPTY_POOL", () -> LootCatalog.compile(List.of(pool("rims:empty"))));
        rejects("INVALID_ITEM_ID", () -> LootCatalog.compile(List.of(pool("rims:a", item("minecraft:Apple", 1)))));
        rejects("INVALID_REFERENCE_ID", () -> LootCatalog.compile(List.of(pool("rims:a", ref("bad ref", 1)))));
    }

    @Test
    void rejectsWeightsOutsideInclusiveRange() {
        rejects("INVALID_WEIGHT", () -> LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", 0)))));
        rejects("INVALID_WEIGHT", () -> LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", -1)))));
        rejects("INVALID_WEIGHT", () -> LootCatalog.compile(List.of(pool("rims:a", item("minecraft:apple", LootCatalog.MAX_WEIGHT + 1)))));
        rejects("INVALID_WEIGHT", () -> LootCatalog.compile(List.of(pool("rims:ref", ref("rims:leaf", 0), item("minecraft:apple", 1)), pool("rims:leaf", item("minecraft:bread", 1)))));
    }

    @Test
    void rejectsMissingReferencesAndAllCycleShapes() {
        rejects("MISSING_POOL_REFERENCE", () -> LootCatalog.compile(List.of(pool("rims:a", ref("rims:missing", 1)))));
        rejects("CYCLIC_POOL_REFERENCE", () -> LootCatalog.compile(List.of(pool("rims:self", ref("rims:self", 1)))));
        rejects("CYCLIC_POOL_REFERENCE", () -> LootCatalog.compile(List.of(pool("rims:a", ref("rims:b", 1)), pool("rims:b", ref("rims:a", 1)))));
        CatalogValidationException cycle = assertThrows(CatalogValidationException.class, () -> LootCatalog.compile(List.of(
                pool("rims:a", ref("rims:b", 1)),
                pool("rims:b", ref("rims:c", 1)),
                pool("rims:c", ref("rims:a", 1))
        )));
        assertEquals("CYCLIC_POOL_REFERENCE", cycle.code());
        assertTrue(cycle.getMessage().contains("rims:a -> rims:b -> rims:c -> rims:a"), cycle.getMessage());
    }

    @Test
    void acceptsSharedDiamondWithoutFalseCycleAndEnforcesDepthLimit() {
        LootCatalog diamond = LootCatalog.compile(List.of(
                pool("rims:root", ref("rims:left", 1), ref("rims:right", 1)),
                pool("rims:left", ref("rims:leaf", 1)),
                pool("rims:right", ref("rims:leaf", 1)),
                pool("rims:leaf", item("minecraft:apple", 1))
        ));
        assertEquals(4, diamond.poolCount());
        LootCatalog atLimit = chain(LootCatalog.MAX_NESTING_DEPTH + 1);
        assertEquals(LootCatalog.MAX_NESTING_DEPTH + 1, atLimit.poolCount());
        List<LootPool> tooDeep = chainDrafts(LootCatalog.MAX_NESTING_DEPTH + 2);
        rejects("NESTING_TOO_DEEP", () -> LootCatalog.compile(tooDeep));
    }

    private static LootCatalog chain(int nodeCount) {
        return LootCatalog.compile(chainDrafts(nodeCount));
    }

    private static List<LootPool> chainDrafts(int nodeCount) {
        List<LootPool> drafts = new ArrayList<>();
        for (int i = 0; i < nodeCount; i++) {
            String id = String.format("rims:p%03d", i);
            if (i + 1 < nodeCount) {
                drafts.add(pool(id, ref(String.format("rims:p%03d", i + 1), 1)));
            } else {
                drafts.add(pool(id, item("minecraft:apple", 1)));
            }
        }
        return drafts;
    }

    @Test
    void rejectsCatalogsBeyondStructuralLimitsWithoutPartialPublication() {
        List<LootPool> tooManyPools = new ArrayList<>();
        for (int i = 0; i <= LootCatalog.MAX_POOLS; i++) {
            tooManyPools.add(pool(String.format("rims:p%04d", i), item("minecraft:apple", 1)));
        }
        rejects("TOO_MANY_POOLS", () -> LootCatalog.compile(tooManyPools));

        List<LootEntry> tooManyEntries = new ArrayList<>();
        for (int i = 0; i <= LootCatalog.MAX_ENTRIES_PER_POOL; i++) {
            tooManyEntries.add(item("minecraft:apple", 1));
        }
        rejects("TOO_MANY_ENTRIES", () -> LootCatalog.compile(List.of(new LootPool("rims:huge", tooManyEntries))));

        List<LootEntry> fullPool = new ArrayList<>();
        for (int i = 0; i < LootCatalog.MAX_ENTRIES_PER_POOL; i++) {
            fullPool.add(item("minecraft:apple", 1));
        }
        List<LootPool> tooManyTotal = new ArrayList<>();
        for (int p = 0; p <= LootCatalog.MAX_TOTAL_ENTRIES / LootCatalog.MAX_ENTRIES_PER_POOL; p++) {
            tooManyTotal.add(new LootPool("rims:full" + p, fullPool));
        }
        rejects("TOO_MANY_TOTAL_ENTRIES", () -> LootCatalog.compile(tooManyTotal));
    }
}
