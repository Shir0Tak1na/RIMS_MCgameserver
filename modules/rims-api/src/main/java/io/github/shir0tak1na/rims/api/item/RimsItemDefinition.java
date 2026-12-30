package io.github.shir0tak1na.rims.api.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Immutable, syntactically validated item definition shared by authoring and runtime.
 * Registry compilation additionally resolves the vanilla carrier, its real default stack limit and
 * supported behaviors. An absent {@code maxStackSize} means the carrier default, never an increase.
 */
public record RimsItemDefinition(
        RimsItemId id,
        String carrier,
        int schemaVersion,
        String displayName,
        List<String> lore,
        Optional<String> itemModel,
        OptionalInt maxStackSize,
        String behavior,
        SortedSet<String> allowedAttributes,
        SortedMap<String, String> defaultAttributes) {
    public static final String BEHAVIOR_NONE = "none";
    public static final int MAX_DISPLAY_NAME_LENGTH = 128;
    public static final int MAX_LORE_LINES = 24;
    public static final int MAX_LORE_LINE_LENGTH = 256;
    public static final int MAX_LORE_TOTAL_LENGTH = 4096;
    public static final int ABSOLUTE_MAX_STACK_SIZE = 99;
    private static final Pattern BEHAVIOR = Pattern.compile("[a-z][a-z0-9_.-]*");
    private static final Pattern MODEL_NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern MODEL_PATH = Pattern.compile("[a-z0-9_./-]+");

    public RimsItemDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(carrier, "carrier");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(itemModel, "itemModel");
        Objects.requireNonNull(maxStackSize, "maxStackSize");
        Objects.requireNonNull(behavior, "behavior");
        Objects.requireNonNull(allowedAttributes, "allowedAttributes");
        Objects.requireNonNull(defaultAttributes, "defaultAttributes");
        if (schemaVersion != RimsItemData.CURRENT_SCHEMA) {
            throw new IllegalArgumentException("unsupported item schemaVersion: " + schemaVersion);
        }
        Optional<RimsItemId> carrierId = RimsItemId.parse(carrier);
        if (carrierId.isEmpty() || !"minecraft".equals(carrierId.get().namespace())
                || "air".equals(carrierId.get().path())) {
            throw new IllegalArgumentException("carrier must be a non-air vanilla minecraft item id: " + carrier);
        }
        checkPlainText(displayName, MAX_DISPLAY_NAME_LENGTH, "displayName");
        if (!RimsItemData.wellFormed(displayName)) throw new IllegalArgumentException("malformed displayName");
        if (lore.size() > MAX_LORE_LINES) throw new IllegalArgumentException("too many lore lines");
        int totalLore = 0;
        List<String> loreCopy = new ArrayList<>(lore.size());
        for (String line : lore) {
            if (line == null || !RimsItemData.wellFormed(line)) throw new IllegalArgumentException("malformed lore line");
            checkPlainText(line, MAX_LORE_LINE_LENGTH, "lore line");
            totalLore += line.length();
            if (totalLore > MAX_LORE_TOTAL_LENGTH) throw new IllegalArgumentException("lore is too long in total");
            loreCopy.add(line);
        }
        lore = List.copyOf(loreCopy);
        if (itemModel.isPresent()) {
            String model = itemModel.get();
            int split = model.indexOf(':');
            if (split <= 0 || split != model.lastIndexOf(':') || model.length() > 256
                    || !MODEL_NAMESPACE.matcher(model.substring(0, split)).matches()
                    || !MODEL_PATH.matcher(model.substring(split + 1)).matches()) {
                throw new IllegalArgumentException("invalid itemModel identifier: " + model);
            }
        }
        if (maxStackSize.isPresent()
                && (maxStackSize.getAsInt() < 1 || maxStackSize.getAsInt() > ABSOLUTE_MAX_STACK_SIZE)) {
            throw new IllegalArgumentException("maxStackSize outside 1.." + ABSOLUTE_MAX_STACK_SIZE);
        }
        if (behavior.length() > 64 || !BEHAVIOR.matcher(behavior).matches()) {
            throw new IllegalArgumentException("invalid behavior token: " + behavior);
        }
        if (allowedAttributes.size() > RimsItemData.MAX_ATTRIBUTES) throw new IllegalArgumentException("too many allowed attributes");
        TreeSet<String> allowed = new TreeSet<>();
        for (String key : allowedAttributes) {
            if (!RimsItemData.validAttributeKey(key)) throw new IllegalArgumentException("invalid allowed attribute key: " + key);
            allowed.add(key);
        }
        allowedAttributes = Collections.unmodifiableSortedSet(allowed);
        SortedMap<String, String> defaults = RimsItemData.normalizeAttributes(defaultAttributes);
        for (String key : defaults.keySet()) {
            if (!allowed.contains(key)) throw new IllegalArgumentException("default attribute is not allowed: " + key);
        }
        defaultAttributes = defaults;
    }

    private static void checkPlainText(String value, int maxLength, String field) {
        if (value.isBlank() || value.length() > maxLength || !RimsItemData.wellFormed(value)) {
            throw new IllegalArgumentException("invalid " + field + " length or content");
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 || (c >= 0x7f && c <= 0x9f) || c == 0xa7) {
                throw new IllegalArgumentException(field + " contains a control or formatting code character");
            }
        }
    }
}
