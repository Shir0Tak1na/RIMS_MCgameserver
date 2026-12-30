package io.github.shir0tak1na.rims.api.runtime;

/**
 * One weighted loot entry. Entry order within a pool is significant and is
 * preserved by {@link LootCatalog}; weights and ids are validated at compile time.
 */
public sealed interface LootEntry permits LootEntry.ItemEntry, LootEntry.PoolReference {
    /** Positive integer weight in the inclusive range declared by {@link LootCatalog}. */
    int weight();

    /**
     * Leaf that names an item id.
     *
     * @param itemId lowercase namespaced id, validated when the catalog compiles
     * @param weight weight of this occurrence
     */
    record ItemEntry(String itemId, int weight) implements LootEntry {
    }

    /**
     * Weighted reference to another pool declared in the same catalog.
     *
     * @param poolId target pool id, validated when the catalog compiles
     * @param weight weight of this occurrence, not a replacement for the target's weights
     */
    record PoolReference(String poolId, int weight) implements LootEntry {
    }
}
