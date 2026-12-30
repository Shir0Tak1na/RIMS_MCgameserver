package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

/**
 * Frozen v1 vectors. Expected digests were computed outside the JVM from the
 * documented big-endian byte layout; these tests fail on any wire-format drift.
 */
class RuntimeDataGoldenTest {
    static final String CONFIG_VECTOR_HASH = "7b9105224c0657b4043d54fd76d14c3a91f63182ff59a84dd835f90a27b1cf8f";
    static final String CONFIG_EMPTY_HASH = "d76e7cf8a26c3df2fc8a049e7fbb4ac3058b585b714928ec269e1b1d14f6b4c9";
    static final String LOOT_VECTOR_HASH = "d37e7a0edd31073094ce9c1bb309811853acb6fd2b8b354f983b4a2e80b5cb4d";
    static final String LOOT_EMPTY_HASH = "4901664274d6243868b63b3131e26d1d8d2799ffab43874216af5b54157ad3b3";
    static final String BUNDLE_VECTOR_HASH = "a43a58f1227e62486e8bd6463730a1d4acaa385fc58f0904511b7872e2f63353";

    static Map<String, ConfigValue> configDraft() {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        draft.put("zeta", new ConfigValue.BoolValue(false));
        draft.put("title", new ConfigValue.StringValue("万千🌊"));
        draft.put("omega", new ConfigValue.IntValue(Long.MIN_VALUE));
        draft.put("beta", new ConfigValue.BoolValue(true));
        draft.put("alpha", new ConfigValue.IntValue(-42));
        return draft;
    }

