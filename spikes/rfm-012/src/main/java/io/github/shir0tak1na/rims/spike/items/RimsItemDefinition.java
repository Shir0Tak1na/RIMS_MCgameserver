package io.github.shir0tak1na.rims.spike.items;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;

/** Draft static definition; registry compilation validates carrier and stack bounds. */
public record RimsItemDefinition(
        RimsItemId id,
        Identifier carrier,
        int schemaVersion,
        int maxStackSize,
        String behavior,
        SortedSet<String> allowedAttributes) {
    private static final Pattern BEHAVIOR = Pattern.compile("[a-z][a-z0-9_.-]*");
    public static final int ABSOLUTE_MAX_STACK_SIZE = 99;

    public RimsItemDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(carrier, "carrier");
        Objects.requireNonNull(behavior, "behavior");
        Objects.requireNonNull(allowedAttributes, "allowedAttributes");
        if (schemaVersion != RimsItemData.CURRENT_SCHEMA) {
            throw new IllegalArgumentException("unsupported declared schema: " + schemaVersion);
        }
        if (maxStackSize < 1 || maxStackSize > ABSOLUTE_MAX_STACK_SIZE) {
            throw new IllegalArgumentException("maxStackSize outside 1..99");
        }
        if (!BEHAVIOR.matcher(behavior).matches()) throw new IllegalArgumentException("invalid behavior");
        if (allowedAttributes.size() > RimsItemData.MAX_ATTRIBUTES) throw new IllegalArgumentException("too many allowed attributes");
        TreeSet<String> allowed = new TreeSet<>();
        for (String key : allowedAttributes) {
            if (!RimsItemData.validAttributeKey(key)) throw new IllegalArgumentException("invalid allowed attribute key");
            allowed.add(key);
        }
        allowedAttributes = Collections.unmodifiableSortedSet(allowed);
    }
}
