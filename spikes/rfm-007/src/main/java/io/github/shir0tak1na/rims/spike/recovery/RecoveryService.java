package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/** Server-thread state machine with background durable writes for the arming path. */
public final class RecoveryService {
    private final RecoveryStore store;
    private final Executor ioExecutor;
    private final Executor serverExecutor;
    private final ServerThreadGuard serverThread;
    private final LongSupplier clockMillis;
    private final Supplier<UUID> recordIds;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    public RecoveryService(RecoveryStore store, Executor ioExecutor, Executor serverExecutor,
                           ServerThreadGuard serverThread, LongSupplier clockMillis, Supplier<UUID> recordIds) {
        this.store = Objects.requireNonNull(store, "store");
        this.ioExecutor = Objects.requireNonNull(ioExecutor, "ioExecutor");
        this.serverExecutor = Objects.requireNonNull(serverExecutor, "serverExecutor");
        this.serverThread = Objects.requireNonNull(serverThread, "serverThread");
        this.clockMillis = Objects.requireNonNull(clockMillis, "clockMillis");
        this.recordIds = Objects.requireNonNull(recordIds, "recordIds");
    }

    public CompletableFuture<BeginResult> beginAsync(PlayerRecoveryPort port, String instanceId) {
        serverThread.requireServerThread();
        Objects.requireNonNull(port, "port");
        if (instanceId == null || instanceId.isBlank() || instanceId.length() > RecoveryRecord.MAX_INSTANCE_ID_CHARS
                || instanceId.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("invalid instanceId");
        final UUID recordId = Objects.requireNonNull(recordIds.get(), "recordId");
        final Object token = port.sessionToken();
        if (!port.isCurrentSession(token)) return CompletableFuture.completedFuture(new BeginResult(recordId, BeginStatus.ABORTED_DISCONNECTED, "session stale before capture"));
        String existingMarker;
        try { existingMarker = port.readMarker(); } catch (RuntimeException failure) { return CompletableFuture.completedFuture(new BeginResult(recordId, BeginStatus.CAPTURE_FAILED, message("marker read failed", failure))); }
        if (existingMarker != null) return CompletableFuture.completedFuture(new BeginResult(recordId, BeginStatus.REJECTED_ALREADY_MARKED, "unresolved recovery marker already present"));
        if (!inFlight.add(port.playerId())) return CompletableFuture.completedFuture(new BeginResult(recordId, BeginStatus.REJECTED_IN_FLIGHT, "another arming transaction is pending"));

        final RecoveryRecord captured;
        try {
            byte[] state = port.captureState();
            if (state == null) throw new IllegalStateException("capture returned null");
            captured = RecoveryRecord.capture(recordId, port.playerId(), instanceId, clockMillis.getAsLong(), state);
        } catch (Exception failure) {
            inFlight.remove(port.playerId());
            return CompletableFuture.completedFuture(new BeginResult(recordId, BeginStatus.CAPTURE_FAILED, message("capture failed", failure)));
        }

        final CompletableFuture<BeginResult> result = new CompletableFuture<>();
        final RecoveryRecord persisted = captured.withPhase(RecoveryPhase.PERSISTED);
        try {
            ioExecutor.execute(() -> persistInitial(captured, persisted, port, token, result));
        } catch (RejectedExecutionException unavailable) {
            complete(result, port.playerId(), new BeginResult(recordId, BeginStatus.SERVER_UNAVAILABLE, "IO executor rejected arming"));
        }
        return result;
    }

    private void persistInitial(RecoveryRecord captured, RecoveryRecord persisted, PlayerRecoveryPort port, Object token, CompletableFuture<BeginResult> result) {
        try {
            store.write(persisted);
        } catch (Exception failure) {
            onServer(() -> complete(result, port.playerId(), new BeginResult(captured.recordId(), BeginStatus.PERSISTENCE_FAILED, message("initial durability failed", failure))), result, port.playerId(), captured.recordId());
            return;
        }
        onServer(() -> {
            if (!port.isCurrentSession(token)) {
                complete(result, port.playerId(), new BeginResult(captured.recordId(), BeginStatus.ABORTED_DISCONNECTED, "disconnected after snapshot durability; marker not set"));
                return;
            }
            final RecoveryRecord armed = captured.withPhase(RecoveryPhase.ARMED);
            try {
                ioExecutor.execute(() -> persistArmed(armed, port, token, result));
            } catch (RejectedExecutionException unavailable) {
                complete(result, port.playerId(), new BeginResult(captured.recordId(), BeginStatus.SERVER_UNAVAILABLE, "IO executor rejected arming update"));
            }
        }, result, port.playerId(), captured.recordId());
    }

    private void persistArmed(RecoveryRecord armed, PlayerRecoveryPort port, Object token, CompletableFuture<BeginResult> result) {
        try {
            store.write(armed);
        } catch (Exception failure) {
            onServer(() -> complete(result, port.playerId(), new BeginResult(armed.recordId(), BeginStatus.PERSISTENCE_FAILED, message("armed durability failed", failure))), result, port.playerId(), armed.recordId());
            return;
        }
        onServer(() -> {
            if (!port.isCurrentSession(token)) {
                complete(result, port.playerId(), new BeginResult(armed.recordId(), BeginStatus.ABORTED_DISCONNECTED, "disconnected before marker and mutation; durable record left without marker"));
                return;
            }
            try {
                port.writeMarker(RecoveryMarker.encode(armed.recordId()));
                port.armMutation();
            } catch (Exception failure) {
                String detail = message("marker/mutation failed", failure);
                try { store.write(armed.withFailure(detail)); } catch (Exception auditFailure) { detail = detail + "; failure status write failed: " + auditFailure.getClass().getSimpleName(); }
                complete(result, port.playerId(), new BeginResult(armed.recordId(), BeginStatus.MUTATION_FAILED, detail));
                return;
            }
            complete(result, port.playerId(), new BeginResult(armed.recordId(), BeginStatus.ARMED, "durable snapshot " + armed.payloadSha256() + "; marker and demo mutation applied"));
        }, result, port.playerId(), armed.recordId());
    }

    private void onServer(Runnable task, CompletableFuture<BeginResult> result, UUID playerId, UUID recordId) {
        try {
            serverExecutor.execute(() -> {
                try {
                    serverThread.requireServerThread();
                    task.run();
                } catch (RuntimeException wrongThreadOrFailure) {
                    inFlight.remove(playerId);
                    result.completeExceptionally(wrongThreadOrFailure);
                }
            });
        } catch (RejectedExecutionException unavailable) {
            complete(result, playerId, new BeginResult(recordId, BeginStatus.SERVER_UNAVAILABLE, "server executor rejected continuation; marker not changed"));
        }
    }

    private void complete(CompletableFuture<BeginResult> result, UUID playerId, BeginResult value) {
        inFlight.remove(playerId);
        result.complete(value);
    }

    /** Synchronous on the owning server thread; the marker in the player's saved data is authoritative. */
    public RecoveryOutcome recoverOnServerThread(PlayerRecoveryPort port) {
        serverThread.requireServerThread();
        Objects.requireNonNull(port, "port");
        final String rawMarker;
        try { rawMarker = port.readMarker(); } catch (RuntimeException failure) { return quarantine(port, RecoveryStatus.QUARANTINED_INVALID_MARKER, null, "marker read failed: " + failure.getMessage(), true); }
        if (rawMarker == null) return recoverWithoutMarker(port);

        Optional<UUID> parsed = RecoveryMarker.parse(rawMarker);
        if (parsed.isEmpty()) return quarantine(port, RecoveryStatus.QUARANTINED_INVALID_MARKER, null, "malformed marker", true);
        final UUID recordId = parsed.get();
        final RecoveryRecord record;
        try {
            Optional<RecoveryRecord> loaded = store.read(recordId);
            if (loaded.isEmpty()) return quarantine(port, RecoveryStatus.QUARANTINED_RECORD_MISSING, recordId, "marker references missing record", true);
            record = loaded.get();
        } catch (RecoveryFormatException corrupt) {
            return quarantine(port, RecoveryStatus.QUARANTINED_RECORD_CORRUPT, recordId, corrupt.getMessage(), true);
        } catch (IOException unavailable) {
            return quarantine(port, RecoveryStatus.BLOCKED_STORE_UNAVAILABLE, recordId, unavailable.getMessage(), true);
        }
        if (!record.recordId().equals(recordId) || !record.playerId().equals(port.playerId())) {
            return quarantine(port, RecoveryStatus.QUARANTINED_PLAYER_MISMATCH, recordId, "record identity does not match marker or player", true);
        }

        final RecoveryRecord attempted = record.beginRestoreAttempt();
        try {
            store.write(attempted);
        } catch (Exception failure) {
            return quarantine(port, RecoveryStatus.BLOCKED_PERSISTENCE_FAILED, recordId, message("could not persist RESTORING", failure), true);
        }
        boolean degraded = false;
        String degradationReason = "";
        try {
            degraded = !port.isOriginalTargetAvailable(attempted.payload());
            if (degraded) {
                degradationReason = "original dimension target unavailable; restored owned fields at safe return (current location retained)";
                port.applySafeReturn(attempted.payload(), degradationReason);
            } else {
                port.applyState(attempted.payload());
            }
            port.clearMarker();
        } catch (Exception failure) {
            String detail = message(degraded ? "safe-return restore failed, marker retained" : "restore failed, marker retained", failure);
            persistFailureBestEffort(attempted, detail);
            return quarantine(port, RecoveryStatus.RECOVERY_REQUIRED, recordId, detail, port.readMarker() != null);
        }
        try {
            port.saveNow();
        } catch (Exception failure) {
            String detail = message("player save failed after marker clear", failure);
            persistFailureBestEffort(attempted, detail);
            return quarantine(port, RecoveryStatus.BLOCKED_SAVE_FAILED, recordId, detail, port.readMarker() != null);
        }
        RecoveryPhase completedPhase = degraded ? RecoveryPhase.RESTORED_DEGRADED : RecoveryPhase.RESTORED;
        RecoveryStatus completedStatus = degraded ? RecoveryStatus.RESTORED_DEGRADED : RecoveryStatus.RESTORED;
        try {
            store.write(attempted.withPhase(completedPhase).withError(degraded ? degradationReason : ""));
        } catch (Exception auditFailure) {
            return new RecoveryOutcome(RecoveryStatus.RESTORED_AUDIT_WARNING, recordId, message("player restored and saved, audit update failed", auditFailure) + (degraded ? "; degradation=" + degradationReason : ""), false);
        }
        return new RecoveryOutcome(completedStatus, recordId, "attempt " + attempted.restoreAttempts() + "; player restored, saved and marker cleared" + (degraded ? "; degradation=" + degradationReason : ""), false);
    }

    private RecoveryOutcome recoverWithoutMarker(PlayerRecoveryPort port) {
        final List<RecoveryRecord> records;
        try { records = store.list(); } catch (Exception failure) { return new RecoveryOutcome(RecoveryStatus.NO_MARKER_ARCHIVE_FAILED, null, message("no marker; audit listing failed", failure), false); }
        List<RecoveryRecord> matching = new ArrayList<>();
        for (RecoveryRecord record : records) if (record.playerId().equals(port.playerId()) && record.phase() != RecoveryPhase.ARCHIVED) matching.add(record);
        if (matching.isEmpty()) {
            for (RecoveryRecord record : records) if (record.playerId().equals(port.playerId())) return new RecoveryOutcome(RecoveryStatus.NO_MARKER_ALREADY_ARCHIVED, record.recordId(), "no marker; record already archived", false);
            return new RecoveryOutcome(RecoveryStatus.NO_MARKER_NO_RECORD, null, "no marker and no record", false);
        }
        for (RecoveryRecord record : matching) {
            try { store.write(record.withPhase(RecoveryPhase.ARCHIVED)); }
            catch (Exception failure) { return new RecoveryOutcome(RecoveryStatus.NO_MARKER_ARCHIVE_FAILED, record.recordId(), message("no marker; player untouched but archive failed", failure), false); }
        }
        return new RecoveryOutcome(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, matching.get(0).recordId(), "no marker; player untouched, " + matching.size() + " orphan record(s) archived", false);
    }

    private void persistFailureBestEffort(RecoveryRecord attempted, String detail) {
        try { store.write(attempted.withFailure(detail)); } catch (Exception ignored) { }
    }

    private RecoveryOutcome quarantine(PlayerRecoveryPort port, RecoveryStatus status, UUID recordId, String detail, boolean markerPresent) {
        port.blockJoin("RIMS recovery blocked [" + status + (recordId == null ? "" : " " + recordId) + "]: " + detail);
        return new RecoveryOutcome(status, recordId, detail, markerPresent);
    }

    private static String message(String prefix, Exception failure) {
        String text = failure.getMessage();
        return prefix + ": " + failure.getClass().getSimpleName() + (text == null ? "" : ": " + text);
    }
}
