package io.github.shir0tak1na.rims.spike.arena;
import java.util.Objects;
/** Immutable allocation claim. ownerInstanceId is an opaque identity in this pure prototype; liveness/lease is not implemented yet. */
public record ArenaClaim(ArenaId id, String ownerInstanceId, ArenaBounds bounds) {
    public ArenaClaim {
        Objects.requireNonNull(id, "id"); Objects.requireNonNull(bounds, "bounds"); Objects.requireNonNull(ownerInstanceId, "ownerInstanceId");
        if (ownerInstanceId.isBlank() || ownerInstanceId.length() > 128 || ownerInstanceId.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("invalid ownerInstanceId");
    }
}
