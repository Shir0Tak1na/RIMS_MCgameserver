package io.github.shir0tak1na.rims.spike.recovery;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/** Immutable audit record with an opaque, deeply copied payload and its SHA-256. */
public final class RecoveryRecord {
    public static final int SCHEMA_VERSION = 1;
    public static final int MAX_PAYLOAD_BYTES = 16 * 1024 * 1024;
    public static final int MAX_INSTANCE_ID_CHARS = 128;
    public static final int MAX_ERROR_CHARS = 512;
    private final UUID recordId;
    private final UUID playerId;
    private final String instanceId;
    private final long createdAtEpochMillis;
    private final RecoveryPhase phase;
    private final int restoreAttempts;
    private final String lastError;
    private final byte[] payload;
    private final String payloadSha256;

    private RecoveryRecord(UUID recordId, UUID playerId, String instanceId, long createdAtEpochMillis,
                          RecoveryPhase phase, int restoreAttempts, String lastError, byte[] payload) {
        this.recordId = Objects.requireNonNull(recordId, "recordId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(instanceId, "instanceId");
        if (instanceId.isBlank() || instanceId.length() > MAX_INSTANCE_ID_CHARS || instanceId.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("invalid instanceId");
        }
        if (createdAtEpochMillis < 0) throw new IllegalArgumentException("createdAtEpochMillis must be non-negative");
        this.instanceId = instanceId;
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.phase = Objects.requireNonNull(phase, "phase");
        if (restoreAttempts < 0) throw new IllegalArgumentException("restoreAttempts must be non-negative");
        this.restoreAttempts = restoreAttempts;
        Objects.requireNonNull(lastError, "lastError");
        if (lastError.length() > MAX_ERROR_CHARS) throw new IllegalArgumentException("lastError too long");
        this.lastError = lastError;
        Objects.requireNonNull(payload, "payload");
        if (payload.length > MAX_PAYLOAD_BYTES) throw new IllegalArgumentException("payload too large");
        this.payload = payload.clone();
        this.payloadSha256 = sha256Hex(this.payload);
    }

    public static RecoveryRecord capture(UUID recordId, UUID playerId, String instanceId, long createdAtEpochMillis, byte[] payload) {
        return new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, RecoveryPhase.CAPTURED, 0, "", payload);
    }

    static RecoveryRecord fromPersisted(UUID recordId, UUID playerId, String instanceId, long createdAtEpochMillis,
                                       RecoveryPhase phase, int restoreAttempts, String lastError, byte[] payload,
                                       String expectedSha256) throws RecoveryFormatException {
        final RecoveryRecord record;
        try {
            record = new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, phase, restoreAttempts, lastError, payload);
        } catch (IllegalArgumentException invalid) {
            throw new RecoveryFormatException("invalid record fields: " + invalid.getMessage(), invalid);
        }
        if (!record.payloadSha256.equals(expectedSha256)) throw new RecoveryFormatException("payload SHA-256 mismatch");
        return record;
    }

    public RecoveryRecord withPhase(RecoveryPhase next) {
        return new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, next, restoreAttempts, lastError, payload);
    }

    public RecoveryRecord beginRestoreAttempt() {
        return new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, RecoveryPhase.RESTORING, restoreAttempts + 1, "", payload);
    }

    public RecoveryRecord withFailure(String error) {
        Objects.requireNonNull(error, "error");
        String bounded = error.length() <= MAX_ERROR_CHARS ? error : error.substring(0, MAX_ERROR_CHARS);
        return new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, RecoveryPhase.RECOVERY_REQUIRED, restoreAttempts, bounded, payload);
    }

    public RecoveryRecord withError(String error) {
        Objects.requireNonNull(error, "error");
        String bounded = error.length() <= MAX_ERROR_CHARS ? error : error.substring(0, MAX_ERROR_CHARS);
        return new RecoveryRecord(recordId, playerId, instanceId, createdAtEpochMillis, phase, restoreAttempts, bounded, payload);
    }

    public UUID recordId() { return recordId; }
    public UUID playerId() { return playerId; }
    public String instanceId() { return instanceId; }
    public long createdAtEpochMillis() { return createdAtEpochMillis; }
    public RecoveryPhase phase() { return phase; }
    public int restoreAttempts() { return restoreAttempts; }
    public String lastError() { return lastError; }
    public byte[] payload() { return payload.clone(); }
    public String payloadSha256() { return payloadSha256; }

    static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }

    @Override public String toString() {
        return "RecoveryRecord[recordId=" + recordId + ", playerId=" + playerId + ", instanceId=" + instanceId
                + ", phase=" + phase + ", restoreAttempts=" + restoreAttempts + ", payloadBytes=" + payload.length
                + ", payloadSha256=" + payloadSha256 + "]";
    }
}
