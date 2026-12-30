package io.github.shir0tak1na.rims.api.runtime;

/**
 * Stable machine-readable validation codes for runtime data contracts v1.
 *
 * <p>The enum constant name is the wire/log code. Codes are grouped by their owning
 * validator: configuration codes are emitted by {@link ConfigSnapshot}, and loot
 * codes by {@link LootCatalog}. Detailed exception messages are diagnostic only;
 * callers may rely on the code and the logical {@link DataValidationException#path()}.
 */
public enum DataValidationError {
    /** The configuration draft contains more than {@link ConfigSnapshot#MAX_ENTRIES} entries. */
    TOO_MANY_CONFIG_ENTRIES,
    /** A configuration key is null, longer than {@link ConfigSnapshot#MAX_KEY_LENGTH}, or does not match the key grammar. */
    INVALID_CONFIG_KEY,
    /** The map contains a null configuration value. */
    NULL_CONFIG_VALUE,
    /** A string configuration value is not well-formed Unicode (it contains an unpaired surrogate). */
    INVALID_CONFIG_STRING,
    /** A string configuration value exceeds {@link ConfigSnapshot#MAX_STRING_VALUE_LENGTH} UTF-16 code units. */
    CONFIG_STRING_TOO_LONG,

    /** The loot draft contains more than {@link LootCatalog#MAX_POOLS} list elements. */
    TOO_MANY_POOLS,
    /** A loot draft list contains a null pool element. */
    NULL_POOL,
    /** A pool id is longer than 256 characters or does not match the namespaced-id grammar. Null pool ids are rejected earlier by {@link LootPool#LootPool}. */
    INVALID_POOL_ID,
    /** Two draft pools declare the same id. */
    DUPLICATE_POOL,
    /** A pool has no entries. */
    EMPTY_POOL,
    /** A pool contains more than {@link LootCatalog#MAX_ENTRIES_PER_POOL} entries. */
    TOO_MANY_ENTRIES,
    /** The cumulative number of entries across all pools exceeds {@link LootCatalog#MAX_TOTAL_ENTRIES}. */
    TOO_MANY_TOTAL_ENTRIES,
    /** An entry weight is outside the inclusive range {@code [MIN_WEIGHT, MAX_WEIGHT]}. */
    INVALID_WEIGHT,
    /** An item entry names a null, overlong or malformed item id. */
    INVALID_ITEM_ID,
    /** A nested-pool entry names a null, overlong or malformed pool id. */
    INVALID_REFERENCE_ID,
    /** A nested-pool reference targets an id that is not declared by the catalog. */
    MISSING_POOL_REFERENCE,
    /** Pool references form a directed cycle. */
    CYCLIC_POOL_REFERENCE,
    /** The longest reference path from a reachable root exceeds {@link LootCatalog#MAX_NESTING_DEPTH} edges. */
    NESTING_TOO_DEEP
}
