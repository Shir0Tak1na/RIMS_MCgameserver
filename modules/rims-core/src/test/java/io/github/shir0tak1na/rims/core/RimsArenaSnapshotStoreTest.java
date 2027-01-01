package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the memory half of the arena round trip: one snapshot per player, first one wins, removal
 * consumes it, and the placement rule that decides between the original slot, any free slot and a
 * drop.
 */
class RimsArenaSnapshotStoreTest {
    private static RimsArenaSnapshotStore.Snapshot<String> snapshot(String dimensionId, double x) {
        return new RimsArenaSnapshotStore.Snapshot<>(dimensionId, x, 64.0D, 12.5D, 90.0F, 12.0F,
                "SURVIVAL", "items@" + x);
    }

    /** A real inventory image is 36 storage + 4 armour + 1 off-hand slots. */
    @Test
    void aSnapshotCoversTheWholePlayerInventory() {
        assertEquals(41, RimsArenaSnapshotStore.TOTAL_SLOTS);
        assertEquals(36, RimsArenaSnapshotStore.STORAGE_SLOTS);
        assertEquals(4, RimsArenaSnapshotStore.ARMOR_SLOTS);
        assertEquals(1, RimsArenaSnapshotStore.OFFHAND_SLOTS);
    }

    /** {@code join} records once: the first capture succeeds and the store remembers the player. */
    @Test
    void aJoinRecordsExactlyOneSnapshot() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();

