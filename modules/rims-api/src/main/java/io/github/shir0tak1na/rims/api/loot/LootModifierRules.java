package io.github.shir0tak1na.rims.api.loot;

import java.util.regex.Pattern;

/**
 * Grammar of the ids and tag references a {@link LootModifier} may name.
 *
 * <p>Kept next to the modifier records so the interface holds only the frozen constants; the same
 * pattern is reused by the authoring reader, which reports violations as {@code INVALID_MODIFIER}
 * instead of an {@link IllegalArgumentException}.
 */
final class LootModifierRules {
    /** Largest accepted namespaced id length, in characters. */
    static final int MAX_ID_LENGTH = 256;
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private LootModifierRules() {}

    /** True when {@code candidate} is a lowercase {@code namespace:path} id of a bounded length. */
    static boolean isNamespacedId(String candidate) {
        return candidate != null && !candidate.isEmpty() && candidate.length() <= MAX_ID_LENGTH
                && NAMESPACED_ID.matcher(candidate).matches();
    }

    /** True when {@code candidate} is a {@code #namespace:path} group reference, as used by tags. */
    static boolean isGroupReference(String candidate) {
        return candidate != null && candidate.length() >= 2 && candidate.charAt(0) == '#'
                && isNamespacedId(candidate.substring(1));
    }
}