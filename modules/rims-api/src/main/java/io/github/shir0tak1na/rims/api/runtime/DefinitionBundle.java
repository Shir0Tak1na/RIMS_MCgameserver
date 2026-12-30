package io.github.shir0tak1na.rims.api.runtime;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Immutable atomic pair of config and loot definitions.
 *
 * <p>Its hash identifies exactly these two snapshots under the
 * {@code rims.definition-bundle.v1} domain. A new reload publishes a new bundle;
 * an already returned bundle is never mutated.
 */
public final class DefinitionBundle {
    private static final String DOMAIN = "rims.definition-bundle.v1";

    private final ConfigSnapshot config;
    private final LootCatalog loot;
    private final String definitionHash;

    private DefinitionBundle(ConfigSnapshot config, LootCatalog loot) {
        this.config = Objects.requireNonNull(config, "config");
        this.loot = Objects.requireNonNull(loot, "loot");
        String joined = DOMAIN + "\n" + config.contentHash() + "\n" + loot.contentHash();
        this.definitionHash = Hashes.sha256Hex(joined.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Composes an immutable bundle without copying either snapshot.
     *
     * @throws NullPointerException if either component is null
     */
    public static DefinitionBundle compose(ConfigSnapshot config, LootCatalog loot) {
        return new DefinitionBundle(config, loot);
    }

    /** The immutable configuration half. */
    public ConfigSnapshot config() {
        return config;
    }

    /** The immutable loot half. */
    public LootCatalog loot() {
        return loot;
    }

    /** Lower-case hexadecimal SHA-256 of the canonical v1 domain text binding both hashes. */
    public String definitionHash() {
        return definitionHash;
    }
}
