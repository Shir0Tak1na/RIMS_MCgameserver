package io.github.shir0tak1na.rims.api.loot;

import io.github.shir0tak1na.rims.api.runtime.DataValidationError;
import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/**
 * Validated loot table v2: the frozen {@link LootCatalog} graph plus one stack-size range and one
 * optional modifier list per entry.
 *
 * <p>The catalog remains the sole structural contract (pools, ordered weighted entries, reference
 * graph); this value object adds the two draw-time axes the schema-v2 authoring format introduced: how
 * many items one draw of an entry yields, and which {@link LootModifier}s are applied to the resulting
 * stack. Both are aligned one-to-one with the entries of their pool: {@code counts(poolId).get(i)} and
 * {@code modifiers(poolId).get(i)} belong to
 * {@code catalog().pools().get(poolId).entries().get(i)}. Pools missing from the caller's map are padded
 * with {@code [1, 1]} and an empty modifier list, so an authoring format that predates either axis
 * publishes without special cases.
 *
 * <p>Identity is canonical and order-independent: the {@code rims.loot-table.v3} domain string, the
 * catalog content hash, the counts sorted by pool id and the modifiers of those pools in the same order
 * are SHA-256 hashed. Two tables with the same catalog, the same per-pool counts and the same per-entry
 * modifiers therefore always share one hash, whatever order the caller's map happened to have. A
 * modifier list is sensitive input: changing, adding or removing one changes the hash.
 */
public final class LootTable {
    /** Domain separation string of the canonical v2 loot-table encoding. */
    public static final String DOMAIN = "rims.loot-table.v3";
    private static final byte[] DOMAIN_BYTES = DOMAIN.getBytes(StandardCharsets.US_ASCII);

    private final LootCatalog catalog;
    private final SortedMap<String, List<CountRange>> counts;
    private final SortedMap<String, List<List<LootModifier>>> modifiers;
    private final String contentHash;

    private LootTable(LootCatalog catalog, SortedMap<String, List<CountRange>> counts,
            SortedMap<String, List<List<LootModifier>>> modifiers) {
        this.catalog = catalog;
        this.counts = counts;
        this.modifiers = modifiers;
        this.contentHash = sha256Hex(canonicalBytes(catalog, counts, modifiers));
    }

    /**
     * Validates the counts of a compiled catalog and returns the immutable table without modifiers.
     *
     * <p>Equivalent to {@code compile(catalog, countsByPool, Map.of())}. See
     * {@link #compile(LootCatalog, Map, Map)} for the validation rules.
     *
     * @param catalog already validated catalog with the pools this table describes
     * @param countsByPool stack-size ranges per pool id; may omit pools, which default to {@code [1, 1]}
     * @return an immutable table with a deterministic content hash
     * @throws NullPointerException if any argument, map key, value list or range is null
     * @throws DataValidationException if a key is unknown or a list does not match its pool
     */
    public static LootTable compile(LootCatalog catalog, Map<String, List<CountRange>> countsByPool) {
        return compile(catalog, countsByPool, Map.of());
    }

    /**
     * Validates the counts and the modifier lists of a compiled catalog and returns the immutable table.
     *
     * <p>Every key of either map must name a declared pool and every list must have exactly as many
     * elements as that pool has entries. Pools without an entry are padded with {@code [1, 1]} counts and
     * empty modifier lists. Rejections surface as {@link DataValidationException}; an unknown key is
     * reported as {@link DataValidationError#MISSING_POOL_REFERENCE} and a misaligned list as
     * {@link DataValidationError#TOO_MANY_ENTRIES}, both with the logical path {@code counts[<pool id>]}
     * or {@code modifiers[<pool id>]}.
     *
     * @param catalog already validated catalog with the pools this table describes
     * @param countsByPool stack-size ranges per pool id; may omit pools, which default to {@code [1, 1]}
     * @param modifiersByPool per-entry modifier lists per pool id; may omit pools, which default to empty
     * @return an immutable table with a deterministic content hash
     * @throws NullPointerException if any argument, map key, value list, range or modifier is null
     * @throws DataValidationException if a key is unknown or a list does not match its pool
     */
    public static LootTable compile(LootCatalog catalog, Map<String, List<CountRange>> countsByPool,
            Map<String, List<List<LootModifier>>> modifiersByPool) {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(countsByPool, "countsByPool");
        Objects.requireNonNull(modifiersByPool, "modifiersByPool");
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
        SortedMap<String, List<List<LootModifier>>> modifiers = new TreeMap<>();
        for (Map.Entry<String, List<List<LootModifier>>> member : modifiersByPool.entrySet()) {
            String poolId = Objects.requireNonNull(member.getKey(), "modifiers pool id");
            List<List<LootModifier>> perEntry = Objects.requireNonNull(member.getValue(), "modifiers of " + poolId);
            if (!catalog.pools().containsKey(poolId)) {
                throw new DataValidationException(DataValidationError.MISSING_POOL_REFERENCE,
                        "modifiers[" + poolId + "]",
                        "modifiers name pool " + poolId + " which the catalog does not declare");
            }
            int entryCount = catalog.pools().get(poolId).entries().size();
            if (perEntry.size() != entryCount) {
                throw new DataValidationException(DataValidationError.TOO_MANY_ENTRIES,
                        "modifiers[" + poolId + "]",
                        "modifier list has " + perEntry.size() + " element(s) but pool " + poolId
                                + " declares " + entryCount + " entry(ies); modifiers must align one-to-one with entries");
            }
            List<List<LootModifier>> copy = new ArrayList<>(perEntry.size());
            for (int index = 0; index < perEntry.size(); index++) {
                List<LootModifier> declared = Objects.requireNonNull(perEntry.get(index),
                        "modifiers[" + poolId + "][" + index + "]");
                for (int modifierIndex = 0; modifierIndex < declared.size(); modifierIndex++) {
                    Objects.requireNonNull(declared.get(modifierIndex),
                            "modifiers[" + poolId + "][" + index + "][" + modifierIndex + "]");
                }
                copy.add(List.copyOf(declared));
            }
            modifiers.put(poolId, List.copyOf(copy));
        }
        for (Map.Entry<String, LootPool> pool : catalog.pools().entrySet()) {
            if (!modifiers.containsKey(pool.getKey())) {
                List<List<LootModifier>> padded = new ArrayList<>(pool.getValue().entries().size());
                for (int index = 0; index < pool.getValue().entries().size(); index++) padded.add(List.of());
                modifiers.put(pool.getKey(), List.copyOf(padded));
            }
        }
        return new LootTable(catalog, Collections.unmodifiableSortedMap(counts),
                Collections.unmodifiableSortedMap(modifiers));
    }

