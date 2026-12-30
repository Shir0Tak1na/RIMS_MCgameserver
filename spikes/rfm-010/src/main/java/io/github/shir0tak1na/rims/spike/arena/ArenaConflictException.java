package io.github.shir0tak1na.rims.spike.arena;
import java.util.Optional;
/** Stable rejection codes for allocation conflicts in this prototype. */
public final class ArenaConflictException extends RuntimeException {
    private final String code; private final ArenaId requested; private final ArenaId existing;
    public ArenaConflictException(String code, ArenaId requested, ArenaId existing, String message) { super(message); this.code = code; this.requested = requested; this.existing = existing; }
    public String code() { return code; }
    public ArenaId requested() { return requested; }
    public Optional<ArenaId> existing() { return Optional.ofNullable(existing); }
}
