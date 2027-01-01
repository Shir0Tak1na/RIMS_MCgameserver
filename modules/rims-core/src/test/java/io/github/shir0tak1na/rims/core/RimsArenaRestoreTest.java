package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the pre-arena round trip: {@code join} records once, {@code leave} restores one participant,
 * {@code stop} restores every participant - eliminated spectators included - and the restore order is
 * items first, position second, game mode last.
 */
class RimsArenaRestoreTest {
    private static RimsArenaSnapshotStore.Snapshot<String> snapshot(String payload) {
        return new RimsArenaSnapshotStore.Snapshot<>("minecraft:overworld", 10.0D, 64.0D, -3.0D, 90.0F,
                12.0F, "SURVIVAL", payload);
    }

    private static RimsArenaSnapshotStore<String> storeWith(String... ids) {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        for (String id : ids) {
            store.captureIfAbsent(id, snapshot("items-of-" + id));
        }
        return store;
    }

    /** The restore order is data, so a regression that swaps two steps fails here. */
    @Test
    void theRestoreOrderIsItemsThenPositionThenGameMode() {
        assertEquals(List.of(RimsArenaRestore.Step.ITEMS, RimsArenaRestore.Step.POSITION,
                RimsArenaRestore.Step.GAME_MODE), RimsArenaRestore.RESTORE_ORDER);
    }

    /** {@code /pubbgame leave} before the round: inventory, then place, then mode, and the store is empty. */
    @Test
    void aLeaveRestoresItemsPositionAndGameModeInThatOrder() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.RESTORED, outcome);
        assertEquals(List.of(
                "items:alice:items-of-alice",
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "mode:alice:SURVIVAL"), effects.calls());
        assertEquals(0, store.size());
    }

    /** {@code /pubbgame stop}: every participant - survivors and the eliminated spectators - is restored. */
    @Test
    void aStopRestoresEveryParticipant() {
        RimsArenaSnapshotStore<String> store = storeWith("alice", "bob", "carol");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects()
                .withOnline("alice", "bob", "carol");

        RimsArenaRestore.Summary summary =
                RimsArenaRestore.restoreAll(store, List.of("alice", "bob", "carol"), effects);

        assertEquals(3, summary.restored());
        assertEquals(3, summary.total());
        assertTrue(summary.complete());
        assertEquals(0, store.size());
        assertEquals(9, effects.calls().size());
        assertEquals(List.of(
                "items:alice:items-of-alice", "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "mode:alice:SURVIVAL",
                "items:bob:items-of-bob", "position:bob:minecraft:overworld:10.0,64.0,-3.0",
                "mode:bob:SURVIVAL",
                "items:carol:items-of-carol", "position:carol:minecraft:overworld:10.0,64.0,-3.0",
                "mode:carol:SURVIVAL"), effects.calls());
    }

    /** A participant without a snapshot - a leave without a join, or a second leave - is not an error. */
    @Test
    void aLeaveWithoutASnapshotDoesNotThrow() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.NO_SNAPSHOT, outcome);
        assertTrue(outcome.snapshotMissing());
        assertFalse(outcome.restored());
        assertEquals(List.of(), effects.calls());
        assertEquals(0, restoreAllCount(store, effects).restored());
    }

    private static RimsArenaRestore.Summary restoreAllCount(RimsArenaSnapshotStore<String> store,
            RecordingArenaRestoreEffects effects) {
        return RimsArenaRestore.restoreAll(store, List.of("alice", "bob"), effects);
    }

    /** An offline participant keeps the snapshot: it is the only way back once they reconnect. */
    @Test
    void anOfflineParticipantKeepsTheSnapshot() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects();

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.OFFLINE, outcome);
        assertEquals(List.of(), effects.calls());
        assertTrue(store.contains("alice"));
    }

    /** A failing step is reported as PARTIAL, the other steps still run, and the snapshot is consumed. */
    @Test
    void aFailedStepIsReportedButTheRemainingStepsStillRun() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice")
                .withPositionFailing();

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.PARTIAL, outcome);
        assertEquals(List.of(
                "items:alice:items-of-alice",
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "mode:alice:SURVIVAL"), effects.calls());
        assertEquals(0, store.size());
    }

    /** A stop with one offline participant restores the rest and keeps that one record. */
    @Test
    void aStopRestoresTheOnlineParticipantsAndKeepsTheOfflineOne() {
        RimsArenaSnapshotStore<String> store = storeWith("alice", "bob");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        RimsArenaRestore.Summary summary =
                RimsArenaRestore.restoreAll(store, List.of("alice", "bob"), effects);

        assertEquals(1, summary.restored());
        assertEquals(2, summary.total());
        assertEquals(List.of("bob"), summary.skipped());
        assertFalse(summary.complete());
        assertEquals("restored=1/2 skipped=bob", summary.describe());
        assertEquals(List.of("bob"), store.ids());
    }

    /**
     * A refused arena teleport keeps the snapshot but never empties the backpack, so the saved image is
     * not a second copy: the inventory step must be skipped instead of handing every stack back twice.
     */
    @Test
    void itemsThatWereNeverTakenAreNotRestoredAgain() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", snapshot("items-of-alice").withItemsIsolated(false));
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.RESTORED, outcome);
        assertEquals(List.of(
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "mode:alice:SURVIVAL"), effects.calls());
        assertEquals(0, store.size());
    }

    /** A summary of two participants restored is {@code restored=2/2 skipped=none}. */
    @Test
    void aCompleteSummaryNamesNoSkippedParticipant() {
        RimsArenaSnapshotStore<String> store = storeWith("alice", "bob");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects()
                .withOnline("alice", "bob");

        RimsArenaRestore.Summary summary =
                RimsArenaRestore.restoreAll(store, List.of("alice", "bob"), effects);

        assertTrue(summary.complete());
        assertEquals(List.of(), summary.skipped());
        assertEquals("restored=2/2 skipped=none", summary.describe());
        assertEquals("none", summary.skipList());
    }

    @Test
    void badInputIsRejected() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        assertThrows(NullPointerException.class, () -> RimsArenaRestore.restore(null, "alice", effects));
        assertThrows(NullPointerException.class, () -> RimsArenaRestore.restore(store, null, effects));
        assertThrows(NullPointerException.class, () -> RimsArenaRestore.restore(store, "alice", null));
        assertThrows(NullPointerException.class,
                () -> RimsArenaRestore.restoreAll(store, null, effects));
        assertEquals(List.of(), effects.calls());
        assertEquals(1, store.size());
    }
}
