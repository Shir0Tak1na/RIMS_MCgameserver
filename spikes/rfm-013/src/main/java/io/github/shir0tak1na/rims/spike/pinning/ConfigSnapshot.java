package io.github.shir0tak1na.rims.spike.pinning;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Immutable validated configuration snapshot with canonical SHA-256 identity. */
public final class ConfigSnapshot {
    public static final int MAX_ENTRIES = 1_024;
    public static final int MAX_KEY_LENGTH = 128;
    public static final int MAX_STRING_VALUE_LENGTH = 4_096;
    private static final Pattern KEY = Pattern.compile("[a-z][a-z0-9_.-]*");
    private static final byte[] DOMAIN = "rims.config-snapshot.v1".getBytes(StandardCharsets.US_ASCII);
    private final SortedMap<String, ConfigValue> values;
    private final String contentHash;

    private ConfigSnapshot(SortedMap<String, ConfigValue> validated, byte[] canonicalBytes) {
        this.values = Collections.unmodifiableSortedMap(validated);
        this.contentHash = Hashes.sha256Hex(canonicalBytes);
    }

    public static ConfigSnapshot compile(Map<String, ConfigValue> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        if (drafts.size() > MAX_ENTRIES) {
            throw invalid("TOO_MANY_CONFIG_ENTRIES", "config", "count " + drafts.size() + " exceeds " + MAX_ENTRIES);
        }
        SortedMap<String, ConfigValue> values = new TreeMap<>();
        for (Map.Entry<String, ConfigValue> draft : drafts.entrySet()) {
            String key = draft.getKey();
            ConfigValue value = draft.getValue();
            if (key == null || key.length() > MAX_KEY_LENGTH || !KEY.matcher(key).matches()) {
                throw invalid("INVALID_CONFIG_KEY", "config", "invalid key " + key);
            }
            if (value == null) {
                throw invalid("NULL_CONFIG_VALUE", "config." + key, "value must not be null");
            }
            if (value instanceof ConfigValue.StringValue text && text.value().length() > MAX_STRING_VALUE_LENGTH) {
                throw invalid("CONFIG_STRING_TOO_LONG", "config." + key, "length " + text.value().length() + " exceeds " + MAX_STRING_VALUE_LENGTH);
            }
            values.put(key, value);
        }
        return new ConfigSnapshot(values, canonicalBytes(values));
    }

    private static byte[] canonicalBytes(SortedMap<String, ConfigValue> values) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            writeBytes(out, DOMAIN);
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
                    throw new IllegalArgumentException("unsupported ConfigValue type: " + value.getClass());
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

    private static CatalogValidationException invalid(String code, String path, String detail) {
        return new CatalogValidationException(code, path, detail);
    }

    public SortedMap<String, ConfigValue> values() {
        return values;
    }

    public ConfigValue value(String key) {
        return values.get(key);
    }

    public int size() {
        return values.size();
    }

    public String contentHash() {
        return contentHash;
    }
}
