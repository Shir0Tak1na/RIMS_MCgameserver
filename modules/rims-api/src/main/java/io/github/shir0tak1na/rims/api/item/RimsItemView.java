package io.github.shir0tak1na.rims.api.item;

import java.util.Objects;

/** Successfully identified RIMS type content. This is not a server-issued instance token. */
public record RimsItemView(RimsItemDefinition definition, RimsItemData data) {
    public RimsItemView {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(data, "data");
        if (!definition.id().equals(data.id()) || definition.schemaVersion() != data.schemaVersion()) {
            throw new IllegalArgumentException("view definition and data disagree");
        }
    }

    public RimsItemId id() {
        return data.id();
    }
}
