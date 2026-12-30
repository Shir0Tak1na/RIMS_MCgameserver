package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;

/** A persisted record is structurally invalid, truncated, or fails its content hash. */
public final class RecoveryFormatException extends IOException {
    public RecoveryFormatException(String message) { super(message); }
    public RecoveryFormatException(String message, Throwable cause) { super(message, cause); }
}
