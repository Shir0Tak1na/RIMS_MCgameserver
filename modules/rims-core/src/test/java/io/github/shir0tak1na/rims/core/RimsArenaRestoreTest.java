package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the pre-arena round trip: {@code join} records once, {@code leave} restores one participant,
 * {@code stop} restores every participant - eliminated spectators included - and the restore runs
 * position first, items second, game mode last.
 *
 * <p>The order test is the one that pins the arena-overflow defect: restoring the items first put
 * every stack that no longer fitted into {@code rims:arena}, where the {@code resetArena} of the very
 * {@code stop} that restored them deleted it. The resume tests pin the other half: a step that fails
 * keeps the snapshot and its marks, so a retry finishes the restore instead of handing the saved
 * stacks out a second time.</p>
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

    /**
     * The restore order is data, so a regression that swaps two steps fails here. The purge sits
     * between the teleport and the item restore, which is the D-01 rule: the round's loot is
     * discarded at the origin before the saved image is handed back.
     */
    @Test
    void theRestoreOrderIsPositionThenPurgeThenItemsThenGameMode() {
        assertEquals(List.of(RimsArenaRestore.Step.POSITION, RimsArenaRestore.Step.PURGE,
                RimsArenaRestore.Step.ITEMS, RimsArenaRestore.Step.GAME_MODE),
                RimsArenaRestore.RESTORE_ORDER);
    }

    /** {@code /pubbgame leave} before the round: place, then inventory, then mode, and the store is empty. */
    @Test
    void aLeaveRestoresPositionItemsAndGameModeInThatOrder() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.RESTORED, outcome);
        assertEquals(List.of(
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "purge:alice",
                "items:alice:items-of-alice",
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
        assertEquals(12, effects.calls().size());
        assertEquals(List.of(
                "position:alice:minecraft:overworld:10.0,64.0,-3.0", "purge:alice",
                "items:alice:items-of-alice", "mode:alice:SURVIVAL",
                "position:bob:minecraft:overworld:10.0,64.0,-3.0", "purge:bob",
                "items:bob:items-of-bob", "mode:bob:SURVIVAL",
                "position:carol:minecraft:overworld:10.0,64.0,-3.0", "purge:carol",
                "items:carol:items-of-carol", "mode:carol:SURVIVAL"), effects.calls());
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

    /**
     * A participant who cannot take the state back - dead, on the death screen - keeps the snapshot
     * instead of having it written into a body the respawn is about to replace.
     */
    @Test
    void aParticipantThatCannotTakeTheStateBackYetKeepsTheSnapshot() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice")
                .withUnrestorable("alice");

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.DEFERRED, outcome);
        assertTrue(outcome.retryable());
        assertEquals(List.of(), effects.calls());
        assertTrue(store.contains("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.ISOLATED, store.phase("alice").orElseThrow());
    }

    /**
     * A failed position step stops the chain: the items must not come back into an arena world, and
     * the snapshot stays with the marks it has.
     */
    @Test
    void aFailedPositionStepKeepsTheSnapshotAndNeverTouchesTheItems() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice")
                .withPositionFailing();

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", effects);

        assertEquals(RimsArenaRestore.Outcome.PARTIAL, outcome);
        assertTrue(outcome.retryable());
        assertEquals(List.of("position:alice:minecraft:overworld:10.0,64.0,-3.0"), effects.calls());
        assertTrue(store.contains("alice"));
        // Nothing was applied, so the record is still exactly what the arena took: items in the record.
        assertTrue(store.itemsIsolated("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.ISOLATED, store.phase("alice").orElseThrow());
    }

    /**
     * The resume rule: a restore that already handed the items back must not hand them back a second
     * time when the last step is retried.
     */
    @Test
    void aRetryResumesAfterTheLastSuccessfulStepAndNeverRepeatsTheItems() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice")
                .withGameModeFailing();

        assertEquals(RimsArenaRestore.Outcome.PARTIAL,
                RimsArenaRestore.restore(store, "alice", effects));
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORING, store.phase("alice").orElseThrow());
        assertTrue(store.restorePending("alice"));
        assertEquals(List.of(
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "purge:alice",
                "items:alice:items-of-alice",
                "mode:alice:SURVIVAL"), effects.calls());

        RecordingArenaRestoreEffects retry = new RecordingArenaRestoreEffects().withOnline("alice");
        assertEquals(RimsArenaRestore.Outcome.RESTORED, RimsArenaRestore.restore(store, "alice", retry));
        assertEquals(List.of("mode:alice:SURVIVAL"), retry.calls());
        assertEquals(0, store.size());
    }

    /**
     * A failed item step is marked as far as it got: the purge already happened, so the retry hands
     * the saved stacks back without discarding what the participant picked up at the origin in the
     * meantime.
     */
    @Test
    void aFailedItemStepDoesNotPurgeTheBackpackTwice() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects failing = new RecordingArenaRestoreEffects().withOnline("alice")
                .withItemsFailing();

        assertEquals(RimsArenaRestore.Outcome.PARTIAL,
                RimsArenaRestore.restore(store, "alice", failing));
        assertEquals(List.of(
                "position:alice:minecraft:overworld:10.0,64.0,-3.0",
                "purge:alice",
                "items:alice:items-of-alice"), failing.calls());
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORING, store.phase("alice").orElseThrow());
        assertTrue(store.itemsIsolated("alice"));

        RecordingArenaRestoreEffects retry = new RecordingArenaRestoreEffects().withOnline("alice");
        assertEquals(RimsArenaRestore.Outcome.RESTORED, RimsArenaRestore.restore(store, "alice", retry));
        assertEquals(List.of("items:alice:items-of-alice", "mode:alice:SURVIVAL"), retry.calls());
        assertEquals(0, store.size());
    }

    /**
     * D-01 in one assertion: for a record the round isolated, the match backpack is discarded before
     * the saved image is handed back, so no round loot can leave the arena.
     */
    @Test
    void theMatchBackpackIsDiscardedBeforeTheSavedImageComesBack() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        RecordingArenaRestoreEffects effects = new RecordingArenaRestoreEffects().withOnline("alice");

        assertEquals(RimsArenaRestore.Outcome.RESTORED,
                RimsArenaRestore.restore(store, "alice", effects));

        List<String> calls = effects.calls();
        int purge = calls.indexOf("purge:alice");
        int items = calls.indexOf("items:alice:items-of-alice");
        assertTrue(purge > 0, calls.toString());
        assertTrue(purge < items, "the purge must run before the saved image: " + calls);
    }

    /** Two overlapping restores of one participant: the second is refused, never applied twice. */
    @Test
    void anOverlappingRestoreOfTheSameParticipantIsRefused() {
        RimsArenaSnapshotStore<String> store = storeWith("alice");
        List<RimsArenaRestore.Outcome> nested = new ArrayList<>();
        RecordingArenaRestoreEffects inner = new RecordingArenaRestoreEffects().withOnline("alice");
        RimsArenaRestore.Effects<String> reentrant = new RimsArenaRestore.Effects<>() {
            @Override
            public boolean online(String id) {
                return inner.online(id);
            }

            @Override
            public boolean restorable(String id) {
                return inner.restorable(id);
            }

            @Override
            public boolean purgeItems(String id) {
                return inner.purgeItems(id);
            }

            @Override
            public boolean restoreItems(String id, String items) {
                return inner.restoreItems(id, items);
            }

            @Override
            public boolean restorePosition(String id, String dimensionId, double x, double y, double z,
                    float yaw, float pitch) {
                nested.add(RimsArenaRestore.restore(store, id, inner));
                return true;
            }

            @Override
            public boolean restoreGameMode(String id, String gameMode) {
                return inner.restoreGameMode(id, gameMode);
            }
        };

        RimsArenaRestore.Outcome outcome = RimsArenaRestore.restore(store, "alice", reentrant);

        assertEquals(RimsArenaRestore.Outcome.RESTORED, outcome);
        assertEquals(List.of(RimsArenaRestore.Outcome.BUSY), nested);
        assertEquals(List.of("purge:alice", "items:alice:items-of-alice", "mode:alice:SURVIVAL"),
                inner.calls());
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