    /** The validated catalog this table adds stack sizes and modifiers to. */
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

    /**
     * Per-entry modifier lists of one pool, aligned with its entries in entry order.
     *
     * <p>Each inner list is immutable and in declaration order; an entry without modifiers has an empty
     * list, never null.
     *
     * @param poolId declared pool id
     * @return immutable lists, or an empty list when the pool is not part of this table
     * @throws NullPointerException if {@code poolId} is null
     */
    public List<List<LootModifier>> modifiers(String poolId) {
        Objects.requireNonNull(poolId, "poolId");
        List<List<LootModifier>> perEntry = modifiers.get(poolId);
        return perEntry == null ? List.of() : perEntry;
    }

    /**
     * Draws one weighted entry from {@code rootPoolId}, descending through pool references until an item
     * entry is hit.
     *
     * <p>Each level makes one uniform roll over the cumulative weights of the current pool, so an entry
     * with weight {@code w} is selected with probability {@code w / total}. A pool reference is followed
     * as written and never re-weighted: the reference chooses the next pool, and that pool's own weights
     * choose again. A hit item entry yields a stack size drawn uniformly from its {@link CountRange} on
     * the closed interval {@code [min, max]}; an exact range consumes no randomness. Termination is
     * guaranteed by {@link LootCatalog}, which rejects cycles and bounds every reference path.
     *
     * <p>{@code random} is the only source of randomness, so two generators with the same seed always
     * yield the same draw sequence. The draw itself never applies a modifier: it reports the modifier
     * list of the hit entry, and turning that list into components belongs to the Minecraft-facing
     * service layer, which may consume the same generator.
     *
     * @param random source of randomness; never replaced by a fresh generator inside this table
     * @param rootPoolId declared pool the draw starts from
     * @return the hit item, its stack size, its modifiers and the root-to-hit pool id chain
     * @throws NullPointerException if {@code random} or {@code rootPoolId} is null
     * @throws IllegalArgumentException if {@code rootPoolId} is not a declared pool
     */
    public DrawResult draw(RandomGenerator random, String rootPoolId) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(rootPoolId, "rootPoolId");
        if (!catalog.pools().containsKey(rootPoolId)) {
            throw new IllegalArgumentException("unknown loot pool " + rootPoolId);
        }
        List<String> path = new ArrayList<>();
        String poolId = rootPoolId;
        while (true) {
            // Unreachable through a compiled catalog; the guard only stops a broken invariant from spinning.
            if (path.size() > LootCatalog.MAX_NESTING_DEPTH) {
                throw new IllegalStateException("loot pool references from " + rootPoolId
                        + " exceed " + LootCatalog.MAX_NESTING_DEPTH + " edges");
            }
            path.add(poolId);
            List<LootEntry> entries = catalog.pools().get(poolId).entries();
            long total = 0L;
            for (LootEntry entry : entries) total += entry.weight();
            long roll = random.nextLong(total);
            int index = 0;
            while (index < entries.size() - 1) {
                roll -= entries.get(index).weight();
                if (roll < 0L) break;
                index++;
            }
            LootEntry hit = entries.get(index);
            if (hit instanceof LootEntry.ItemEntry item) {
                CountRange range = counts(poolId).get(index);
                int count = range.isExact() ? range.min()
                        : random.nextInt(range.max() - range.min() + 1) + range.min();
                return new DrawResult(item.itemId(), count, path, modifiers(poolId).get(index));
            }
            poolId = ((LootEntry.PoolReference) hit).poolId();
        }
    }

    /**
     * Pool ids that no declared pool references, in ascending id order.
     *
     * <p>These are the pools a draw can start from: nothing in the table points at them. A table without
     * any pool reference has all of its pools as roots; a table that references pools excludes every
     * referenced one, however many references point at it.
     *
     * @return immutable ascending list of unreferenced pool ids
     */
    public List<String> roots() {
        Set<String> referenced = new HashSet<>();
        for (LootPool pool : catalog.pools().values()) {
            for (LootEntry entry : pool.entries()) {
                if (entry instanceof LootEntry.PoolReference reference) referenced.add(reference.poolId());
            }
        }
        List<String> roots = new ArrayList<>();
        for (String poolId : catalog.pools().keySet()) {
            if (!referenced.contains(poolId)) roots.add(poolId);
        }
        return List.copyOf(roots);
    }

    /**
     * One weighted draw: the item that was hit, how many of it, its modifiers and the pool chain that
     * produced it.
     *
     * @param itemId lowercase namespaced id of the drawn item
     * @param count stack size drawn from the hit entry's count range
     * @param path pool ids from the start pool to the pool that declared the hit item, in order
     * @param modifiers modifiers of the hit entry, in declaration order
     */
    public record DrawResult(String itemId, int count, List<String> path, List<LootModifier> modifiers) {
        public DrawResult {
            Objects.requireNonNull(itemId, "itemId");
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(modifiers, "modifiers");
            if (path.isEmpty()) throw new IllegalArgumentException("path must name at least the start pool");
            if (count < CountRange.MIN_COUNT || count > CountRange.MAX_COUNT) {
                throw new IllegalArgumentException("count " + count + " outside [" + CountRange.MIN_COUNT
                        + ", " + CountRange.MAX_COUNT + "]");
            }
            path = List.copyOf(path);
            modifiers = List.copyOf(modifiers);
        }

        /** A draw of an entry that declares no modifiers. */
        public DrawResult(String itemId, int count, List<String> path) {
            this(itemId, count, path, List.of());
        }
    }

    /** Number of pools described by this table. */
    public int poolCount() {
        return counts.size();
    }

    /** Lower-case hexadecimal SHA-256 of the canonical {@code rims.loot-table.v3} bytes. */
    public String contentHash() {
        return contentHash;
    }

    private static byte[] canonicalBytes(LootCatalog catalog, SortedMap<String, List<CountRange>> counts,
            SortedMap<String, List<List<LootModifier>>> modifiers) {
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
            out.writeInt(modifiers.size());
            for (Map.Entry<String, List<List<LootModifier>>> member : modifiers.entrySet()) {
                writeString(out, member.getKey());
                out.writeInt(member.getValue().size());
                for (List<LootModifier> perEntry : member.getValue()) {
                    out.writeInt(perEntry.size());
                    for (LootModifier modifier : perEntry) writeModifier(out, modifier);
                }
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException error) {
            throw new IllegalStateException("in-memory canonical encoding failed", error);
        }
    }

    /* One type byte per modifier keeps the encoding unambiguous and independent of record field order. */
    private static void writeModifier(DataOutputStream out, LootModifier modifier) throws IOException {
        if (modifier instanceof LootModifier.EnchantRandomly enchantRandomly) {
            out.writeByte(1);
            writeString(out, enchantRandomly.group());
            out.writeInt(enchantRandomly.minLevel());
            out.writeInt(enchantRandomly.maxLevel());
        } else if (modifier instanceof LootModifier.SetEnchantments setEnchantments) {
            out.writeByte(2);
            out.writeInt(setEnchantments.enchantments().size());
            for (Map.Entry<String, Integer> member : setEnchantments.enchantments().entrySet()) {
                writeString(out, member.getKey());
                out.writeInt(member.getValue());
            }
        } else if (modifier instanceof LootModifier.EnchantCurse enchantCurse) {
            out.writeByte(5);
            writeString(out, enchantCurse.group());
            out.writeInt(enchantCurse.minLevel());
            out.writeInt(enchantCurse.maxLevel());
            out.writeLong(Double.doubleToLongBits(enchantCurse.chance()));
        } else if (modifier instanceof LootModifier.SetDamage setDamage) {
            out.writeByte(3);
            out.writeLong(Double.doubleToLongBits(setDamage.min()));
            out.writeLong(Double.doubleToLongBits(setDamage.max()));
        } else {
            LootModifier.SetComponents setComponents = (LootModifier.SetComponents) modifier;
            out.writeByte(4);
            out.writeInt(setComponents.lore().size());
            for (String line : setComponents.lore()) writeString(out, line);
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