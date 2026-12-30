package io.github.shir0tak1na.rims.spike.pinning;

/** One weighted loot entry; nested pool references are resolved by LootCatalog. */
public sealed interface LootEntry permits LootEntry.ItemEntry, LootEntry.PoolReference {
    int weight();

    record ItemEntry(String itemId, int weight) implements LootEntry {
    }

    record PoolReference(String poolId, int weight) implements LootEntry {
    }
}
