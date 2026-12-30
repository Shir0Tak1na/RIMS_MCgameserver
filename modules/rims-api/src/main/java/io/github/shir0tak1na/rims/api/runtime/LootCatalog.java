package io.github.shir0tak1na.rims.api.runtime;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Validated, immutable loot catalog with canonical domain-separated SHA-256 identity.
 *
 * <p>Compilation validates the complete draft before exposing a catalog. Pool input
 * order is normalized by sorting ids; entry order is retained because it is part of
 * the structural identity. The graph of pool references must be acyclic and every
 * directed path is limited to {@link #MAX_NESTING_DEPTH} edges. This value object
 * validates and versions definitions only: weighted draws, nested expansion and
 * duplicate-entry policy at draw time belong to a later LootService contract.
 *
 * <p>The canonical encoding and limits are frozen by runtime data contracts v1;
 * see {@code docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md}.
 */
public final class LootCatalog {
    /** Smallest accepted entry weight, inclusive. */
    public static final int MIN_WEIGHT = 1;
    /** Largest accepted entry weight, inclusive. */
    public static final int MAX_WEIGHT = 1_000_000;
    /** Maximum number of draft pool elements, inclusive. */
    public static final int MAX_POOLS = 1_024;
    /** Maximum entries in one pool, inclusive. */
    public static final int MAX_ENTRIES_PER_POOL = 1_024;
    /** Maximum cumulative entries across all pools, inclusive. */
    public static final int MAX_TOTAL_ENTRIES = 10_000;
    /** Maximum directed reference edges on any nesting path from any root. */
    public static final int MAX_NESTING_DEPTH = 64;

    private static final int MAX_ID_LENGTH = 256;
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final byte[] DOMAIN = "rims.loot-catalog.v1".getBytes(StandardCharsets.US_ASCII);

    private final SortedMap<String, LootPool> pools;
    private final String contentHash;

    private LootCatalog(SortedMap<String, LootPool> validatedPools) {
        this.pools = Collections.unmodifiableSortedMap(validatedPools);
        this.contentHash = Hashes.sha256Hex(canonicalBytes(validatedPools));
    }

    /**
     * Validates a complete loot draft and returns its normalized immutable form.
     * An empty draft is a valid empty catalog; an individual pool may not be empty.
     *
     * <p>Validation is deterministic for a given input list. Pools are checked in
     * input order for local errors; missing references are then checked in sorted
     * pool order and entry order; finally the reference graph is checked for cycles
     * and maximum path length in ascending root-id order.
     *
     * @param drafts candidate pools; list order does not affect the resulting hash
     * @return a catalog sorted by pool id with a deterministic content hash
     * @throws NullPointerException if {@code drafts} is null
     * @throws DataValidationException if any pool or reference violates the v1 contract
     */
    public static LootCatalog compile(List<LootPool> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        if (drafts.size() > MAX_POOLS) {
            throw invalid(DataValidationError.TOO_MANY_POOLS, "pools",
                    "pool count " + drafts.size() + " exceeds " + MAX_POOLS);
        }

        SortedMap<String, LootPool> pools = new TreeMap<>();
        long totalEntries = 0;
        for (int poolIndex = 0; poolIndex < drafts.size(); poolIndex++) {
            LootPool pool = drafts.get(poolIndex);
            String poolLocation = "pools[" + poolIndex + "]";
            if (pool == null) {
                throw invalid(DataValidationError.NULL_POOL, poolLocation, "pool must not be null");
            }
            String poolId = pool.id();
            requireNamespacedId(poolId, DataValidationError.INVALID_POOL_ID, poolLocation + ".id");
            if (pools.containsKey(poolId)) {
                throw invalid(DataValidationError.DUPLICATE_POOL, poolLocation + ".id", "duplicate pool " + poolId);
            }
            List<LootEntry> entries = pool.entries();
            if (entries.isEmpty()) {
                throw invalid(DataValidationError.EMPTY_POOL, poolId, "pool must have at least one entry");
            }
            if (entries.size() > MAX_ENTRIES_PER_POOL) {
                throw invalid(DataValidationError.TOO_MANY_ENTRIES, poolId,
                        "entry count " + entries.size() + " exceeds " + MAX_ENTRIES_PER_POOL);
            }
            totalEntries += entries.size();
            if (totalEntries > MAX_TOTAL_ENTRIES) {
                throw invalid(DataValidationError.TOO_MANY_TOTAL_ENTRIES, poolId,
                        "cumulative entry count " + totalEntries + " exceeds " + MAX_TOTAL_ENTRIES);
            }
            for (int entryIndex = 0; entryIndex < entries.size(); entryIndex++) {
                LootEntry entry = entries.get(entryIndex);
                String entryLocation = poolId + ".entries[" + entryIndex + "]";
                if (entry.weight() < MIN_WEIGHT || entry.weight() > MAX_WEIGHT) {
                    throw invalid(DataValidationError.INVALID_WEIGHT, entryLocation + ".weight",
                            "weight " + entry.weight() + " outside [" + MIN_WEIGHT + ", " + MAX_WEIGHT + "]");
                }
                if (entry instanceof LootEntry.ItemEntry item) {
                    requireNamespacedId(item.itemId(), DataValidationError.INVALID_ITEM_ID, entryLocation + ".itemId");
                } else {
                    LootEntry.PoolReference reference = (LootEntry.PoolReference) entry;
                    requireNamespacedId(reference.poolId(), DataValidationError.INVALID_REFERENCE_ID,
                            entryLocation + ".poolId");
                }
            }
            pools.put(poolId, pool);
        }
        validateReferences(pools);
        return new LootCatalog(pools);
    }

    private static void validateReferences(SortedMap<String, LootPool> pools) {
        for (LootPool pool : pools.values()) {
            List<LootEntry> entries = pool.entries();
            for (int entryIndex = 0; entryIndex < entries.size(); entryIndex++) {
                LootEntry entry = entries.get(entryIndex);
                if (entry instanceof LootEntry.PoolReference reference && !pools.containsKey(reference.poolId())) {
                    throw invalid(DataValidationError.MISSING_POOL_REFERENCE, pool.id() + ".entries[" + entryIndex + "]",
                            "unknown pool " + reference.poolId());
                }
            }
        }

        Set<String> visiting = new HashSet<>();
        Map<String, Integer> longestPathFrom = new HashMap<>();
        Deque<String> path = new ArrayDeque<>();
        for (String id : pools.keySet()) {
            visit(id, pools, visiting, longestPathFrom, path);
        }
    }

    /*
     * Returns the height of this node in the reference DAG. Heights are memoized,
     * but each incoming edge is still combined with the child height: sharing a
     * previously visited child must not hide a longer path to that child.
     */
    private static int visit(String id, SortedMap<String, LootPool> pools, Set<String> visiting,
            Map<String, Integer> longestPathFrom, Deque<String> path) {
        if (visiting.contains(id)) {
            String chain = String.join(" -> ", path) + " -> " + id;
            throw invalid(DataValidationError.CYCLIC_POOL_REFERENCE, id, "reference cycle " + chain);
        }
        Integer knownHeight = longestPathFrom.get(id);
        if (knownHeight != null) {
            return knownHeight;
        }

        visiting.add(id);
        path.addLast(id);
        int height = 0;
        for (LootEntry entry : pools.get(id).entries()) {
            if (entry instanceof LootEntry.PoolReference reference) {
                int childHeight = visit(reference.poolId(), pools, visiting, longestPathFrom, path);
                height = Math.max(height, childHeight + 1);
            }
        }
        path.removeLast();
        visiting.remove(id);
        longestPathFrom.put(id, height);
        if (height > MAX_NESTING_DEPTH) {
            throw invalid(DataValidationError.NESTING_TOO_DEEP, id,
                    "longest reference path from " + id + " has " + height + " edges; maximum is " + MAX_NESTING_DEPTH);
        }
        return height;
    }

    private static byte[] canonicalBytes(SortedMap<String, LootPool> pools) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(DOMAIN);
            out.writeInt(pools.size());
            for (LootPool pool : pools.values()) {
                writeString(out, pool.id());
                out.writeInt(pool.entries().size());
                for (LootEntry entry : pool.entries()) {
                    if (entry instanceof LootEntry.ItemEntry item) {
                        out.writeByte(1);
                        writeString(out, item.itemId());
                    } else {
                        out.writeByte(2);
                        writeString(out, ((LootEntry.PoolReference) entry).poolId());
                    }
                    out.writeInt(entry.weight());
                }
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("in-memory canonical encoding failed", e);
        }
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(encoded.length);
        out.write(encoded);
    }

    private static void requireNamespacedId(String value, DataValidationError error, String path) {
        if (value == null || value.length() > MAX_ID_LENGTH || !NAMESPACED_ID.matcher(value).matches()) {
            throw invalid(error, path, "expected lowercase namespaced id of at most " + MAX_ID_LENGTH + " characters, got " + value);
        }
    }

    private static DataValidationException invalid(DataValidationError error, String path, String detail) {
        return new DataValidationException(error, path, detail);
    }

    /** Unmodifiable view of pools sorted by namespaced id. */
    public SortedMap<String, LootPool> pools() {
        return pools;
    }

    /** Number of declared pools. */
    public int poolCount() {
        return pools.size();
    }

    /**
     * Looks up a declared pool.
     *
     * @throws NullPointerException if {@code id} is null
     */
    public Optional<LootPool> pool(String id) {
        return Optional.ofNullable(pools.get(Objects.requireNonNull(id, "id")));
    }

    /** Lower-case hexadecimal SHA-256 of the canonical {@code rims.loot-catalog.v1} bytes. */
    public String contentHash() {
        return contentHash;
    }
}
