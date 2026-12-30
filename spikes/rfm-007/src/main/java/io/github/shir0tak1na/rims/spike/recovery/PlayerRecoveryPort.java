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
    /** Spike-only mutation after arming; a production caller would run its guarded modification plan here. */
    void armMutation() throws Exception;
    void saveNow() throws Exception;
    void blockJoin(String reason);
}
