package io.github.shir0tak1na.rims.spike.recovery;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Strict codec for the small marker stored in the player's persistent attachment. */
public final class RecoveryMarker {
    private static final String PREFIX = "rims-recovery/v1:";
    private static final Pattern CANONICAL_UUID = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private RecoveryMarker() {}

    public static String encode(UUID recordId) {
        Objects.requireNonNull(recordId, "recordId");
        return PREFIX + recordId;
    }

    public static Optional<UUID> parse(String raw) {
        if (raw == null || !raw.startsWith(PREFIX)) return Optional.empty();
        String value = raw.substring(PREFIX.length());
        if (!CANONICAL_UUID.matcher(value).matches()) return Optional.empty();
        try {
            UUID parsed = UUID.fromString(value);
            return parsed.toString().equals(value) ? Optional.of(parsed) : Optional.empty();
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }
}
