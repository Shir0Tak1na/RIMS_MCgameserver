package io.github.shir0tak1na.rims.spike.pinning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class DefinitionPinningTest {
    private static ConfigSnapshot config(long ticks, boolean enabled) {
        return ConfigSnapshot.compile(java.util.Map.of("ticks", new ConfigValue.IntValue(ticks), "enabled", new ConfigValue.BoolValue(enabled)));
    }

    private static LootCatalog loot(String itemId, int weight) {
        return LootCatalog.compile(List.of(new LootPool("rims:tier/rare", List.of(new LootEntry.ItemEntry(itemId, weight)))));
    }

    @Test
    void reloadChangesOnlyFuturePins() {
        DefinitionRegistry registry = new DefinitionRegistry();
        assertThrows(IllegalStateException.class, registry::pinForNewInstance);
        ConfigSnapshot configV1 = config(100, true);
        LootCatalog lootV1 = loot("minecraft:apple", 10);
        DefinitionRegistry.Published publishedV1 = registry.install("v1", configV1, lootV1);
        DefinitionRegistry.PinnedDefinitions instanceA = registry.pinForNewInstance();
        String definitionV1 = instanceA.bundle().definitionHash();
        assertEquals(1, instanceA.generation());
        assertEquals("v1", instanceA.label());
        assertEquals(configV1.contentHash(), instanceA.bundle().config().contentHash());
        assertEquals(lootV1.contentHash(), instanceA.bundle().loot().contentHash());
        assertSame(publishedV1.bundle(), instanceA.bundle());

        ConfigSnapshot configV2 = config(200, false);
        LootCatalog lootV2 = loot("minecraft:golden_apple", 20);
        DefinitionRegistry.Published publishedV2 = registry.install("v2", configV2, lootV2);
        DefinitionRegistry.PinnedDefinitions instanceB = registry.pinForNewInstance();
        assertEquals(2, instanceB.generation());
        assertEquals("v2", instanceB.label());
        assertNotEquals(definitionV1, instanceB.bundle().definitionHash());
        assertEquals(new ConfigValue.IntValue(200), instanceB.bundle().config().value("ticks"));
        assertEquals(20, instanceB.bundle().loot().pool("rims:tier/rare").entries().get(0).weight());

        assertEquals(1, instanceA.generation());
        assertEquals("v1", instanceA.label());
        assertEquals(definitionV1, instanceA.bundle().definitionHash());
        assertEquals(new ConfigValue.IntValue(100), instanceA.bundle().config().value("ticks"));
        assertEquals(10, instanceA.bundle().loot().pool("rims:tier/rare").entries().get(0).weight());
        assertEquals("minecraft:apple", ((LootEntry.ItemEntry) instanceA.bundle().loot().pool("rims:tier/rare").entries().get(0)).itemId());
        assertEquals(publishedV2.bundle(), registry.current().bundle());
    }

    @Test
    void definitionHashIsDeterministicAndCoversBothInputs() {
        ConfigSnapshot config = config(100, true);
        LootCatalog loot = loot("minecraft:apple", 10);
        DefinitionBundle first = DefinitionBundle.compose(config, loot);
        DefinitionBundle second = DefinitionBundle.compose(config(100, true), loot("minecraft:apple", 10));
        assertEquals(first.definitionHash(), second.definitionHash());
        assertTrue(first.definitionHash().matches("[0-9a-f]{64}"));
        assertNotEquals(first.definitionHash(), DefinitionBundle.compose(config(101, true), loot).definitionHash());
        assertNotEquals(first.definitionHash(), DefinitionBundle.compose(config, loot("minecraft:apple", 11)).definitionHash());
        DefinitionRegistry registry = new DefinitionRegistry();
        long gen1 = registry.install("same-label", config, loot).generation();
        long gen2 = registry.install("same-label", config, loot).generation();
        assertEquals(1, gen1);
        assertEquals(2, gen2);
        assertEquals(registry.current().bundle().definitionHash(), first.definitionHash());
    }

    @Test
    void rejectsInvalidPublicationLabels() {
        DefinitionRegistry registry = new DefinitionRegistry();
        assertThrows(IllegalArgumentException.class, () -> registry.install("", config(1, true), loot("minecraft:apple", 1)));
        assertThrows(IllegalArgumentException.class, () -> registry.install("  ", config(1, true), loot("minecraft:apple", 1)));
        assertThrows(IllegalArgumentException.class, () -> registry.install(null, config(1, true), loot("minecraft:apple", 1)));
        assertThrows(IllegalStateException.class, registry::current);
    }

    @Test
    void concurrentPinsNeverTearConfigFromLoot() throws Exception {
        DefinitionRegistry registry = new DefinitionRegistry();
        registry.install("baseline", ConfigSnapshot.compile(java.util.Map.of("generation", new ConfigValue.IntValue(1))), loot("minecraft:apple", 2));
        int reloads = 200;
        int readers = 4;
        int pinsPerReader = 2_000;
        ExecutorService pool = Executors.newFixedThreadPool(readers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int r = 0; r < readers; r++) {
            futures.add(pool.submit(() -> {
                start.await();
                int checked = 0;
                for (int i = 0; i < pinsPerReader; i++) {
                    DefinitionRegistry.PinnedDefinitions pin = registry.pinForNewInstance();
                    long generation = ((ConfigValue.IntValue) pin.bundle().config().value("generation")).value();
                    int weight = pin.bundle().loot().pool("rims:tier/rare").entries().get(0).weight();
                    if (generation != pin.generation() || weight != (int) generation + 1) {
                        throw new AssertionError("torn snapshot: generation=" + generation + " pin=" + pin.generation() + " weight=" + weight);
                    }
                    checked++;
                }
                return checked;
            }));
        }
        start.countDown();
        for (long reload = 1; reload <= reloads; reload++) {
            long registryGeneration = reload + 1;
            registry.install("reload-" + reload,
                    ConfigSnapshot.compile(java.util.Map.of("generation", new ConfigValue.IntValue(registryGeneration))),
                    loot("minecraft:apple", (int) registryGeneration + 1));
        }
        int checked = 0;
        for (Future<Integer> future : futures) {
            checked += future.get(10, TimeUnit.SECONDS);
        }
        pool.shutdownNow();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals(readers * pinsPerReader, checked);
        assertEquals(reloads + 1, registry.current().generation());
    }
}
