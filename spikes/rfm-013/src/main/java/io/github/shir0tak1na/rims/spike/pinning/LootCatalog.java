package io.github.shir0tak1na.rims.spike.pinning;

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
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Validated immutable loot catalog with canonical, domain-separated SHA-256 identity. */
public final class LootCatalog {
    public static final int MIN_WEIGHT = 1;
    public static final int MAX_WEIGHT = 1_000_000;
    public static final int MAX_POOLS = 1_024;
    public static final int MAX_ENTRIES_PER_POOL = 1_024;
    public static final int MAX_TOTAL_ENTRIES = 10_000;
    public static final int MAX_NESTING_DEPTH = 64;
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final byte[] DOMAIN = "rims.loot-catalog.v1".getBytes(StandardCharsets.US_ASCII);

    private final SortedMap<String, LootPool> pools;
    private final String contentHash;

    private LootCatalog(SortedMap<String, LootPool> validatedPools, byte[] canonicalBytes) {
        this.pools = Collections.unmodifiableSortedMap(validatedPools);
        this.contentHash = Hashes.sha256Hex(canonicalBytes);
    }

    /** Validates a complete draft and pins only its immutable normalized form. */
    public static LootCatalog compile(List<LootPool> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        if (drafts.size() > MAX_POOLS) {
            throw invalid("TOO_MANY_POOLS", "pools", "count " + drafts.size() + " exceeds " + MAX_POOLS);
        }
        SortedMap<String, LootPool> pools = new TreeMap<>();
        long totalEntries = 0;
        for (int poolIndex = 0; poolIndex < drafts.size(); poolIndex++) {
            LootPool pool = drafts.get(poolIndex);
            String poolLocation = "pools[" + poolIndex + "]";
            if (pool == null) {
                throw invalid("NULL_POOL", poolLocation, "pool must not be null");
            }
            String poolId = pool.id();
            requireNamespacedId(poolId, "INVALID_POOL_ID", poolLocation + ".id");
            if (pools.containsKey(poolId)) {
                throw invalid("DUPLICATE_POOL", poolLocation + ".id", "duplicate pool " + poolId);
            }
            List<LootEntry> entries = pool.entries();
            if (entries.isEmpty()) {
                throw invalid("EMPTY_POOL", poolId, "pool must have at least one entry");
            }
            if (entries.size() > MAX_ENTRIES_PER_POOL) {
                throw invalid("TOO_MANY_ENTRIES", poolId, "entries " + entries.size() + " exceeds " + MAX_ENTRIES_PER_POOL);
            }
            totalEntries += entries.size();
            if (totalEntries > MAX_TOTAL_ENTRIES) {
                throw invalid("TOO_MANY_TOTAL_ENTRIES", poolId, "total entries exceed " + MAX_TOTAL_ENTRIES);
            }
            long weightSum = 0;
            for (int entryIndex = 0; entryIndex < entries.size(); entryIndex++) {
                LootEntry entry = entries.get(entryIndex);
                String entryLocation = poolId + ".entries[" + entryIndex + "]";
                if (entry == null) {
                    throw invalid("NULL_ENTRY", entryLocation, "entry must not be null");
                }
                if (entry.weight() < MIN_WEIGHT || entry.weight() > MAX_WEIGHT) {
                    throw invalid("INVALID_WEIGHT", entryLocation + ".weight", "weight " + entry.weight() + " outside [" + MIN_WEIGHT + ", " + MAX_WEIGHT + "]");
                }
                weightSum = Math.addExact(weightSum, entry.weight());
                if (entry instanceof LootEntry.ItemEntry item) {
                    requireNamespacedId(item.itemId(), "INVALID_ITEM_ID", entryLocation + ".itemId");
                } else if (entry instanceof LootEntry.PoolReference reference) {
                    requireNamespacedId(reference.poolId(), "INVALID_REFERENCE_ID", entryLocation + ".poolId");
                } else {
                    throw invalid("UNKNOWN_ENTRY", entryLocation, "unsupported entry type");
                }
            }
            if (weightSum <= 0) {
                throw invalid("ZERO_TOTAL_WEIGHT", poolId, "pool total weight must be positive");
            }
            pools.put(poolId, new LootPool(poolId, entries));
        }
        validateReferences(pools);
        return new LootCatalog(pools, canonicalBytes(pools));
    }

    private static void validateReferences(SortedMap<String, LootPool> pools) {
        for (LootPool pool : pools.values()) {
            for (int i = 0; i < pool.entries().size(); i++) {
                LootEntry entry = pool.entries().get(i);
                if (entry instanceof LootEntry.PoolReference reference && !pools.containsKey(reference.poolId())) {
                    throw invalid("MISSING_POOL_REFERENCE", pool.id() + ".entries[" + i + "]", "unknown pool " + reference.poolId());
                }
            }
        }
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();
        Deque<String> path = new ArrayDeque<>();
        for (String id : pools.keySet()) {
            visit(id, 0, pools, visiting, visited, path);
        }
    }

    private static void visit(String id, int depth, SortedMap<String, LootPool> pools, Set<String> visiting, Set<String> visited, Deque<String> path) {
        if (visiting.contains(id)) {
            String cycle = String.join(" -> ", path) + " -> " + id;
            throw invalid("CYCLIC_POOL_REFERENCE", id, cycle);
        }
        if (visited.contains(id)) {
            return;
        }
        if (depth > MAX_NESTING_DEPTH) {
            throw invalid("NESTING_TOO_DEEP", id, "depth " + depth + " exceeds " + MAX_NESTING_DEPTH);
        }
        visiting.add(id);
        path.addLast(id);
        for (LootEntry entry : pools.get(id).entries()) {
            if (entry instanceof LootEntry.PoolReference reference) {
                visit(reference.poolId(), depth + 1, pools, visiting, visited, path);
            }
        }
        path.removeLast();
        visiting.remove(id);
        visited.add(id);
    }

    private static byte[] canonicalBytes(SortedMap<String, LootPool> pools) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            writeBytes(out, DOMAIN);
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
        writeBytes(out, value.getBytes(StandardCharsets.UTF_8));
    }

    private static void writeBytes(DataOutputStream out, byte[] value) throws IOException {
        out.writeInt(value.length);
        out.write(value);
    }

    private static void requireNamespacedId(String value, String code, String path) {
        if (value == null || value.length() > 256 || !NAMESPACED_ID.matcher(value).matches()) {
            throw invalid(code, path, "expected lowercase namespaced id, got " + value);
        }
    }

    private static CatalogValidationException invalid(String code, String path, String detail) {
        return new CatalogValidationException(code, path, detail);
    }

    /** Sorted immutable pools keyed by namespaced id. */
    public SortedMap<String, LootPool> pools() {
        return pools;
    }

    public int poolCount() {
        return pools.size();
    }

    public LootPool pool(String id) {
        return pools.get(id);
    }

    public String contentHash() {
        return contentHash;
    }
}
