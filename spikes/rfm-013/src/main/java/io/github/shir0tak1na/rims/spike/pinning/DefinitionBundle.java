package io.github.shir0tak1na.rims.spike.pinning;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Atomically pinned config + loot definitions. Never mutated after publication. */
public final class DefinitionBundle {
    private final ConfigSnapshot config;
    private final LootCatalog loot;
    private final String definitionHash;

    private DefinitionBundle(ConfigSnapshot config, LootCatalog loot) {
        this.config = Objects.requireNonNull(config, "config");
        this.loot = Objects.requireNonNull(loot, "loot");
        String joined = "rims.definition-bundle.v1\n" + config.contentHash() + "\n" + loot.contentHash();
        this.definitionHash = Hashes.sha256Hex(joined.getBytes(StandardCharsets.UTF_8));
    }

    public static DefinitionBundle compose(ConfigSnapshot config, LootCatalog loot) {
        return new DefinitionBundle(config, loot);
    }

    public ConfigSnapshot config() {
        return config;
    }

    public LootCatalog loot() {
        return loot;
    }

    public String definitionHash() {
        return definitionHash;
    }
}
