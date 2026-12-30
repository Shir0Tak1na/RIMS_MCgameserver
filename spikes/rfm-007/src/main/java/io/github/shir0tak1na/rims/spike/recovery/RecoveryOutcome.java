package io.github.shir0tak1na.rims.spike.recovery;

import java.util.Objects;
import java.util.UUID;

public record RecoveryOutcome(RecoveryStatus status, UUID recordId, String detail, boolean markerPresent) {
    public RecoveryOutcome {
        Objects.requireNonNull(status, "status");
        detail = detail == null ? "" : detail;
    }
    public boolean restored() { return status == RecoveryStatus.RESTORED || status == RecoveryStatus.RESTORED_DEGRADED || status == RecoveryStatus.RESTORED_AUDIT_WARNING; }
}