    static LootCatalog lootVector() {
        return LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(
                        new LootEntry.PoolReference("rims:rewards", 5),
                        new LootEntry.ItemEntry("rims:coin", 10))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1)))));
    }

    @Test
    void configGoldenVectorSortsKeysAndTagsScalarTypes() {
        ConfigSnapshot config = ConfigSnapshot.compile(configDraft());
        assertEquals(CONFIG_VECTOR_HASH, config.contentHash());
        assertEquals(List.of("alpha", "beta", "omega", "title", "zeta"), new ArrayList<>(config.values().keySet()));
        assertEquals(new ConfigValue.IntValue(-42), config.value("alpha").orElseThrow());
        assertEquals(new ConfigValue.BoolValue(true), config.value("beta").orElseThrow());
        assertEquals(new ConfigValue.IntValue(Long.MIN_VALUE), config.value("omega").orElseThrow());
        assertEquals(new ConfigValue.StringValue("万千🌊"), config.value("title").orElseThrow());
        assertEquals(new ConfigValue.BoolValue(false), config.value("zeta").orElseThrow());
        assertEquals(5, config.size());
        assertEquals(CONFIG_EMPTY_HASH, ConfigSnapshot.compile(Map.of()).contentHash());
        assertEquals(0, ConfigSnapshot.compile(Map.of()).size());
    }

    @Test
    void lootGoldenVectorSortsPoolsAndPreservesEntryOrderAndDuplicates() {
        LootCatalog loot = lootVector();
        assertEquals(LOOT_VECTOR_HASH, loot.contentHash());
        assertEquals(List.of("rims:gems", "rims:rewards", "rims:root"), new ArrayList<>(loot.pools().keySet()));
        assertEquals(3, loot.poolCount());
        assertEquals(List.of(
                new LootEntry.ItemEntry("rims:coin", 3),
                new LootEntry.PoolReference("rims:gems", 2),
                new LootEntry.ItemEntry("rims:coin", 3)),
                loot.pool("rims:rewards").orElseThrow().entries());
        assertEquals(List.of(
                new LootEntry.PoolReference("rims:rewards", 5),
                new LootEntry.ItemEntry("rims:coin", 10)),
                loot.pool("rims:root").orElseThrow().entries());
        LootCatalog empty = LootCatalog.compile(List.of());
        assertEquals(LOOT_EMPTY_HASH, empty.contentHash());
        assertEquals(0, empty.poolCount());
    }

    @Test
    void bundleGoldenVectorBindsBothHashesWithDomainAndNewlines() {
        DefinitionBundle bundle = DefinitionBundle.compose(
                ConfigSnapshot.compile(configDraft()), lootVector());
        assertEquals(BUNDLE_VECTOR_HASH, bundle.definitionHash());
        assertEquals(CONFIG_VECTOR_HASH, bundle.config().contentHash());
        assertEquals(LOOT_VECTOR_HASH, bundle.loot().contentHash());
    }

    @Test
    void configHashMapAndStringTypesAreSensitive() {
        Set<String> hashes = new HashSet<>();
        for (ConfigValue value : List.of(
                new ConfigValue.IntValue(10), new ConfigValue.IntValue(0), new ConfigValue.IntValue(11),
                new ConfigValue.IntValue(Long.MAX_VALUE), new ConfigValue.IntValue(Long.MIN_VALUE),
                new ConfigValue.BoolValue(true), new ConfigValue.BoolValue(false),
                new ConfigValue.StringValue("10"), new ConfigValue.StringValue("0"),
                new ConfigValue.StringValue("true"), new ConfigValue.StringValue("false"),
                new ConfigValue.StringValue(""))) {
            String hash = ConfigSnapshot.compile(Map.of("value", value)).contentHash();
            assertTrue(hash.matches("[0-9a-f]{64}"));
            assertTrue(hashes.add(hash), "different typed scalar produced the same hash: " + value);
        }
        assertEquals(12, hashes.size());
    }

    @Test
    void configHashIgnoresMapIterationOrder() {
        Map<String, ConfigValue> reversed = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>(configDraft().keySet());
        for (int i = keys.size() - 1; i >= 0; i--) {
            reversed.put(keys.get(i), configDraft().get(keys.get(i)));
        }
        assertEquals(CONFIG_VECTOR_HASH, ConfigSnapshot.compile(reversed).contentHash());
    }

    @Test
    void lootHashIsOrderSensitivePerEntriesAndOrderInvariantAcrossPools() {
        LootCatalog base = lootVector();
        LootCatalog reorderedPools = LootCatalog.compile(List.of(
                base.pool("rims:rewards").orElseThrow(),
                base.pool("rims:root").orElseThrow(),
                base.pool("rims:gems").orElseThrow()));
        assertEquals(base.contentHash(), reorderedPools.contentHash());

        LootCatalog reorderedEntries = LootCatalog.compile(List.of(
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:root", List.of(
                        new LootEntry.ItemEntry("rims:coin", 10),
                        new LootEntry.PoolReference("rims:rewards", 5)))));
        assertNotEquals(base.contentHash(), reorderedEntries.contentHash());
    }

    @Test
    void lootHashChangesForWeightNameReferenceTargetAndPoolId() {
        String baseHash = lootVector().contentHash();
        LootCatalog weightChanged = LootCatalog.compile(List.of(
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 4),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:root", List.of(
                        new LootEntry.PoolReference("rims:rewards", 5),
                        new LootEntry.ItemEntry("rims:coin", 10)))));
        LootCatalog itemChanged = LootCatalog.compile(List.of(
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:root", List.of(
                        new LootEntry.PoolReference("rims:rewards", 5),
                        new LootEntry.ItemEntry("rims:ingot", 10)))));
        LootCatalog refChanged = LootCatalog.compile(List.of(
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:root", List.of(
                        new LootEntry.PoolReference("rims:rewards", 5),
                        new LootEntry.PoolReference("rims:gems", 10)))));
        LootCatalog renamedPool = LootCatalog.compile(List.of(
                new LootPool("rims:gems", List.of(new LootEntry.ItemEntry("rims:gem", 1))),
                new LootPool("rims:rewards", List.of(
                        new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.PoolReference("rims:gems", 2),
                        new LootEntry.ItemEntry("rims:coin", 3))),
                new LootPool("rims:root2", List.of(
                        new LootEntry.PoolReference("rims:rewards", 5),
                        new LootEntry.ItemEntry("rims:coin", 10)))));
        for (LootCatalog changed : List.of(weightChanged, itemChanged, refChanged, renamedPool)) {
            assertNotEquals(baseHash, changed.contentHash());
        }
    }

    @Test
    void lootHashDistinguishesItemAndPoolReferenceWithTheSameName() {
        LootCatalog item = LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(new LootEntry.ItemEntry("rims:x", 1))),
                new LootPool("rims:x", List.of(new LootEntry.ItemEntry("rims:leaf", 1)))));
        LootCatalog reference = LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(new LootEntry.PoolReference("rims:x", 1))),
                new LootPool("rims:x", List.of(new LootEntry.ItemEntry("rims:leaf", 1)))));
        assertNotEquals(item.contentHash(), reference.contentHash());
    }

    @Test
    void bundleChangesWhenEitherInputChangesAndIsDeterministic() {
        ConfigSnapshot config1 = ConfigSnapshot.compile(Map.of("tick", new ConfigValue.IntValue(1)));
        ConfigSnapshot config2 = ConfigSnapshot.compile(Map.of("tick", new ConfigValue.IntValue(2)));
        LootCatalog loot1 = LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(new LootEntry.ItemEntry("rims:coin", 1)))));
        LootCatalog loot2 = LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(new LootEntry.ItemEntry("rims:coin", 2)))));
        DefinitionBundle a = DefinitionBundle.compose(config1, loot1);
        DefinitionBundle b = DefinitionBundle.compose(config1, loot2);
        DefinitionBundle c = DefinitionBundle.compose(config2, loot1);
        DefinitionBundle again = DefinitionBundle.compose(config1, loot1);
        assertEquals(a.definitionHash(), again.definitionHash());
        assertNotEquals(a.definitionHash(), b.definitionHash());
        assertNotEquals(a.definitionHash(), c.definitionHash());
        assertNotEquals(b.definitionHash(), c.definitionHash());
        assertTrue(a.definitionHash().matches("[0-9a-f]{64}"));
    }
}
