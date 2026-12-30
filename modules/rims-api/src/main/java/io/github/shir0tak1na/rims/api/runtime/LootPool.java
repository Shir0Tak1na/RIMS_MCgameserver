package io.github.shir0tak1na.rims.api.runtime;

import java.util.List;
import java.util.Objects;

/**
 * Immutable loot pool draft. Structural nulls are rejected here; id grammar,
 * weights, limits and reference integrity are enforced by {@link LootCatalog}.
 *
 * @param id candidate namespaced pool id
 * @param entries ordered weighted entries; the list is defensively copied
 */
public record LootPool(String id, List<LootEntry> entries) {
    public LootPool {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(entries, "entries");
        entries = List.copyOf(entries);
    }
}
