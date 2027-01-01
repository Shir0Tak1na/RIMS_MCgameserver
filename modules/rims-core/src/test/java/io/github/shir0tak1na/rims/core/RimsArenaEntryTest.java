package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the order of one arena entry: snapshot, teleport, isolation.
 *
 * <p>Both live-server defects these tests pin are order defects. A {@code /pubbgame join} that
 * emptied a backpack after a refused teleport lost the gear; a join that was skipped because the
 * player already stood in the arena lost the whole snapshot, so {@code /pubbgame stop} reported
 * {@code 0 of 2 participant(s) restored}. The two rules - never isolate before a successful move,
 * never isolate without a record - are asserted here, and so is the {@code SPECTATOR} round state.
 */
class RimsArenaEntryTest {

    /** A participant with nothing but counters; every call is recorded in {@code calls}. */
    private static final class FakeParticipant implements RimsArenaEntry.Participant {
        private final List<String> calls = new ArrayList<>();
        private boolean snapshot;
        private boolean isolated;
        private String currentGameMode = "SURVIVAL";
        private boolean accepts = true;
        private boolean captureWorks = true;
        private boolean pendingRestore;
        private int items = 3;

        FakeParticipant withSnapshot(boolean held) {
            snapshot = held;
            return this;
        }

        FakeParticipant withIsolated(boolean taken) {
            isolated = taken;
            return this;
        }

        FakeParticipant withGameMode(String mode) {
            currentGameMode = mode;
            return this;
        }

        FakeParticipant refusingTeleport() {
            accepts = false;
            return this;
        }

        FakeParticipant whereCaptureFails() {
            captureWorks = false;
            return this;
        }

        FakeParticipant withPendingRestore() {
            pendingRestore = true;
            return this;
        }

        int items() {
            return items;
        }

        @Override
        public String dimensionId() {
            return "minecraft:overworld";
        }

        @Override
        public String gameMode() {
            return currentGameMode;
        }

        @Override
        public boolean hasSnapshot() {
            return snapshot;
        }

        @Override
        public boolean itemsIsolated() {
            return isolated;
        }

        @Override
        public boolean pendingRestore() {
            return pendingRestore;
        }

        @Override
        public void capture() {
            calls.add("capture");
            if (captureWorks) {
                snapshot = true;
            }
        }

        @Override
        public boolean moveToArena() {
            calls.add("move");
            return accepts;
        }

        @Override
        public void setGameMode(String mode) {
            calls.add("mode:" + mode);
            currentGameMode = mode;
        }

        @Override
        public void clearResidue() {
            calls.add("residue");
        }

        @Override
        public void clearInventory() {
            calls.add("clear");
            items = 0;
        }

        @Override
        public void markIsolated() {
            calls.add("mark");
            isolated = true;
        }
    }

    /** A refused teleport keeps the snapshot and the backpack: nothing was isolated. */
    @Test
    void aRefusedTeleportKeepsTheSnapshotAndTheBackpack() {
        FakeParticipant participant = new FakeParticipant().refusingTeleport();

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertTrue(result.captured());
        assertFalse(result.moved());
        assertFalse(result.cleared());
        assertFalse(result.gameModeReset());
        assertTrue(result.snapshotHeld());
        assertTrue(participant.hasSnapshot());
        assertEquals(3, participant.items());
        assertEquals(List.of("capture", "move"), participant.calls);
    }

    /** A successful teleport is what empties the backpack, once, after the move. */
    @Test
    void aSuccessfulTeleportEmptiesTheBackpackAfterTheMove() {
        FakeParticipant participant = new FakeParticipant();

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertTrue(result.captured());
        assertTrue(result.moved());
        assertTrue(result.cleared());
        assertTrue(result.snapshotHeld());
        assertEquals(0, participant.items());
        assertTrue(participant.itemsIsolated());
        assertEquals(List.of("capture", "move", "residue", "clear", "mark"), participant.calls);
        assertTrue(result.describe().contains("cleared=true"), result.describe());
    }

    /** A spectator joins as a fighter: the round game mode replaces the lobby one. */
    @Test
    void aSpectatorJoiningIsSwitchedToSurvival() {
        FakeParticipant participant = new FakeParticipant().withGameMode("SPECTATOR");

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertTrue(result.gameModeReset());
        assertEquals("SURVIVAL", participant.gameMode());
        assertTrue(participant.calls.contains("mode:SURVIVAL"), participant.calls.toString());
        assertTrue(participant.calls.contains("residue"), participant.calls.toString());
    }

    /** A participant who already fights in survival keeps the mode and is not switched again. */
    @Test
    void aSurvivalParticipantIsNotSwitchedAgain() {
        FakeParticipant participant = new FakeParticipant();

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertFalse(result.gameModeReset());
        assertFalse(participant.calls.stream().anyMatch(call -> call.startsWith("mode:")));
        assertTrue(participant.calls.contains("residue"), participant.calls.toString());
    }

    /** A repeated join of an already isolated participant never empties the backpack again. */
    @Test
    void aSecondJoinOfAnAlreadyIsolatedParticipantDoesNotEmptyAgain() {
        FakeParticipant participant = new FakeParticipant().withSnapshot(true).withIsolated(true);

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertFalse(result.captured());
        assertTrue(result.moved());
        assertFalse(result.cleared());
        assertTrue(result.snapshotHeld());
        assertEquals(List.of("move", "residue"), participant.calls);
    }

    /** A snapshot that could not be recorded must not be followed by an emptied backpack. */
    @Test
    void aParticipantWithoutASnapshotKeepsTheBackpack() {
        FakeParticipant participant = new FakeParticipant().whereCaptureFails();

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertTrue(result.captured());
        assertTrue(result.moved());
        assertFalse(result.cleared());
        assertFalse(result.snapshotHeld());
        assertEquals(3, participant.items());
        assertFalse(participant.calls.contains("clear"), participant.calls.toString());
    }

    /**
     * An interrupted restore owns the participant: the record and the player may both hold part of
     * the same state, so the entry is refused before anything is captured, moved or cleared.
     */
    @Test
    void aParticipantWithAPendingRestoreIsNotLetIn() {
        FakeParticipant participant = new FakeParticipant().withSnapshot(true)
                .withPendingRestore();

        RimsArenaEntry.Result result = RimsArenaEntry.enter(participant);

        assertTrue(result.pendingRestore());
        assertFalse(result.captured());
        assertFalse(result.moved());
        assertFalse(result.cleared());
        assertFalse(result.gameModeReset());
        assertTrue(result.snapshotHeld());
        assertEquals(List.of(), participant.calls);
        assertEquals(3, participant.items());
        assertTrue(result.describe().contains("pendingRestore=true"), result.describe());
    }

    /** The result record refuses states that could only come from a bug. */
    @Test
    void impossibleResultsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaEntry.Result(false, false, true, false, true));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaEntry.Result(true, false, false, true, true));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaEntry.Result(true, true, true, false, false));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaEntry.Result(true, false, false, false, true, true));
        assertThrows(NullPointerException.class, () -> RimsArenaEntry.enter(null));
    }
}
