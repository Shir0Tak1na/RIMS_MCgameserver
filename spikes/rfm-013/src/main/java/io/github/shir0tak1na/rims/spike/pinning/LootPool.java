package io.github.shir0tak1na.rims.spike.pinning;

import java.util.List;
import java.util.Objects;

/** Immutable pool draft. LootCatalog performs all semantic validation. */
public record LootPool(String id, List<LootEntry> entries) {
    public LootPool {
        Objects.requireNonNull(id, "id");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }
}
