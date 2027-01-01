package io.github.shir0tak1na.rims.api.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.runtime.DataValidationError;
import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LootTableTest {
    private static LootCatalog catalog() {
        return LootCatalog.compile(List.of(
                new LootPool("rims:a", List.of(new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.ItemEntry("rims:gem", 7))),
                new LootPool("rims:b", List.of(new LootEntry.PoolReference("rims:a", 1)))));
    }

    private static DataValidationException reject(Map<String, List<CountRange>> counts) {
        return assertThrows(DataValidationException.class, () -> LootTable.compile(catalog(), counts));
    }

    @Test void padsEveryOmittedPoolWithTheDefaultOneByOneCount() {
        LootCatalog catalogue = catalog();
        LootTable table = LootTable.compile(catalogue,
                Map.of("rims:a", List.of(CountRange.exact(2), new CountRange(16, 32))));
        assertEquals(List.of(CountRange.exact(2), new CountRange(16, 32)), table.counts("rims:a"));
        assertEquals(List.of(CountRange.exact(1)), table.counts("rims:b"));
        assertEquals(2, table.poolCount());
        assertEquals(List.of(), table.counts("rims:absent"));
        assertSame(catalogue, table.catalog());
    }

    @Test void aCompletelyEmptyCountMapIsStillAPublishableTable() {
        LootTable table = LootTable.compile(catalog(), Map.of());
        assertEquals(List.of(CountRange.exact(1), CountRange.exact(1)), table.counts("rims:a"));
        assertEquals(List.of(CountRange.exact(1)), table.counts("rims:b"));
    }

    @Test void rejectsCountKeysThatNameAPoolTheCatalogDoesNotDeclare() {
        DataValidationException rejected = reject(Map.of("rims:missing", List.of(CountRange.exact(1))));
        assertEquals(DataValidationError.MISSING_POOL_REFERENCE, rejected.error());
        assertEquals("counts[rims:missing]", rejected.path());
    }

    @Test void rejectsCountVectorsThatDoNotAlignOneToOneWithEntries() {
        DataValidationException tooFew = reject(Map.of("rims:a", List.of(CountRange.exact(1))));
        assertEquals(DataValidationError.TOO_MANY_ENTRIES, tooFew.error());
        assertEquals("counts[rims:a]", tooFew.path());

        DataValidationException tooMany = reject(Map.of("rims:b",
                List.of(CountRange.exact(1), CountRange.exact(1))));
        assertEquals(DataValidationError.TOO_MANY_ENTRIES, tooMany.error());
    }

    @Test void hashIsSensitiveToCountsButNotToMapOrder() {
        Map<String, List<CountRange>> forward = new LinkedHashMap<>();
        forward.put("rims:a", List.of(CountRange.exact(2), CountRange.exact(3)));
        forward.put("rims:b", List.of(new CountRange(4, 8)));
        Map<String, List<CountRange>> backward = new LinkedHashMap<>();
        backward.put("rims:b", List.of(new CountRange(4, 8)));
        backward.put("rims:a", List.of(CountRange.exact(2), CountRange.exact(3)));
        LootTable first = LootTable.compile(catalog(), forward);
        LootTable second = LootTable.compile(catalog(), backward);
        assertEquals(first.contentHash(), second.contentHash());

        LootTable changed = LootTable.compile(catalog(),
                Map.of("rims:a", List.of(CountRange.exact(2), CountRange.exact(4))));
        assertNotEquals(first.contentHash(), changed.contentHash());
        assertNotEquals(first.contentHash(), LootTable.compile(catalog(), Map.of()).contentHash());
    }

    @Test void identicalContentAlwaysProducesTheSameHash() {
        LootTable first = LootTable.compile(catalog(),
                Map.of("rims:a", List.of(CountRange.exact(2), new CountRange(4, 8))));
        LootTable second = LootTable.compile(catalog(),
                Map.of("rims:a", List.of(CountRange.exact(2), new CountRange(4, 8))));
        assertEquals(first.contentHash(), second.contentHash());
        assertEquals(64, first.contentHash().length());
        assertTrue(first.contentHash().matches("[0-9a-f]{64}"), first::contentHash);
        assertEquals("rims.loot-table.v3", LootTable.DOMAIN);
    }

    @Test void requiresNonNullArguments() {
        assertThrows(NullPointerException.class, () -> LootTable.compile(null, Map.of()));
        assertThrows(NullPointerException.class, () -> LootTable.compile(catalog(), null));
        LootTable table = LootTable.compile(catalog(), Map.of());
        assertThrows(NullPointerException.class, () -> table.counts(null));
    }

    @Test void countRangesRejectOutOfRangeAndReversedValues() {
        assertEquals(1, CountRange.MIN_COUNT);
        assertEquals(64, CountRange.MAX_COUNT);
        assertEquals("[1,1]", CountRange.exact(1).toString());
        assertTrue(CountRange.exact(5).isExact());
        assertThrows(IllegalArgumentException.class, () -> new CountRange(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new CountRange(1, 65));
        assertThrows(IllegalArgumentException.class, () -> new CountRange(5, 3));
        assertThrows(IllegalArgumentException.class, () -> CountRange.exact(0));
    }
}
