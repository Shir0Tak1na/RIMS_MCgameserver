package io.github.shir0tak1na.rims.spike.recovery;

import java.util.UUID;

/** Minecraft-facing port. Every method except the caller's returned future is invoked on the server thread. */
public interface PlayerRecoveryPort {
    UUID playerId();
    Object sessionToken();
    boolean isCurrentSession(Object token);
    String readMarker();
    void writeMarker(String marker);
    void clearMarker();
    byte[] captureState() throws Exception;
    void applyState(byte[] snapshot) throws Exception;
    /** True when the original dimension target is available; false selects the audited safe-return path. */
    default boolean isOriginalTargetAvailable(byte[] snapshot) { return true; }
    /** Applies owned player fields without moving back to an unavailable target; must remain idempotent. */
    default void applySafeReturn(byte[] snapshot, String reason) throws Exception { throw new UnsupportedOperationException("no safe-return implementation"); }
    /** Spike-only mutation after arming; a production caller would run its guarded modification plan here. */
    void armMutation() throws Exception;
    void saveNow() throws Exception;
    void blockJoin(String reason);
}
