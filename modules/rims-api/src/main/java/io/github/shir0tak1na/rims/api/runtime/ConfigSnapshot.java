package io.github.shir0tak1na.rims.api.runtime;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Immutable, validated configuration snapshot with a canonical SHA-256 identity.
 *
 * <p>The canonical encoding and limits are frozen by runtime data contracts v1;
 * see {@code docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md}. A snapshot is
 * deeply immutable, safe to read from multiple threads, and never observes later
 * changes to the draft passed to {@link #compile(Map)}.
 */
public final class ConfigSnapshot {
    /** Maximum number of top-level configuration entries, inclusive. */
    public static final int MAX_ENTRIES = 1_024;
    /** Maximum configuration key length in UTF-16 code units, inclusive. Keys are ASCII. */
    public static final int MAX_KEY_LENGTH = 128;
    /** Maximum string value length in UTF-16 code units, inclusive. */
    public static final int MAX_STRING_VALUE_LENGTH = 4_096;

    private static final Pattern KEY = Pattern.compile("[a-z][a-z0-9_.-]*");
    private static final byte[] DOMAIN = "rims.config-snapshot.v1".getBytes(StandardCharsets.US_ASCII);

    private final SortedMap<String, ConfigValue> values;
    private final String contentHash;

    private ConfigSnapshot(SortedMap<String, ConfigValue> validated) {
        this.values = Collections.unmodifiableSortedMap(validated);
        this.contentHash = Hashes.sha256Hex(canonicalBytes(validated));
    }

    /**
     * Validates a complete draft and returns a normalized immutable snapshot.
     *
     * @param drafts scalar entries; iteration order is irrelevant, keys must be unique
     * @return a snapshot sorted by key with a deterministic content hash
     * @throws NullPointerException if {@code drafts} is null
     * @throws DataValidationException if any entry violates the v1 schema
     */
    public static ConfigSnapshot compile(Map<String, ConfigValue> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        if (drafts.size() > MAX_ENTRIES) {
            throw invalid(DataValidationError.TOO_MANY_CONFIG_ENTRIES, "config",
                    "entry count " + drafts.size() + " exceeds " + MAX_ENTRIES);
        }

        SortedMap<String, ConfigValue> values = new TreeMap<>();
        for (Map.Entry<String, ConfigValue> draft : drafts.entrySet()) {
            String key = draft.getKey();
            if (key == null || key.length() > MAX_KEY_LENGTH || !KEY.matcher(key).matches()) {
                throw invalid(DataValidationError.INVALID_CONFIG_KEY, "config", "invalid key " + printableKey(key));
            }
            ConfigValue value = draft.getValue();
            String path = "config." + key;
            if (value == null) {
                throw invalid(DataValidationError.NULL_CONFIG_VALUE, path, "value must not be null");
            }
            if (value instanceof ConfigValue.StringValue text) {
                if (!TextChecks.isWellFormed(text.value())) {
                    throw invalid(DataValidationError.INVALID_CONFIG_STRING, path,
                            "string contains an unpaired UTF-16 surrogate");
                }
                if (text.value().length() > MAX_STRING_VALUE_LENGTH) {
                    throw invalid(DataValidationError.CONFIG_STRING_TOO_LONG, path,
                            "length " + text.value().length() + " exceeds " + MAX_STRING_VALUE_LENGTH);
                }
            }
            values.put(key, value);
        }
        return new ConfigSnapshot(values);
    }

    private static String printableKey(String key) {
        return key == null ? "<null>" : "'" + key + "'";
    }

    private static byte[] canonicalBytes(SortedMap<String, ConfigValue> values) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(DOMAIN);
            out.writeInt(values.size());
            for (Map.Entry<String, ConfigValue> entry : values.entrySet()) {
                writeString(out, entry.getKey());
                ConfigValue value = entry.getValue();
                if (value instanceof ConfigValue.IntValue number) {
                    out.writeByte(1);
                    out.writeLong(number.value());
                } else if (value instanceof ConfigValue.BoolValue flag) {
                    out.writeByte(2);
                    out.writeBoolean(flag.value());
                } else if (value instanceof ConfigValue.StringValue text) {
                    out.writeByte(3);
                    writeString(out, text.value());
                } else {
                    throw new IllegalStateException("unknown ConfigValue subtype: " + value.getClass().getName());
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

    private static DataValidationException invalid(DataValidationError error, String path, String detail) {
        return new DataValidationException(error, path, detail);
    }

    /** Unmodifiable view of entries in ascending key order. */
    public SortedMap<String, ConfigValue> values() {
        return values;
    }

    /**
     * Looks up one key without conflating absence with a stored null (nulls are invalid).
     *
     * @throws NullPointerException if {@code key} is null
     */
    public Optional<ConfigValue> value(String key) {
        return Optional.ofNullable(values.get(Objects.requireNonNull(key, "key")));
    }

    /** Number of configured entries. */
    public int size() {
        return values.size();
    }

    /** Lower-case hexadecimal SHA-256 of the canonical {@code rims.config-snapshot.v1} bytes. */
    public String contentHash() {
        return contentHash;
    }
}
