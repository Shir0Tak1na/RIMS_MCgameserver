package io.github.shir0tak1na.rims.data.loot;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The four closed loot tiers of authoring schema v2.
 *
 * <p>A tier is the upper structural level of a pooled loot file: a schema-v2 pool that declares
 * {@code tier} must also declare {@code category} and its id must read
 * {@code <namespace>/<tier>/<category>}, for example {@code rims:pubb/rare/weapon}. The enum is the
 * complete set; any other word is rejected as {@code INVALID_TIER} rather than being passed through.
 */
public enum LootTier {
    RARE("rare"),
    EPIC("epic"),
    LEGENDARY("legendary"),
    CAREPACKAGE("carepackage");

    private final String id;

    LootTier(String id) {
        this.id = id;
    }

    /** Authoring spelling of this tier. */
    public String id() {
        return id;
    }

    /** Looks up a tier by its authoring spelling; empty when the word is not one of the four tiers. */
    public static Optional<LootTier> from(String value) {
        if (value == null) return Optional.empty();
        for (LootTier tier : values()) {
            if (tier.id.equals(value)) return Optional.of(tier);
        }
        return Optional.empty();
    }

    /** Authoring spellings in declaration order, for diagnostics. */
    public static List<String> ids() {
        return Arrays.stream(values()).map(LootTier::id).toList();
    }
}
