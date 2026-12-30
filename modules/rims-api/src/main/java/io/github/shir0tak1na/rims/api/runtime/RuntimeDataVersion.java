package io.github.shir0tak1na.rims.api.runtime;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Version identifier that a game instance must carry as one immutable value.
 *
 * <p>This v1 contract freezes the four named SHA-256 hash slots from the
 * implementation specification. It only validates and transports them: item and
 * map catalog hash derivations are not defined yet, so the partial
 * config+loot {@link DefinitionBundle} must not be presented as a complete
 * runtime data version. A reload affects only instances created afterwards.
 *
 * @param configHash canonical configuration snapshot hash
 * @param lootCatalogHash canonical loot catalog hash
 * @param itemCatalogHash future catalog hash for item definitions
 * @param mapCatalogHash future catalog hash for map configuration
 */
public record RuntimeDataVersion(
        String configHash,
        String lootCatalogHash,
        String itemCatalogHash,
        String mapCatalogHash) {

    private static final Pattern SHA256_HEX = Pattern.compile("[0-9a-f]{64}");

    public RuntimeDataVersion {
        requireHash("configHash", configHash);
        requireHash("lootCatalogHash", lootCatalogHash);
        requireHash("itemCatalogHash", itemCatalogHash);
        requireHash("mapCatalogHash", mapCatalogHash);
    }

    private static void requireHash(String name, String hash) {
        Objects.requireNonNull(hash, name);
        if (!SHA256_HEX.matcher(hash).matches()) {
            throw new IllegalArgumentException(name + " must be 64 lower-case hexadecimal characters");
        }
    }
}
