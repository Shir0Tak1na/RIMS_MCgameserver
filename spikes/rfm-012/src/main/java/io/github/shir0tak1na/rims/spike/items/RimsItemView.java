package io.github.shir0tak1na.rims.spike.items;

import java.util.Objects;

/** Validated RIMS item content. This is not a server-issued instance token. */
public record RimsItemView(RimsItemDefinition definition, RimsItemData data) {
    public RimsItemView {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(data, "data");
    }
    public RimsItemId id() { return data.id(); }
}
