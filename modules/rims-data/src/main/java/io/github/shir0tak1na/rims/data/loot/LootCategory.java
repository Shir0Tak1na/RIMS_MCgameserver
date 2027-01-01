package io.github.shir0tak1na.rims.data.loot;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The nine closed loot categories of authoring schema v2.
 *
 * <p>Categories are flat: the v2 structure stops at nine and has no sub-pools inside a category. The
 * legacy {@code ammo} pool is folded into {@link #MATERIAL}. A schema-v2 pool that declares
 * {@code category} must also declare {@code tier} and its id must read
 * {@code <namespace>/<tier>/<category>}. The enum is the complete set; any other word is rejected as
 * {@code INVALID_CATEGORY}.
 */
public enum LootCategory {
    WEAPON("weapon"),
    ARMOR("armor"),
    TOOL("tool"),
    TACTIC("tactic"),
    MATERIAL("material"),
    BLOCK("block"),
    FOOD("food"),
    POTION("potion"),
    ARTIFACT("artifact");

    private final String id;

    LootCategory(String id) {
        this.id = id;
    }

    /** Authoring spelling of this category. */
    public String id() {
        return id;
    }

    /** Looks up a category by its authoring spelling; empty when the word is not one of the nine. */
    public static Optional<LootCategory> from(String value) {
        if (value == null) return Optional.empty();
        for (LootCategory category : values()) {
            if (category.id.equals(value)) return Optional.of(category);
        }
        return Optional.empty();
    }

    /** Authoring spellings in declaration order, for diagnostics. */
    public static List<String> ids() {
        return Arrays.stream(values()).map(LootCategory::id).toList();
    }
}
