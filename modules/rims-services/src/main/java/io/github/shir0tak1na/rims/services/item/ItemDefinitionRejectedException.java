package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.Objects;

/** Runtime compilation rejected one otherwise well-formed handwritten definition. */
public final class ItemDefinitionRejectedException extends IllegalArgumentException {
    private final RimsItemId itemId;
    private final String code;

    public ItemDefinitionRejectedException(RimsItemId itemId, String code, String message) {
        super(message);
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.code = Objects.requireNonNull(code, "code");
    }

    public RimsItemId itemId() { return itemId; }
    public String code() { return code; }
}
