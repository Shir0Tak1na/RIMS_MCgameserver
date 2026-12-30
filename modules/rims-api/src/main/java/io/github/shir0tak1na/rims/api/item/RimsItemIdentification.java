package io.github.shir0tak1na.rims.api.item;

import java.util.Objects;
import java.util.Optional;

/** Three-way item identity result: ordinary vanilla, valid RIMS, or RIMS-shaped data rejected. */
public sealed interface RimsItemIdentification
        permits RimsItemIdentification.NotRimsItem, RimsItemIdentification.Valid, RimsItemIdentification.Invalid {
    record NotRimsItem() implements RimsItemIdentification {}

    record Valid(RimsItemView item) implements RimsItemIdentification {
        public Valid {
            Objects.requireNonNull(item, "item");
        }
    }

    record Invalid(Optional<RimsItemId> claimedId, InvalidReason reason) implements RimsItemIdentification {
        public Invalid {
            Objects.requireNonNull(claimedId, "claimedId");
            Objects.requireNonNull(reason, "reason");
        }
    }
}
