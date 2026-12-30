package io.github.shir0tak1na.rims.spike.recovery;

import java.util.Objects;
import java.util.UUID;

public record BeginResult(UUID recordId, BeginStatus status, String detail) {
    public BeginResult {
        Objects.requireNonNull(recordId, "recordId");
        Objects.requireNonNull(status, "status");
        detail = detail == null ? "" : detail;
    }
    public boolean armed() { return status == BeginStatus.ARMED; }
}