        assertTrue(store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D)));

        assertEquals(1, store.size());
        assertTrue(store.contains("alice"));
        assertEquals(List.of("alice"), store.ids());
        assertEquals("minecraft:overworld", store.snapshot("alice").orElseThrow().dimensionId());
        assertEquals("items@10.0", store.snapshot("alice").orElseThrow().payload());
    }

    /** A repeated {@code join} - or a {@code go} that moves an already-recorded participant - never overwrites the origin. */
    @Test
    void aRepeatedJoinNeverOverwritesTheOrigin() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D));

        assertFalse(store.captureIfAbsent("alice", snapshot("rims:arena", 0.0D)));

        assertEquals(1, store.size());
        assertEquals("minecraft:overworld", store.snapshot("alice").orElseThrow().dimensionId());
        assertEquals(10.0D, store.snapshot("alice").orElseThrow().x());
    }

    /** A restore takes the snapshot out, so a second {@code leave} cannot re-apply an old inventory. */
    @Test
    void removingASnapshotConsumesIt() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D));

        assertEquals("items@10.0", store.remove("alice").orElseThrow().payload());

        assertTrue(store.remove("alice").isEmpty());
        assertFalse(store.contains("alice"));
        assertEquals(0, store.size());
    }

    /** Several players keep their capture order, so a stop restores them in roster order. */
    @Test
    void idsFollowCaptureOrderAndClearForgetsEverything() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("bob", snapshot("minecraft:overworld", 1.0D));
        store.captureIfAbsent("alice", snapshot("minecraft:the_nether", 2.0D));

        assertEquals(List.of("bob", "alice"), store.ids());

        store.clear();

        assertEquals(List.of(), store.ids());
        assertEquals(0, store.size());
    }

    /**
     * The isolation flag records what happened, not what was intended: a fresh capture has the
     * backpack on the player, and only an explicit mark says the items are safely in the record.
     */
    @Test
    void aFreshSnapshotIsNotIsolatedUntilItIsMarked() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        // The live capture hands over the whole backpack, so its record starts out not isolated.
        store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D).withItemsIsolated(false));

        assertFalse(store.itemsIsolated("alice"));
        assertTrue(store.markItemsIsolated("alice"));
        assertTrue(store.itemsIsolated("alice"));
        assertTrue(store.contains("alice"));
        // A second mark changes nothing and a player without a snapshot is never 'isolated'.
        assertFalse(store.markItemsIsolated("alice"));
        assertFalse(store.markItemsIsolated("bob"));
        assertFalse(store.itemsIsolated("bob"));
    }

    /** A free original slot wins, then any free slot, and only a full inventory drops the stack. */
    @Test
    void thePlacementRulePrefersTheOriginalSlotThenAnyFreeSlotThenADrop() {
        assertEquals(RimsArenaSnapshotStore.ItemPlacement.ORIGINAL_SLOT,
                RimsArenaSnapshotStore.placementFor(true, true));
        assertEquals(RimsArenaSnapshotStore.ItemPlacement.ORIGINAL_SLOT,
                RimsArenaSnapshotStore.placementFor(true, false));
        assertEquals(RimsArenaSnapshotStore.ItemPlacement.OTHER_SLOT,
                RimsArenaSnapshotStore.placementFor(false, true));
        // The inventory is full: the saved stack is dropped into the world and the restore warns.
        assertEquals(RimsArenaSnapshotStore.ItemPlacement.DROP,
                RimsArenaSnapshotStore.placementFor(false, false));
    }

    /**
     * Restore progress is the resume contract: each step is marked when it succeeds, the item flag
     * flips back when the saved stacks are on the player, and the phase names what is left to do.
     */
    @Test
    void eachRestoreStepIsMarkedOnTheHeldRecord() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D));

        assertEquals(RimsArenaSnapshotStore.Phase.ISOLATED, store.phase("alice").orElseThrow());
        assertFalse(store.restorePending("alice"));

        assertTrue(store.markPositionRestored("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORING, store.phase("alice").orElseThrow());
        assertTrue(store.restorePending("alice"));
        // A second mark of the same step changes nothing and reports it.
        assertFalse(store.markPositionRestored("alice"));

        // D-01: the match backpack is discarded before the saved image comes back.
        assertTrue(store.markItemsPurged("alice"));
        assertFalse(store.markItemsPurged("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORING, store.phase("alice").orElseThrow());
        assertTrue(store.snapshot("alice").orElseThrow().itemsPurged());

        assertTrue(store.markItemsRestored("alice"));
        assertFalse(store.itemsIsolated("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORING, store.phase("alice").orElseThrow());

        assertTrue(store.markGameModeRestored("alice"));
        assertEquals(RimsArenaSnapshotStore.Phase.RESTORED, store.phase("alice").orElseThrow());
        assertFalse(store.restorePending("alice"));
        assertTrue(store.contains("alice"));
    }

    /** A record whose backpack was never taken is captured, not isolated, and has nothing to resume. */
    @Test
    void aRecordThatNeverTookTheBackpackIsCaptured() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", snapshot("minecraft:overworld", 10.0D).withItemsIsolated(false));

        assertEquals(RimsArenaSnapshotStore.Phase.CAPTURED, store.phase("alice").orElseThrow());
        assertFalse(store.restorePending("alice"));
        assertFalse(store.markItemsRestored("alice"));
        assertFalse(store.snapshot("alice").orElseThrow().itemsPurged());
        // A participant without a record has no phase at all.
        assertEquals(java.util.Optional.empty(), store.phase("bob"));
    }

    /** A record is filed with the player UUID, so a renamed player is found again (A-06). */
    @Test
    void aRecordIsFiledWithItsPlayerUuid() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", "uuid-alice", snapshot("minecraft:overworld", 10.0D));

        assertEquals("uuid-alice", store.uuidOf("alice").orElseThrow());
        assertEquals("alice", store.idForUuid("uuid-alice").orElseThrow());
        assertEquals("alice", store.idForUuid("UUID-ALICE").orElseThrow());
        assertEquals(Optional.empty(), store.idForUuid("uuid-bob"));
        assertEquals(Optional.empty(), store.idForUuid(null));
        assertEquals(Optional.empty(), store.uuidOf("bob"));
    }

    /** A rename moves the record instead of leaving an orphan next to a new one. */
    @Test
    void aRenameRefilesTheHeldRecord() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        store.captureIfAbsent("alice", "uuid-alice", snapshot("minecraft:overworld", 10.0D));

        assertTrue(store.rekey("alice", "alice2"));

        assertEquals(List.of("alice2"), store.ids());
        assertFalse(store.contains("alice"));
        assertEquals("alice2", store.idForUuid("uuid-alice").orElseThrow());
        assertFalse(store.rekey("alice", "alice3"), "nothing is filed under the old id anymore");
        assertFalse(store.rekey("alice2", "alice2"));
        // A record is never overwritten by a rename.
        store.captureIfAbsent("bob", snapshot("minecraft:overworld", 1.0D));
        assertFalse(store.rekey("alice2", "bob"));
        assertTrue(store.contains("alice2"));
    }

    /** The change listener is what persists the records, so every mutation has to reach it. */
    @Test
    void everyMutationTellsTheChangeListener() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        int[] changes = {0};
        store.onChanged(() -> changes[0]++);

        store.captureIfAbsent("alice", "uuid-alice",
                snapshot("minecraft:overworld", 10.0D).withItemsIsolated(false));
        assertEquals(1, changes[0]);
        assertTrue(store.markItemsIsolated("alice"));
        assertEquals(2, changes[0]);
        assertTrue(store.markPositionRestored("alice"));
        assertTrue(store.markItemsPurged("alice"));
        assertTrue(store.markItemsRestored("alice"));
        assertTrue(store.markGameModeRestored("alice"));
        assertEquals(6, changes[0]);
        // Marking the same step again changes nothing, so it must not write.
        assertFalse(store.markPositionRestored("alice"));
        assertEquals(6, changes[0]);
        assertTrue(store.rekey("alice", "alice2"));
        assertEquals(7, changes[0]);
        assertTrue(store.remove("alice2").isPresent());
        assertEquals(8, changes[0]);
        assertTrue(store.remove("alice2").isEmpty());
        assertEquals(8, changes[0], "a miss must not write");
        store.clear();
        assertEquals(9, changes[0]);
    }

    @Test
    void badInputIsRejected() {
        RimsArenaSnapshotStore<String> store = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotStore.Snapshot<String> held = snapshot("minecraft:overworld", 10.0D);

        assertThrows(NullPointerException.class, () -> store.captureIfAbsent(null, held));
        assertThrows(NullPointerException.class, () -> store.captureIfAbsent("alice", null));
        assertThrows(IllegalArgumentException.class, () -> store.captureIfAbsent(" ", held));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaSnapshotStore.Snapshot<>(" ", 0.0D, 0.0D, 0.0D, 0.0F, 0.0F, "SURVIVAL", "x"));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaSnapshotStore.Snapshot<>("minecraft:overworld", Double.NaN, 0.0D, 0.0D,
                        0.0F, 0.0F, "SURVIVAL", "x"));
        assertEquals(0, store.size());
    }
}
