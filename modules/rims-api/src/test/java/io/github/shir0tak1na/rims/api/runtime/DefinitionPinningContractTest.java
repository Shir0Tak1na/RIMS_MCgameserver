package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.shir0tak1na.rims.api.runtime.DefinitionRegistry.PinnedDefinitions;
import io.github.shir0tak1na.rims.api.runtime.DefinitionRegistry.Publication;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class DefinitionPinningContractTest {
    private static ConfigSnapshot config(int generation) {
        return ConfigSnapshot.compile(Map.of("generation", new ConfigValue.IntValue(generation)));
    }

    private static LootCatalog loot(int weight) {
        return LootCatalog.compile(List.of(
                new LootPool("rims:roll", List.of(new LootEntry.ItemEntry("rims:coin", weight)))));
    }

    private static void assertPublished(Publication publication, long generation, String label) {
        assertEquals(generation, publication.generation());
        assertEquals(label, publication.label());
        assertEquals(new ConfigValue.IntValue(generation), publication.bundle().config().value("generation").orElseThrow());
        assertEquals(1, publication.bundle().loot().poolCount());
        assertEquals(List.of(new LootEntry.ItemEntry("rims:coin", (int) generation)),
                publication.bundle().loot().pool("rims:roll").orElseThrow().entries());
    }

    private static void assertPinned(PinnedDefinitions pin, long generation, String label) {
        assertEquals(generation, pin.generation());
        assertEquals(label, pin.label());
        assertEquals(new ConfigValue.IntValue(generation), pin.bundle().config().value("generation").orElseThrow());
        assertEquals(1, pin.bundle().loot().poolCount());
        assertEquals(List.of(new LootEntry.ItemEntry("rims:coin", (int) generation)),
                pin.bundle().loot().pool("rims:roll").orElseThrow().entries());
    }

    @Test
    void uninitializedRegistryRejectsCurrentAndPinWithStableStateError() {
        DefinitionRegistry registry = new DefinitionRegistry();
        IllegalStateException current = assertThrows(IllegalStateException.class, registry::current);
        assertEquals("No definitions have been installed", current.getMessage());
        IllegalStateException pin = assertThrows(IllegalStateException.class, registry::pinForNewInstance);
        assertEquals("No definitions have been installed", pin.getMessage());
        Publication first = registry.install("reload-1", config(1), loot(1));
        assertSame(first, registry.current());
        assertPinned(registry.pinForNewInstance(), 1, "reload-1");
    }

    @Test
    void installCreatesOneBasedPublicationAndPinForNewInstance() {
        DefinitionRegistry registry = new DefinitionRegistry();
        ConfigSnapshot config = config(1);
        LootCatalog loot = loot(1);
        DefinitionBundle expected = DefinitionBundle.compose(config, loot);
        Publication publication = registry.install("reload-1", config, loot);
        assertEquals(1, publication.generation());
        assertEquals("reload-1", publication.label());
        assertSame(config, publication.bundle().config());
        assertSame(loot, publication.bundle().loot());
        assertEquals(expected.definitionHash(), publication.bundle().definitionHash());
        assertSame(publication, registry.current());
        PinnedDefinitions pin = registry.pinForNewInstance();
        assertPinned(pin, 1, "reload-1");
        assertSame(publication.bundle(), pin.bundle());

        Publication second = registry.install("second-same-content", config, loot);
        assertEquals(2, second.generation());
        assertEquals(publication.bundle().definitionHash(), second.bundle().definitionHash());
        assertEquals(publication.bundle().config().contentHash(), second.bundle().config().contentHash());
        assertEquals(publication.bundle().loot().contentHash(), second.bundle().loot().contentHash());
        assertEquals("reload-1", pin.label());
        assertEquals(1, pin.generation());
        assertEquals("second-same-content", registry.current().label());
        assertEquals(2, registry.pinForNewInstance().generation());
    }

    @Test
    void reloadChangesOnlyFuturePinsAndLeavesOldPublicationUntouched() {
        DefinitionRegistry registry = new DefinitionRegistry();
        Publication first = registry.install("reload-1", config(1), loot(1));
        PinnedDefinitions oldPin = registry.pinForNewInstance();
        String oldDefinitionHash = oldPin.bundle().definitionHash();
        String oldConfigHash = oldPin.bundle().config().contentHash();
        String oldLootHash = oldPin.bundle().loot().contentHash();
        assertEquals(DefinitionBundle.compose(config(1), loot(1)).definitionHash(), oldDefinitionHash);

        Publication second = registry.install("reload-2", config(2), loot(2));
        PinnedDefinitions newPin = registry.pinForNewInstance();

        assertPublished(first, 1, "reload-1");
        assertPinned(oldPin, 1, "reload-1");
        assertEquals(oldDefinitionHash, oldPin.bundle().definitionHash());
        assertEquals(oldConfigHash, oldPin.bundle().config().contentHash());
        assertEquals(oldLootHash, oldPin.bundle().loot().contentHash());
        assertPublished(second, 2, "reload-2");
        assertPinned(newPin, 2, "reload-2");
        assertSame(second, registry.current());
        assertNotEquals(oldDefinitionHash, newPin.bundle().definitionHash());
        assertNotEquals(oldConfigHash, newPin.bundle().config().contentHash());
        assertNotEquals(oldLootHash, newPin.bundle().loot().contentHash());

        Publication third = registry.install("reload-3", config(3), loot(3));
        assertPublished(first, 1, "reload-1");
        assertPinned(oldPin, 1, "reload-1");
        assertPublished(second, 2, "reload-2");
        assertPinned(newPin, 2, "reload-2");
        assertPublished(third, 3, "reload-3");
        assertPinned(registry.pinForNewInstance(), 3, "reload-3");
    }

    @Test
    void failedInstallsDoNotPublishBurnGenerationOrMutatePins() {
        DefinitionRegistry registry = new DefinitionRegistry();
        Publication first = registry.install("reload-1", config(1), loot(1));
        PinnedDefinitions pin = registry.pinForNewInstance();
        ConfigSnapshot goodConfig = config(2);
        LootCatalog goodLoot = loot(2);

        assertThrows(NullPointerException.class, () -> registry.install(null, goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class, () -> registry.install("", goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class, () -> registry.install("   ", goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class, () -> registry.install(" " + (char) 9 + (char) 10, goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class, () -> registry.install("x".repeat(129), goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class, () -> registry.install("🌊".repeat(65), goodConfig, goodLoot));
        assertThrows(IllegalArgumentException.class,
                () -> registry.install("bad" + new String(new char[] {0xD800}), goodConfig, goodLoot));
        assertThrows(NullPointerException.class, () -> registry.install("valid-label", null, goodLoot));
        assertThrows(NullPointerException.class, () -> registry.install("valid-label", goodConfig, null));
        assertThrows(IllegalArgumentException.class, () -> registry.install(" ", null, null));

        assertSame(first, registry.current());
        assertEquals(1, registry.current().generation());
        assertPublished(first, 1, "reload-1");
        assertPinned(pin, 1, "reload-1");
        assertEquals(1, registry.pinForNewInstance().generation());
        Publication second = registry.install("reload-2", goodConfig, goodLoot);
        assertPublished(second, 2, "reload-2");
        assertPinned(pin, 1, "reload-1");
        assertPublished(first, 1, "reload-1");
    }

    @Test
    void labelsAreVerbatimNonblankWellFormedAndLimitedTo128Utf16Units() {
        DefinitionRegistry registry = new DefinitionRegistry();
        String ascii128 = "a".repeat(128);
        String emoji128 = "🌊".repeat(64);
        assertEquals(128, emoji128.length());
        assertEquals(ascii128, registry.install(ascii128, config(1), loot(1)).label());
        assertEquals(" v2 ", registry.install(" v2 ", config(2), loot(2)).label());
        assertEquals(emoji128, registry.install(emoji128, config(3), loot(3)).label());
        assertEquals(3, registry.current().generation());
        assertEquals(emoji128, registry.pinForNewInstance().label());
        assertThrows(IllegalArgumentException.class, () -> registry.install("b".repeat(129), config(4), loot(4)));
        assertThrows(IllegalArgumentException.class, () -> registry.install("🌊".repeat(65), config(4), loot(4)));
        assertEquals(3, registry.current().generation());
        assertEquals(4, registry.install("next", config(4), loot(4)).generation());
    }

    @Test
    void concurrentReloadsAndEightThousandPinsNeverTearOrMutateVersions() throws Exception {
        final int reloads = 200;
        final int maxGeneration = reloads + 1;
        final int readers = 4;
        final int pinsPerReader = 2000; // 8,000 pins total interleaved with 200 reloads.
        ConfigSnapshot[] configs = new ConfigSnapshot[maxGeneration + 1];
        LootCatalog[] loots = new LootCatalog[maxGeneration + 1];
        String[] definitionHashes = new String[maxGeneration + 1];
        for (int g = 1; g <= maxGeneration; g++) {
            configs[g] = config(g);
            loots[g] = loot(g);
            definitionHashes[g] = DefinitionBundle.compose(configs[g], loots[g]).definitionHash();
        }
        DefinitionRegistry registry = new DefinitionRegistry();
        registry.install("reload-1", configs[1], loots[1]);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(readers + 1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            futures.add(pool.submit(() -> {
                start.await();
                for (int g = 2; g <= maxGeneration; g++) {
                    Publication published = registry.install("reload-" + g, configs[g], loots[g]);
                    assertPublished(published, g, "reload-" + g);
                    if ((g & 7) == 0) {
                        Thread.yield();
                    }
                }
                return null;
            }));
            for (int reader = 0; reader < readers; reader++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < pinsPerReader; i++) {
                        PinnedDefinitions pin = registry.pinForNewInstance();
                        long g = pin.generation();
                        if (g < 1 || g > maxGeneration) {
                            throw new AssertionError("generation outside published range: " + g);
                        }
                        String expectedLabel = "reload-" + g;
                        if (!expectedLabel.equals(pin.label())) {
                            throw new AssertionError("label/generation mismatch: " + pin.label() + " vs " + g);
                        }
                        int index = (int) g;
                        assertPinned(pin, g, expectedLabel);
                        if (!definitionHashes[index].equals(pin.bundle().definitionHash())) {
                            throw new AssertionError("torn definition hash at generation " + g);
                        }
                        if (!configs[index].contentHash().equals(pin.bundle().config().contentHash())) {
                            throw new AssertionError("torn config version at generation " + g);
                        }
                        if (!loots[index].contentHash().equals(pin.bundle().loot().contentHash())) {
                            throw new AssertionError("torn loot version at generation " + g);
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
        Publication last = registry.current();
        assertPublished(last, maxGeneration, "reload-" + maxGeneration);
        assertPinned(registry.pinForNewInstance(), maxGeneration, "reload-" + maxGeneration);
    }
}
