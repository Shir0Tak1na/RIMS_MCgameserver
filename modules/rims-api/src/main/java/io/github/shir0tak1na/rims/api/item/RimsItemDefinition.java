package io.github.shir0tak1na.rims.api.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Immutable, syntactically validated item definition shared by authoring and runtime.
 * Registry compilation additionally resolves the vanilla carrier, its real default stack limit and
 * supported behaviors. An absent {@code maxStackSize} means the carrier default, never an increase.
 *
 * <p>Schema 1 was extended in v1.1 with three backward-compatible optional components:
 * {@code enchantments} (sorted, immutable identifiers to levels), {@code unbreakable} and the nullable
 * {@code maxDamage} ({@code null} means "not specified"). They are carried here so the pure-Java
 * authoring layer never needs Minecraft types; only the services module translates them into components.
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
        SortedMap<String, String> defaultAttributes,
        SortedMap<String, Integer> enchantments,
        boolean unbreakable,
        Integer maxDamage) {
    public static final String BEHAVIOR_NONE = "none";
    public static final int MAX_DISPLAY_NAME_LENGTH = 128;
    public static final int MAX_LORE_LINES = 24;
    public static final int MAX_LORE_LINE_LENGTH = 256;
    public static final int MAX_LORE_TOTAL_LENGTH = 4096;
    public static final int ABSOLUTE_MAX_STACK_SIZE = 99;
    /** v1.1: at most this many distinct enchantments per definition. */
    public static final int MAX_ENCHANTMENTS = 16;
    /** v1.1: authored enchantment levels are integers in {@code MIN_ENCHANTMENT_LEVEL..MAX_ENCHANTMENT_LEVEL}. */
    public static final int MIN_ENCHANTMENT_LEVEL = 1;
    public static final int MAX_ENCHANTMENT_LEVEL = 255;
    /** v1.1: authored maxDamage is an integer in {@code 1..MAX_DAMAGE_LIMIT}. */
    public static final int MAX_DAMAGE_LIMIT = 10000;
    private static final Pattern BEHAVIOR = Pattern.compile("[a-z][a-z0-9_.-]*");
    private static final Pattern MODEL_NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern MODEL_PATH = Pattern.compile("[a-z0-9_./-]+");

    /** Convenience constructor for schema-1 definitions that carry none of the v1.1 components. */
    public RimsItemDefinition(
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
        this(id, carrier, schemaVersion, displayName, lore, itemModel, maxStackSize, behavior, allowedAttributes,
                defaultAttributes, Collections.emptySortedMap(), false, null);
    }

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
        Objects.requireNonNull(enchantments, "enchantments");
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
        if (enchantments.size() > MAX_ENCHANTMENTS) throw new IllegalArgumentException("too many enchantments");
        TreeMap<String, Integer> enchanted = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : enchantments.entrySet()) {
            String key = entry.getKey();
            Integer level = entry.getValue();
            if (RimsItemId.parse(key).isEmpty()) throw new IllegalArgumentException("invalid enchantment id: " + key);
            if (level == null || level < MIN_ENCHANTMENT_LEVEL || level > MAX_ENCHANTMENT_LEVEL) {
                throw new IllegalArgumentException("enchantment level outside " + MIN_ENCHANTMENT_LEVEL
                        + ".." + MAX_ENCHANTMENT_LEVEL + " for " + key);
            }
            enchanted.put(key, level);
        }
        enchantments = Collections.unmodifiableSortedMap(enchanted);
        if (maxDamage != null && (maxDamage < 1 || maxDamage > MAX_DAMAGE_LIMIT)) {
            throw new IllegalArgumentException("maxDamage outside 1.." + MAX_DAMAGE_LIMIT);
        }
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
