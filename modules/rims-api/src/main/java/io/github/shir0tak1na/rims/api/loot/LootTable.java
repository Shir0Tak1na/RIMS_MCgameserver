package io.github.shir0tak1na.rims.api.loot;

import io.github.shir0tak1na.rims.api.runtime.DataValidationError;
import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Validated loot table v2: the frozen {@link LootCatalog} graph plus one stack-size range per entry.
 *
 * <p>The catalog remains the sole structural contract (pools, ordered weighted entries, reference
 * graph); this value object adds the second axis the schema-v2 authoring format introduced, namely
 * how many items one draw of an entry yields. Counts are aligned one-to-one with the entries of their
 * pool: {@code counts(poolId).get(i)} belongs to {@code catalog().pools().get(poolId).entries().get(i)}.
 * Pools missing from the caller's map are padded with {@code [1, 1]}, so an authoring format that
 * predates stack sizes publishes without special cases.
 *
 * <p>Identity is canonical and order-independent: the {@code rims.loot-table.v2} domain string, the
 * catalog content hash and the counts sorted by pool id are SHA-256 hashed. Two tables with the same
 * catalog and the same per-pool counts therefore always share one hash, whatever order the caller's
 * map happened to have.
 */
public final class LootTable {
    /** Domain separation string of the canonical v2 loot-table encoding. */
    public static final String DOMAIN = "rims.loot-table.v2";
    private static final byte[] DOMAIN_BYTES = DOMAIN.getBytes(StandardCharsets.US_ASCII);

    private final LootCatalog catalog;
    private final SortedMap<String, List<CountRange>> counts;
    private final String contentHash;

    private LootTable(LootCatalog catalog, SortedMap<String, List<CountRange>> counts) {
        this.catalog = catalog;
        this.counts = counts;
        this.contentHash = sha256Hex(canonicalBytes(catalog, counts));
    }

    /**
     * Validates the counts of a compiled catalog and returns the immutable table.
     *
     * <p>Every key must name a declared pool and every range list must have exactly as many elements as
     * that pool has entries. Pools without an entry in {@code countsByPool} are padded with {@code [1, 1]}.
     * Rejections surface as {@link DataValidationException}; an unknown key is reported as
     * {@link DataValidationError#MISSING_POOL_REFERENCE} and a misaligned count list as
     * {@link DataValidationError#TOO_MANY_ENTRIES}, both with the logical path {@code counts[<pool id>]}.
     *
     * @param catalog already validated catalog with the pools this table describes
     * @param countsByPool stack-size ranges per pool id; may omit pools, which default to {@code [1, 1]}
     * @return an immutable table with a deterministic content hash
     * @throws NullPointerException if any argument, map key, value list or range is null
     * @throws DataValidationException if a key is unknown or a list does not match its pool
     */
    public static LootTable compile(LootCatalog catalog, Map<String, List<CountRange>> countsByPool) {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(countsByPool, "countsByPool");
        SortedMap<String, List<CountRange>> supplied = new TreeMap<>();
        for (Map.Entry<String, List<CountRange>> member : countsByPool.entrySet()) {
            String poolId = Objects.requireNonNull(member.getKey(), "counts pool id");
            List<CountRange> ranges = Objects.requireNonNull(member.getValue(), "counts of " + poolId);
            List<CountRange> copy = new ArrayList<>(ranges.size());
            for (int index = 0; index < ranges.size(); index++) {
                copy.add(Objects.requireNonNull(ranges.get(index), "counts[" + poolId + "][" + index + "]"));
            }
            supplied.put(poolId, List.copyOf(copy));
        }
        for (String poolId : supplied.keySet()) {
            if (!catalog.pools().containsKey(poolId)) {
                throw new DataValidationException(DataValidationError.MISSING_POOL_REFERENCE,
                        "counts[" + poolId + "]",
                        "counts name pool " + poolId + " which the catalog does not declare");
            }
        }
        SortedMap<String, List<CountRange>> counts = new TreeMap<>();
        for (Map.Entry<String, List<CountRange>> member : supplied.entrySet()) {
            String poolId = member.getKey();
            int entryCount = catalog.pools().get(poolId).entries().size();
            if (member.getValue().size() != entryCount) {
                throw new DataValidationException(DataValidationError.TOO_MANY_ENTRIES,
                        "counts[" + poolId + "]",
                        "count list has " + member.getValue().size() + " range(s) but pool " + poolId
                                + " declares " + entryCount + " entry(ies); counts must align one-to-one with entries");
            }
            counts.put(poolId, member.getValue());
        }
        for (Map.Entry<String, LootPool> pool : catalog.pools().entrySet()) {
            if (!counts.containsKey(pool.getKey())) {
                List<CountRange> padded = new ArrayList<>(pool.getValue().entries().size());
                for (int index = 0; index < pool.getValue().entries().size(); index++) padded.add(CountRange.exact(1));
                counts.put(pool.getKey(), List.copyOf(padded));
            }
        }
        return new LootTable(catalog, Collections.unmodifiableSortedMap(counts));
    }

    /** The validated catalog this table adds stack sizes to. */
    public LootCatalog catalog() {
        return catalog;
    }

    /**
     * Count ranges of one pool, aligned with its entries in entry order.
     *
     * @param poolId declared pool id
     * @return immutable list of ranges, or an empty list when the pool is not part of this table
     * @throws NullPointerException if {@code poolId} is null
     */
    public List<CountRange> counts(String poolId) {
        Objects.requireNonNull(poolId, "poolId");
        List<CountRange> ranges = counts.get(poolId);
        return ranges == null ? List.of() : ranges;
    }

    /** Number of pools described by this table. */
    public int poolCount() {
        return counts.size();
    }

    /** Lower-case hexadecimal SHA-256 of the canonical {@code rims.loot-table.v2} bytes. */
    public String contentHash() {
        return contentHash;
    }

    private static byte[] canonicalBytes(LootCatalog catalog, SortedMap<String, List<CountRange>> counts) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(DOMAIN_BYTES);
            writeString(out, catalog.contentHash());
            out.writeInt(counts.size());
            for (Map.Entry<String, List<CountRange>> member : counts.entrySet()) {
                writeString(out, member.getKey());
                out.writeInt(member.getValue().size());
                for (CountRange range : member.getValue()) {
                    out.writeInt(range.min());
                    out.writeInt(range.max());
                }
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException error) {
            throw new IllegalStateException("in-memory canonical encoding failed", error);
        }
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(encoded.length);
        out.write(encoded);
    }

    private static String sha256Hex(byte[] input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime", error);
        }
    }
}
