package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/** Deterministic stand-in for a player: live fields versus fields already saved to the player file. */
final class MemoryPlayer implements PlayerRecoveryPort {
    final UUID id;
    private byte[] liveState;
    private byte[] savedState;
    private String liveMarker;
    private String savedMarker;
    private Object token = new Object();
    private boolean online = true;
    boolean failArmMutation;
    boolean failCapture;
    boolean failSave;
    boolean failClearMarker;
    int failApplyTimes;
    int applyCalls;
    int saveCalls;
    int safeReturnCalls;
    boolean targetAvailable = true;
    boolean failSafeReturn;
    String blockedReason;

    MemoryPlayer(UUID id, String initialState) {
        this.id = Objects.requireNonNull(id);
        this.liveState = initialState.getBytes(StandardCharsets.UTF_8);
        this.savedState = liveState.clone();
    }
    @Override public UUID playerId() { return id; }
    @Override public Object sessionToken() { return token; }
    @Override public boolean isCurrentSession(Object candidate) { return online && candidate == token; }
    @Override public String readMarker() { return liveMarker; }
    @Override public void writeMarker(String marker) { liveMarker = Objects.requireNonNull(marker); }
    @Override public void clearMarker() { if (failClearMarker) throw new IllegalStateException("injected marker clear failure"); liveMarker = null; }
    @Override public byte[] captureState() throws Exception { if (failCapture) throw new IOException("injected capture failure"); return liveState.clone(); }
    @Override public void applyState(byte[] snapshot) throws Exception {
        applyCalls++;
        if (failApplyTimes > 0) {
            failApplyTimes--;
            liveState = "PARTIAL".getBytes(StandardCharsets.UTF_8);
            throw new IOException("injected partial restore");
        }
        liveState = snapshot.clone();
    }
    @Override public boolean isOriginalTargetAvailable(byte[] snapshot) { return targetAvailable; }
    @Override public void applySafeReturn(byte[] snapshot, String reason) throws Exception {
        safeReturnCalls++;
        if (failSafeReturn) throw new IOException("injected safe-return failure");
        liveState = snapshot.clone();
    }
    @Override public void armMutation() throws Exception {
        if (failArmMutation) throw new IllegalStateException("injected mutation failure");
        liveState = ("MUTATED:" + state()).getBytes(StandardCharsets.UTF_8);
    }
    @Override public void saveNow() throws Exception {
        saveCalls++;
        if (failSave) throw new IOException("injected player save failure");
        savedState = liveState.clone();
        savedMarker = liveMarker;
    }
    @Override public void blockJoin(String reason) { blockedReason = reason; online = false; }

    String state() { return new String(liveState, StandardCharsets.UTF_8); }
    String savedStateText() { return new String(savedState, StandardCharsets.UTF_8); }
    String savedMarker() { return savedMarker; }
    /** Vanilla saves a disconnecting player's live marker and state together. */
    void persistAndDisconnect() { savedState = liveState.clone(); savedMarker = liveMarker; online = false; }
    /** Discards all unsaved live changes, like a new login after a hard process kill. */
    MemoryPlayer reconnect() {
        liveState = savedState.clone(); liveMarker = savedMarker; token = new Object(); online = true; blockedReason = null; applyCalls = 0; saveCalls = 0; safeReturnCalls = 0;
        return this;
    }
    void corruptLiveMarker(String raw) { liveMarker = raw; }
    void persistLiveWithoutSavingPlayer() { savedMarker = liveMarker; }
    void forceLiveStateForTest(String value) { liveState = value.getBytes(StandardCharsets.UTF_8); }
    void forceSavedStateForTest(String value, String marker) { savedState = value.getBytes(StandardCharsets.UTF_8); savedMarker = marker; }
}
