package io.github.shir0tak1na.rims.services.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost.LoadReport;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost.ReloadResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class LootCatalogHostTest {
    private static LootPool pool(String id, LootEntry... entries) {
        return new LootPool(id, List.of(entries));
    }

    private static LootEntry.ItemEntry item(String id, int weight) {
        return new LootEntry.ItemEntry(id, weight);
    }

    private static LoadReport report(int filesRead, LootPool... pools) {
        return new LoadReport(List.of(pools), List.of(), filesRead);
    }

    /** Mutable source so one host can observe a good, then a rejected, then a repaired attempt. */
    private static final class MutableSource implements LootCatalogHost.Source {
        private LoadReport next;
        private int calls;

        @Override
        public LoadReport load() {
            calls++;
            return next;
        }
    }

    @Test void isInertBeforeTheFirstPublication() {
        LootCatalogHost host = new LootCatalogHost(() -> report(0));
        assertEquals(Optional.empty(), host.current());
        assertEquals(Optional.empty(), host.contentHash());
        assertEquals(0, host.generation());
        assertEquals(0, host.poolCount());
    }

    @Test void publishesAtomicallyAndCountsEverySuccessfulGeneration() {
        LootCatalogHost host = new LootCatalogHost(
                () -> report(2, pool("rims:pubb/roll", item("rims:a/coin", 3), new LootEntry.PoolReference("rims:pubb/common", 5)),
                        pool("rims:pubb/common", item("rims:a/coin", 1))));
        ReloadResult first = host.reload();
        assertTrue(first.accepted(), () -> first.diagnostics().toString());
        assertEquals(1, first.activeGeneration());
        assertEquals(2, first.activePools());
        assertEquals(2, first.filesRead());
        assertTrue(first.diagnostics().isEmpty());
        LootTable table = host.current().orElseThrow();
        assertEquals(table.contentHash(), first.contentHash());
        assertEquals(table.contentHash(), host.contentHash().orElseThrow());
        assertEquals(2, host.poolCount());

        ReloadResult second = host.reload();
        assertTrue(second.accepted());
        assertEquals(2, second.activeGeneration());
        assertEquals(first.contentHash(), second.contentHash());
        assertNotSame(table, host.current().orElseThrow());
    }

    @Test void rejectedAuthoringReportKeepsTheLastGoodCatalogueAndGeneration() {
        MutableSource source = new MutableSource();
        source.next = report(1, pool("rims:pubb/ok", item("rims:a/coin", 3)));
        LootCatalogHost host = new LootCatalogHost(source);
        ReloadResult accepted = host.reload();
        assertTrue(accepted.accepted());
        LootTable good = host.current().orElseThrow();

        source.next = new LoadReport(List.of(pool("rims:pubb/broken", item("rims:a/coin", 1))),
                List.of("broken.json:1:1 $ [INVALID_JSON] unexpected end of input"), 1);
        ReloadResult rejected = host.reload();
        assertFalse(rejected.accepted());
        assertEquals(1, rejected.activeGeneration());
        assertEquals(1, rejected.activePools());
        assertEquals(List.of("broken.json:1:1 $ [INVALID_JSON] unexpected end of input"), rejected.diagnostics());
        assertEquals(good.contentHash(), rejected.contentHash());
        assertSame(good, host.current().orElseThrow());
        assertEquals(1, host.generation());
        assertEquals(2, source.calls);
    }

    @Test void frozenCompileRejectionBecomesADiagnosticInsteadOfAnException() {
        LootCatalogHost host = new LootCatalogHost(() -> report(2,
                pool("rims:pubb/a", new LootEntry.PoolReference("rims:pubb/b", 1)),
                pool("rims:pubb/b", new LootEntry.PoolReference("rims:pubb/a", 1))));
        ReloadResult result = host.reload();
        assertFalse(result.accepted());
        assertEquals(1, result.diagnostics().size());
        assertTrue(result.diagnostics().getFirst().contains("[CYCLIC_POOL_REFERENCE]"),
                () -> result.diagnostics().toString());
        assertEquals(0, host.generation());
        assertEquals(Optional.empty(), host.current());
    }

    @Test void contentHashIgnoresFileOrderButTracksContent() {
        LootCatalogHost forward = new LootCatalogHost(() -> report(2,
                pool("rims:pubb/a", item("rims:a/coin", 3)), pool("rims:pubb/b", item("rims:a/gem", 7))));
        LootCatalogHost backward = new LootCatalogHost(() -> report(2,
                pool("rims:pubb/b", item("rims:a/gem", 7)), pool("rims:pubb/a", item("rims:a/coin", 3))));
        assertTrue(forward.reload().accepted());
        assertTrue(backward.reload().accepted());
        assertEquals(forward.contentHash(), backward.contentHash());

        LootCatalogHost changed = new LootCatalogHost(
                () -> report(1, pool("rims:pubb/a", item("rims:a/coin", 4))));
        assertTrue(changed.reload().accepted());
        assertNotEquals(forward.contentHash(), changed.contentHash());
    }

    @Test void concurrentReadersAlwaysSeeThePublishedCatalogue() throws Exception {
        LootCatalogHost host = new LootCatalogHost(() -> report(1, pool("rims:pubb/a", item("rims:a/coin", 3))));
        assertTrue(host.reload().accepted());
        LootTable published = host.current().orElseThrow();
        int threads = 8;
        int perThread = 25;
        ExecutorService readers = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                futures.add(readers.submit(() -> {
                    start.await();
                    int matched = 0;
                    for (int read = 0; read < perThread; read++) {
                        if (host.current().orElseThrow() == published) matched++;
                    }
                    return matched;
                }));
            }
            start.countDown();
            int matched = 0;
            for (Future<Integer> future : futures) matched += future.get(30, TimeUnit.SECONDS);
            assertEquals(threads * perThread, matched);
        } finally {
            readers.shutdownNow();
        }
        assertEquals(published.contentHash(), host.contentHash().orElseThrow());
        assertEquals(1, host.generation());
    }

    @Test void emptyDraftPublishesTheFrozenEmptyCatalogue() {
        // The host follows LootCatalog: an empty draft is a legal catalogue. Refusing an empty edit is
        // the authoring loader policy (LOOT_DIRECTORY_EMPTY), not a service-layer rule.
        LootCatalogHost host = new LootCatalogHost(() -> report(0));
        ReloadResult result = host.reload();
        assertTrue(result.accepted());
        assertEquals(0, result.activePools());
        assertEquals(1, result.activeGeneration());
        assertEquals(LootTable.compile(LootCatalog.compile(List.of()), Map.of()).contentHash(),
                result.contentHash());
    }

    @Test void requiresASource() {
        assertThrows(NullPointerException.class, () -> new LootCatalogHost(null));
    }

    @Test void publishesTheCountRangesOfEveryPoolAndPadsTheRest() {
        LootCatalogHost host = new LootCatalogHost(() -> new LoadReport(
                List.of(pool("rims:pubb/a", item("rims:a/coin", 3)), pool("rims:pubb/b", item("rims:a/gem", 1))),
                Map.of("rims:pubb/a", List.of(new CountRange(2, 16))), List.of(), 2));
        ReloadResult result = host.reload();
        assertTrue(result.accepted(), () -> result.diagnostics().toString());
        LootTable table = host.current().orElseThrow();
        assertEquals(List.of(new CountRange(2, 16)), table.counts("rims:pubb/a"));
        assertEquals(List.of(CountRange.exact(1)), table.counts("rims:pubb/b"));
        assertEquals(2, host.poolCount());
        assertEquals(2, table.catalog().poolCount());
    }

    @Test void misalignedCountsAreRejectedAndKeepThePreviousTable() {
        MutableSource source = new MutableSource();
        source.next = new LoadReport(List.of(pool("rims:pubb/a", item("rims:a/coin", 3))),
                Map.of("rims:pubb/a", List.of(new CountRange(2, 4))), List.of(), 1);
        LootCatalogHost host = new LootCatalogHost(source);
        assertTrue(host.reload().accepted());
        LootTable good = host.current().orElseThrow();

        source.next = new LoadReport(List.of(pool("rims:pubb/a", item("rims:a/coin", 3))),
                Map.of("rims:pubb/a", List.of(CountRange.exact(1), CountRange.exact(1))), List.of(), 1);
        ReloadResult rejected = host.reload();
        assertFalse(rejected.accepted());
        assertEquals(1, rejected.activeGeneration());
        assertEquals(1, rejected.activePools());
        assertEquals(1, rejected.diagnostics().size());
        assertTrue(rejected.diagnostics().getFirst().contains("[TOO_MANY_ENTRIES]"),
                () -> rejected.diagnostics().toString());
        assertEquals(good.contentHash(), rejected.contentHash());
        assertSame(good, host.current().orElseThrow());
        assertEquals(1, host.generation());
        assertEquals(List.of(new CountRange(2, 4)), host.current().orElseThrow().counts("rims:pubb/a"));
    }

    @Test void contentHashTracksCountsNotOnlyTheCatalog() {
        LootCatalogHost tiny = new LootCatalogHost(() -> new LoadReport(
                List.of(pool("rims:pubb/a", item("rims:a/coin", 3))),
                Map.of("rims:pubb/a", List.of(CountRange.exact(1))), List.of(), 1));
        LootCatalogHost big = new LootCatalogHost(() -> new LoadReport(
                List.of(pool("rims:pubb/a", item("rims:a/coin", 3))),
                Map.of("rims:pubb/a", List.of(new CountRange(16, 32))), List.of(), 1));
        assertTrue(tiny.reload().accepted());
        assertTrue(big.reload().accepted());
        assertEquals(tiny.current().orElseThrow().catalog().contentHash(),
                big.current().orElseThrow().catalog().contentHash());
        assertNotEquals(tiny.contentHash(), big.contentHash());
    }
}
