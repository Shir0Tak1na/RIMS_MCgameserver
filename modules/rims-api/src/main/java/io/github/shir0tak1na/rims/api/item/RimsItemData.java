package io.github.shir0tak1na.rims.api.item;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Logical type identity and string attributes stored inside the vanilla custom-data component. */
public record RimsItemData(RimsItemId id, int schemaVersion, SortedMap<String, String> attributes) {
    public static final int CURRENT_SCHEMA = 1;
    public static final int MAX_ATTRIBUTES = 32;
    public static final int MAX_ATTRIBUTE_KEY_LENGTH = 64;
    public static final int MAX_ATTRIBUTE_VALUE_LENGTH = 256;
    private static final Pattern ATTRIBUTE_KEY = Pattern.compile("[a-z][a-z0-9_.-]*");

    public RimsItemData {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(attributes, "attributes");
        if (schemaVersion != CURRENT_SCHEMA) {
            throw new IllegalArgumentException("unsupported item schemaVersion: " + schemaVersion);
        }
        attributes = normalizeAttributes(attributes);
    }

    static SortedMap<String, String> normalizeAttributes(Map<String, String> raw) {
        if (raw.size() > MAX_ATTRIBUTES) throw new IllegalArgumentException("too many attributes");
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : raw.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (!validAttributeKey(key)) throw new IllegalArgumentException("invalid attribute key: " + key);
            if (value == null || value.length() > MAX_ATTRIBUTE_VALUE_LENGTH || !wellFormed(value)) {
                throw new IllegalArgumentException("invalid attribute value for " + key);
            }
            sorted.put(key, value);
        }
        return Collections.unmodifiableSortedMap(sorted);
    }

    public static boolean validAttributeKey(String key) {
        return key != null && key.length() <= MAX_ATTRIBUTE_KEY_LENGTH && ATTRIBUTE_KEY.matcher(key).matches();
    }

    public static boolean wellFormed(String value) {
        if (value == null) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (++i >= value.length() || !Character.isLowSurrogate(value.charAt(i))) return false;
            } else if (Character.isLowSurrogate(c)) {
                return false;
            }
        }
        return true;
    }
}
