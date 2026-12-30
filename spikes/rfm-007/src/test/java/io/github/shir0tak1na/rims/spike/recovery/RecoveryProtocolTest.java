package io.github.shir0tak1na.rims.spike.recovery;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecoveryProtocolTest {
    @TempDir Path temp;
    private static final UUID PLAYER = UUID.fromString("1334961f-2909-4ef9-ae72-260213eccb23");
    private static final String INITIAL = "ORIGINAL:[inventory=sword;xp=7;health=20]";
    private static final String INSTANCE = "rims:bridge/probe";

    private final class Harness {
        final MemoryPlayer player = new MemoryPlayer(PLAYER, INITIAL);
        final FaultyStore store;
        final AtomicInteger ids = new AtomicInteger();
        RecoveryService service;
        Harness(String name, Executor serverExecutor) {
            store = new FaultyStore(new FileRecoveryStore(temp.resolve(name)));
            Thread owner = Thread.currentThread();
            ServerThreadGuard guard = () -> { if (Thread.currentThread() != owner) throw new IllegalStateException("not the owning server thread"); };
            service = new RecoveryService(store, Runnable::run, serverExecutor, guard, () -> 1_700_000_000_000L, () -> new UUID(0, ids.incrementAndGet()));
        }
        BeginResult begin() { return service.beginAsync(player, INSTANCE).join(); }
        BeginResult armAndSave() {
            BeginResult result = begin();
            assertTrue(result.armed(), result::toString);
            try { player.saveNow(); } catch (Exception e) { throw new AssertionError(e); }
            return result;
        }
    }

    private Harness harness(String name) { return new Harness(name, Runnable::run); }

    @Test void armsOnlyAfterDurableRecordThenRestoresSavedMarkerOnLogin() throws Exception {
        Harness h = harness("happy");
        assertEquals(INITIAL, h.player.state());
        BeginResult armed = h.begin();
        assertTrue(armed.armed());
        assertEquals(BeginStatus.ARMED, armed.status());
        assertEquals(2, h.store.writes, "PERSISTED then ARMED must each be forced before mutation");
        assertEquals("MUTATED:" + INITIAL, h.player.state());
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.readMarker());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.savedMarker(), "unsaved in-memory mutation is not durable yet");
        RecoveryRecord onDisk = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.ARMED, onDisk.phase());
        assertEquals(INITIAL, new String(onDisk.payload(), java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(0, onDisk.restoreAttempts());

        h.player.saveNow();
        assertEquals("MUTATED:" + INITIAL, h.player.savedStateText());
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.savedMarker());
        h.player.reconnect();
        assertEquals("MUTATED:" + INITIAL, h.player.state());

        RecoveryOutcome restored = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED, restored.status());
        assertTrue(restored.restored());
        assertFalse(restored.markerPresent());
        assertEquals(armed.recordId(), restored.recordId());
        assertEquals(INITIAL, h.player.state());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.readMarker());
        assertNull(h.player.savedMarker());
        assertNull(h.player.blockedReason);
        RecoveryRecord finalRecord = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED, finalRecord.phase());
        assertEquals(1, finalRecord.restoreAttempts());
        assertEquals("", finalRecord.lastError());
        assertEquals(onDisk.payloadSha256(), finalRecord.payloadSha256());

        RecoveryOutcome second = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, second.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(1, h.player.applyCalls, "no-marker path must never overwrite player state");
        assertEquals(RecoveryPhase.ARCHIVED, h.store.delegate.read(armed.recordId()).orElseThrow().phase());
        RecoveryOutcome third = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_ALREADY_ARCHIVED, third.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(1, h.player.applyCalls);
    }

    @Test void crashAfterRestoreButBeforePlayerSaveReappliesIdempotently() throws Exception {
        Harness h = harness("save-failure");
        BeginResult armed = h.armAndSave();
        h.player.failSave = true;
        RecoveryOutcome interrupted = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.BLOCKED_SAVE_FAILED, interrupted.status());
        assertFalse(interrupted.restored());
        assertNotNull(h.player.blockedReason);
        assertEquals(INITIAL, h.player.state(), "live player was restored once");
        assertEquals("MUTATED:" + INITIAL, h.player.savedStateText(), "player file not yet rewritten");
        RecoveryRecord failedAudit = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RECOVERY_REQUIRED, failedAudit.phase());
        assertEquals(1, failedAudit.restoreAttempts());
        assertTrue(failedAudit.lastError().contains("save failed"), failedAudit.lastError());
        h.player.failSave = false;
        h.player.reconnect();
        assertEquals("MUTATED:" + INITIAL, h.player.state(), "crash rolls live state back to saved mutated player plus marker");
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.readMarker());
        RecoveryOutcome retried = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED, retried.status());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.savedMarker());
        RecoveryRecord done = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED, done.phase());
        assertEquals(2, done.restoreAttempts());
    }

    @Test void disconnectDuringInitialPersistNeverSetsMarkerOrMutates() throws Exception {
        Harness h = harness("disconnect-first");
        h.store.afterWriteOrdinal = 1;
        h.store.afterWrite = () -> h.player.persistAndDisconnect();
        BeginResult result = h.begin();
        assertEquals(BeginStatus.ABORTED_DISCONNECTED, result.status());
        assertEquals(1, h.store.writes);
        assertNull(h.player.readMarker());
        assertEquals(INITIAL, h.player.savedStateText());
        assertEquals(INITIAL, h.player.state());
        assertEquals(RecoveryPhase.PERSISTED, h.store.delegate.read(result.recordId()).orElseThrow().phase());
        h.player.reconnect();
        RecoveryOutcome login = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, login.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(0, h.player.applyCalls);
        assertNull(h.player.blockedReason);
        assertEquals(RecoveryPhase.ARCHIVED, h.store.delegate.read(result.recordId()).orElseThrow().phase());
    }

    @Test void disconnectDuringArmedUpdateLeavesDurableOrphanButNoMutation() throws Exception {
        Harness h = harness("disconnect-second");
        h.store.afterWriteOrdinal = 2;
        h.store.afterWrite = () -> h.player.persistAndDisconnect();
        BeginResult result = h.begin();
        assertEquals(BeginStatus.ABORTED_DISCONNECTED, result.status());
        assertEquals(2, h.store.writes);
        assertEquals(RecoveryPhase.ARMED, h.store.delegate.read(result.recordId()).orElseThrow().phase());
        assertNull(h.player.readMarker());
        assertNull(h.player.savedMarker());
        assertEquals(INITIAL, h.player.savedStateText());
        h.player.reconnect();
        RecoveryOutcome login = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, login.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(0, h.player.applyCalls, "record ARMED alone is not authority to overwrite");
        assertNull(h.player.blockedReason);
    }

    @Test void initialPersistenceFailureIsFailClosed() throws Exception {
        Harness h = harness("fail-initial");
        h.store.failAtWrite = 1;
        BeginResult result = h.begin();
        assertEquals(BeginStatus.PERSISTENCE_FAILED, result.status());
        assertFalse(result.armed());
        assertTrue(result.detail().contains("injected persistence failure"));
        assertTrue(h.store.delegate.list().isEmpty());
        assertNull(h.player.readMarker());
        assertEquals(INITIAL, h.player.state());
        assertEquals(INITIAL, h.player.savedStateText());
        h.store.failAtWrite = -1;
        assertTrue(h.begin().armed(), "in-flight guard must be released after failure");
        assertEquals("MUTATED:" + INITIAL, h.player.state());
    }

    @Test void armedPersistenceFailureKeepsOldRecordAndDoesNotArm() throws Exception {
        Harness h = harness("fail-second");
        h.store.failAtWrite = 2;
        BeginResult result = h.begin();
        assertEquals(BeginStatus.PERSISTENCE_FAILED, result.status());
        assertEquals(2, h.store.writes);
        RecoveryRecord surviving = h.store.delegate.read(result.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.PERSISTED, surviving.phase());
        assertEquals(INITIAL, new String(surviving.payload(), java.nio.charset.StandardCharsets.UTF_8));
        assertNull(h.player.readMarker());
        assertEquals(INITIAL, h.player.state());
        assertEquals(INITIAL, h.player.savedStateText());
        h.player.reconnect();
        RecoveryOutcome login = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, login.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(0, h.player.applyCalls);
    }

    @Test void mutationFailureKeepsMarkerAndRecoversOriginalSnapshot() throws Exception {
        Harness h = harness("mutation-failure");
        h.player.failArmMutation = true;
        BeginResult result = h.begin();
        assertEquals(BeginStatus.MUTATION_FAILED, result.status());
        assertEquals(RecoveryMarker.encode(result.recordId()), h.player.readMarker());
        RecoveryRecord failed = h.store.delegate.read(result.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RECOVERY_REQUIRED, failed.phase());
        assertTrue(failed.lastError().contains("mutation failure"), failed.lastError());
        h.player.failArmMutation = false;
        RecoveryOutcome restored = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED, restored.status());
        assertEquals(INITIAL, h.player.state());
        assertNull(h.player.readMarker());
        assertNull(h.player.savedMarker());
    }

    @Test void partialRestoreFailureKeepsMarkerAndSecondAttemptConverges() throws Exception {
        Harness h = harness("partial");
        BeginResult armed = h.armAndSave();
        h.player.failApplyTimes = 1;
        RecoveryOutcome failed = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RECOVERY_REQUIRED, failed.status());
        assertFalse(failed.restored());
        assertTrue(failed.markerPresent());
        assertTrue(h.player.blockedReason.contains("RECOVERY_REQUIRED"));
        assertEquals("PARTIAL", h.player.state());
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.readMarker());
        RecoveryRecord audit = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RECOVERY_REQUIRED, audit.phase());
        assertEquals(1, audit.restoreAttempts());
        assertTrue(audit.lastError().contains("partial restore"), audit.lastError());
        h.player.reconnect();
        assertEquals("MUTATED:" + INITIAL, h.player.state());
        RecoveryOutcome retried = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED, retried.status());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.savedMarker());
        assertNull(h.player.blockedReason);
        RecoveryRecord done = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED, done.phase());
        assertEquals(2, done.restoreAttempts());
    }

    @Test void markerWithMissingCorruptInvalidOrForeignRecordBlocksJoinAndPreservesScene() throws Exception {
        Harness missing = harness("missing");
        UUID absent = new UUID(0, 999);
        missing.player.writeMarker(RecoveryMarker.encode(absent));
        RecoveryOutcome noRecord = missing.service.recoverOnServerThread(missing.player);
        assertEquals(RecoveryStatus.QUARANTINED_RECORD_MISSING, noRecord.status());
        assertEquals(absent, noRecord.recordId());
        assertTrue(noRecord.markerPresent());
        assertTrue(missing.player.blockedReason.contains("QUARANTINED_RECORD_MISSING"));
        assertEquals(RecoveryMarker.encode(absent), missing.player.readMarker());
        assertEquals(INITIAL, missing.player.state());

        Harness corrupt = harness("corrupt");
        BeginResult corruptArmed = corrupt.armAndSave();
        Path file = corrupt.store.delegate.pathFor(corruptArmed.recordId());
        byte[] valid = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(valid, valid.length - 4));
        RecoveryOutcome damaged = corrupt.service.recoverOnServerThread(corrupt.player);
        assertEquals(RecoveryStatus.QUARANTINED_RECORD_CORRUPT, damaged.status());
        assertTrue(damaged.markerPresent());
        assertEquals("MUTATED:" + INITIAL, corrupt.player.state());
        assertEquals(RecoveryMarker.encode(corruptArmed.recordId()), corrupt.player.readMarker());
        assertNotNull(corrupt.player.blockedReason);

        Harness invalid = harness("invalid");
        invalid.player.corruptLiveMarker("not-a-rims-marker");
        RecoveryOutcome bad = invalid.service.recoverOnServerThread(invalid.player);
        assertEquals(RecoveryStatus.QUARANTINED_INVALID_MARKER, bad.status());
        assertEquals("not-a-rims-marker", invalid.player.readMarker());
        assertEquals(INITIAL, invalid.player.state());
        assertNotNull(invalid.player.blockedReason);

        Harness owner = harness("foreign");
        BeginResult foreignRecord = owner.armAndSave();
        MemoryPlayer stranger = new MemoryPlayer(UUID.fromString("aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"), "STRANGER");
        stranger.writeMarker(RecoveryMarker.encode(foreignRecord.recordId()));
        stranger.saveNow();
        MemoryPlayer strangerAfterCrash = stranger.reconnect();
        RecoveryOutcome mismatch = owner.service.recoverOnServerThread(strangerAfterCrash);
        assertEquals(RecoveryStatus.QUARANTINED_PLAYER_MISMATCH, mismatch.status());
        assertEquals("STRANGER", strangerAfterCrash.state());
        assertEquals(RecoveryMarker.encode(foreignRecord.recordId()), strangerAfterCrash.readMarker());
        assertNotNull(strangerAfterCrash.blockedReason);
    }

    @Test void unresolvedMarkerRejectsSecondArmingAndCaptureFailureAllocatesNoRecord() throws Exception {
        Harness h = harness("reject");
        BeginResult first = h.begin();
        assertTrue(first.armed());
        int writes = h.store.writes;
        String mutated = h.player.state();
        BeginResult second = h.begin();
        assertEquals(BeginStatus.REJECTED_ALREADY_MARKED, second.status());
        assertNotEquals(first.recordId(), second.recordId());
        assertEquals(writes, h.store.writes);
        assertEquals(RecoveryMarker.encode(first.recordId()), h.player.readMarker());
        assertEquals(mutated, h.player.state());

        Harness capture = harness("capture-fail");
        capture.player.failCapture = true;
        BeginResult failed = capture.begin();
        assertEquals(BeginStatus.CAPTURE_FAILED, failed.status());
        assertEquals(0, capture.store.writes);
        assertTrue(capture.store.delegate.list().isEmpty());
        assertNull(capture.player.readMarker());
        assertEquals(INITIAL, capture.player.state());
        capture.player.failCapture = false;
        assertTrue(capture.begin().armed());
    }

    @Test void concurrentBeginForSamePlayerIsRejectedUntilPendingTransactionPublishes() throws Exception {
        QueueExecutor serverQueue = new QueueExecutor();
        Harness h = new Harness("in-flight", serverQueue);
        CompletableFuture<BeginResult> first = h.service.beginAsync(h.player, INSTANCE);
        assertFalse(first.isDone(), "server continuation is queued, not run on the IO thread");
        assertEquals(1, h.store.writes);
        assertEquals(RecoveryPhase.PERSISTED, h.store.delegate.list().get(0).phase());
        assertNull(h.player.readMarker());
        assertEquals(INITIAL, h.player.state());
        BeginResult second = h.begin();
        assertEquals(BeginStatus.REJECTED_IN_FLIGHT, second.status());
        assertEquals(1, h.store.writes);
        serverQueue.pump();
        BeginResult armed = first.join();
        assertTrue(armed.armed(), armed::toString);
        assertEquals(2, h.store.writes);
        assertEquals("MUTATED:" + INITIAL, h.player.state());
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.readMarker());
        assertEquals(RecoveryPhase.ARMED, h.store.delegate.read(armed.recordId()).orElseThrow().phase());
    }

    @Test void auditOrArchiveWriteFailureNeverRevertsSavedPlayerOrPretendsSuccess() throws Exception {
        Harness audit = harness("audit-warning");
        BeginResult first = audit.armAndSave();
        audit.store.failOnPhase = RecoveryPhase.RESTORED;
        RecoveryOutcome outcome = audit.service.recoverOnServerThread(audit.player);
        assertEquals(RecoveryStatus.RESTORED_AUDIT_WARNING, outcome.status());
        assertTrue(outcome.restored());
        assertEquals(INITIAL, audit.player.savedStateText());
        assertNull(audit.player.savedMarker());
        assertNull(audit.player.blockedReason);
        RecoveryRecord lagging = audit.store.delegate.read(first.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORING, lagging.phase());
        audit.store.failOnPhase = null;
        RecoveryOutcome nextLogin = audit.service.recoverOnServerThread(audit.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, nextLogin.status());
        assertEquals(INITIAL, audit.player.savedStateText());

        Harness archive = harness("archive-fail");
        BeginResult orphan = archive.begin();
        assertTrue(orphan.armed());
        // Simulate a crash before the player file ever saved the in-memory ARMED mutation/marker.
        archive.player.reconnect();
        assertNull(archive.player.readMarker());
        archive.store.failOnPhase = RecoveryPhase.ARCHIVED;
        RecoveryOutcome archiveFailed = archive.service.recoverOnServerThread(archive.player);
        assertEquals(RecoveryStatus.NO_MARKER_ARCHIVE_FAILED, archiveFailed.status());
        assertEquals(INITIAL, archive.player.state());
        assertNull(archive.player.blockedReason);
        assertEquals(RecoveryPhase.ARMED, archive.store.delegate.read(orphan.recordId()).orElseThrow().phase());
        archive.store.failOnPhase = null;
        RecoveryOutcome archived = archive.service.recoverOnServerThread(archive.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, archived.status());
        assertEquals(RecoveryPhase.ARCHIVED, archive.store.delegate.read(orphan.recordId()).orElseThrow().phase());
    }

    @Test void wrongThreadFailsClosedForArmingAndRecovery() {
        FaultyStore store = new FaultyStore(new FileRecoveryStore(temp.resolve("guard")));
        ServerThreadGuard reject = () -> { throw new IllegalStateException("not the owning server thread"); };
        RecoveryService guarded = new RecoveryService(store, Runnable::run, Runnable::run, reject, () -> 1L, () -> new UUID(0, 1));
        MemoryPlayer player = new MemoryPlayer(PLAYER, INITIAL);
        IllegalStateException arm = assertThrows(IllegalStateException.class, () -> guarded.beginAsync(player, INSTANCE));
        assertTrue(arm.getMessage().contains("owning server thread"));
        assertThrows(IllegalStateException.class, () -> guarded.recoverOnServerThread(player));
        assertEquals(0, store.writes);
        assertNull(player.readMarker());
        assertEquals(INITIAL, player.state());
    }

    @Test void unavailableOriginalTargetUsesAuditedSafeReturnInsteadOfNormalApply() throws Exception {
        Harness h = harness("degraded-success");
        BeginResult armed = h.armAndSave();
        RecoveryRecord saved = h.store.delegate.read(armed.recordId()).orElseThrow();
        h.player.targetAvailable = false;
        RecoveryOutcome outcome = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED_DEGRADED, outcome.status());
        assertTrue(outcome.restored());
        assertFalse(outcome.markerPresent());
        assertEquals(0, h.player.applyCalls, "unavailable target must not run the normal target-moving apply");
        assertEquals(1, h.player.safeReturnCalls);
        assertEquals(INITIAL, h.player.state());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.readMarker());
        assertNull(h.player.savedMarker());
        assertNull(h.player.blockedReason);
        RecoveryRecord done = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED_DEGRADED, done.phase());
        assertEquals(1, done.restoreAttempts());
        assertTrue(done.lastError().contains("original dimension target unavailable"), done.lastError());
        assertTrue(done.lastError().contains("safe return"), done.lastError());
        assertArrayEquals(saved.payload(), done.payload(), "degraded audit keeps original full snapshot for diagnosis");
        assertEquals(saved.payloadSha256(), done.payloadSha256());
        RecoveryOutcome nextLogin = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.NO_MARKER_RECORD_ARCHIVED, nextLogin.status());
        assertEquals(INITIAL, h.player.state());
        assertEquals(0, h.player.applyCalls);
        assertEquals(1, h.player.safeReturnCalls);
        assertEquals(RecoveryPhase.ARCHIVED, h.store.delegate.read(armed.recordId()).orElseThrow().phase());
    }

    @Test void safeReturnFailureRetainsMarkerAuditAndConvergesOnRetry() throws Exception {
        Harness h = harness("degraded-failure");
        BeginResult armed = h.armAndSave();
        h.player.targetAvailable = false;
        h.player.failSafeReturn = true;
        RecoveryOutcome failed = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RECOVERY_REQUIRED, failed.status());
        assertFalse(failed.restored());
        assertTrue(failed.markerPresent());
        assertTrue(h.player.blockedReason.contains("safe-return restore failed"));
        assertEquals("MUTATED:" + INITIAL, h.player.state());
        assertEquals(RecoveryMarker.encode(armed.recordId()), h.player.readMarker());
        RecoveryRecord audit = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RECOVERY_REQUIRED, audit.phase());
        assertTrue(audit.lastError().contains("safe-return"), audit.lastError());
        h.player.failSafeReturn = false;
        h.player.reconnect();
        RecoveryOutcome retried = h.service.recoverOnServerThread(h.player);
        assertEquals(RecoveryStatus.RESTORED_DEGRADED, retried.status());
        assertEquals(INITIAL, h.player.savedStateText());
        assertNull(h.player.savedMarker());
        assertNull(h.player.blockedReason);
        RecoveryRecord done = h.store.delegate.read(armed.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED_DEGRADED, done.phase());
        assertEquals(2, done.restoreAttempts());
        assertTrue(done.lastError().contains("original dimension target unavailable"));
    }

    private static final class QueueExecutor implements Executor {
        private final Deque<Runnable> queue = new ArrayDeque<>();
        @Override public void execute(Runnable command) { queue.addLast(command); }
        void pump() { while (!queue.isEmpty()) queue.removeFirst().run(); }
    }
}
