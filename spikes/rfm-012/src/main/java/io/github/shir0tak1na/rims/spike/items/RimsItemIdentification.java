package io.github.shir0tak1na.rims.spike.items;

import java.util.Objects;
import java.util.Optional;

/** Three-way result: ordinary vanilla stack, valid RIMS stack, or rejected RIMS-shaped data. */
public sealed interface RimsItemIdentification
        permits RimsItemIdentification.NotRimsItem, RimsItemIdentification.Valid, RimsItemIdentification.Invalid {
    record NotRimsItem() implements RimsItemIdentification {}
    record Valid(RimsItemView item) implements RimsItemIdentification {
        public Valid { Objects.requireNonNull(item, "item"); }
    }
    record Invalid(Optional<RimsItemId> claimedId, InvalidReason reason) implements RimsItemIdentification {
        public Invalid {
            Objects.requireNonNull(claimedId, "claimedId");
            Objects.requireNonNull(reason, "reason");
        }
    }
}
