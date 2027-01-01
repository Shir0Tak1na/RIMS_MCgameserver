package io.github.shir0tak1na.rims.core;

import java.util.Objects;

/**
 * Pure orchestration of one arena entry: snapshot first, teleport second, backpack third.
 *
 * <h2>Why this exists as its own class</h2>
 * <p>Two live-server runs lost a whole round's snapshot: the pre-arena record was either never
 * captured or removed again right after a refused teleport, so {@code /pubbgame stop} reported
 * {@code 0 of 2 participant(s) restored} and the players kept their lobby backpacks. The decision
 * that went wrong is not the server API, it is the order of four steps and the answer to 'may this
 * step run?'. Those steps live here, behind {@link Participant}, so a plain JUnit test can pin the
 * order and the two invariants that were violated:</p>
 * <ul>
 *   <li><strong>a backpack is emptied only after a successful teleport</strong>, because a refused
 *       teleport leaves the player in the world they were in and must not take their gear away;</li>
 *   <li><strong>a backpack is never emptied without a snapshot</strong>, because nothing could give
 *       it back at {@code /pubbgame stop}, and a refused teleport therefore keeps both the record and
 *       the items instead of rolling the record back.</li>
 * </ul>
 *
 * <h2>The isolated image is 41 slots</h2>
 * <p>The isolation step empties the same image the snapshot holds - 36 storage slots, 4 armour
 * slots, 1 off-hand - and not a slot more, so what is taken away can always be handed back. The
 * slot model and the three steps over it live in {@link RimsArenaInventory}.</p>
 *
 * <h2>Round state</h2>
 * <p>A participant who joins as a {@code SPECTATOR} - an eliminated player of the previous round, an
 * operator in spectator mode - cannot fight, which is exactly how one real round ended with
 * {@code alive=2} and nobody able to attack. Entering the arena therefore always leaves a participant
 * in {@link #ROUND_GAME_MODE}, and clears the leftover potion effects and fire of the lobby.
 * The origin game mode is recorded before that switch, so the restore still hands back what they
 * arrived as.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Server thread only, like {@link RimsArenaService}.</p>
 */
final class RimsArenaEntry {
    /** The game mode a round is fought in: whatever a participant arrived as, they fight in this. */
    static final String ROUND_GAME_MODE = "SURVIVAL";

    /**
     * The player side of one arena entry.
     *
     * <p>Every method is resolved on the call, so the snapshot and the items it belongs to always
     * describe the same, current player.</p>
     */
    interface Participant {
        /** The dimension the participant is in right now, for the capture log line. */
        String dimensionId();

        /** The current game mode name, e.g. {@code SPECTATOR}. */
        String gameMode();

        /** Whether a pre-arena snapshot is held for this participant. */
        boolean hasSnapshot();

        /** Whether the backpack of this participant was already emptied for this snapshot. */
        boolean itemsIsolated();

        /**
         * Whether a restore of this participant was interrupted after at least one step.
         *
         * <p>That is the one state in which the record no longer describes the whole backpack: the
         * position or part of the items are already back on the player. Entering the arena then would
         * empty that backpack again without the record holding it, and the next restore would hand the
         * same stacks out a second time.</p>
         */
        boolean pendingRestore();

        /** Records the pre-arena state; must be a no-op when one is already held. */
        void capture();

        /** Moves the participant to the arena spawn and reports the server's verdict. */
        boolean moveToArena();

        /** Applies the round game mode. */
        void setGameMode(String mode);

        /** Clears what the lobby left behind: potion effects, fire. */
        void clearResidue();

        /**
         * Empties all {@link RimsArenaInventory#TOTAL_SLOTS} slots for the round: the 36 storage
         * slots and the hotbar, the 4 armour slots and the one off-hand slot.
         *
         * <p>Armour and off-hand belong to the isolation. A participant who keeps a chest plate
         * into the round fights with gear the round never handed out, and because the snapshot
         * always held all 41 slots, {@code /pubbgame stop} would hand that same plate back a second
         * time. An implementation that stops at the storage slots is a bug the entry cannot see,
         * which is why {@link RimsArenaInventory} owns the slot count.</p>
         */
        void clearInventory();

        /** Marks the held snapshot as 'items are in the record, not in the backpack'. */
        void markIsolated();
    }

    /**
     * What one arena entry did, so the caller logs the right line and never has to guess.
     *
     * @param captured whether a new snapshot was recorded by this call
     * @param moved whether the server accepted the teleport into the arena
     * @param cleared whether this call emptied the backpack
     * @param gameModeReset whether the participant had to be switched to {@link #ROUND_GAME_MODE}
     * @param snapshotHeld whether a snapshot is held for the participant after the call
     * @param pendingRestore whether the entry was refused because an interrupted restore still owns
     *        the participant's pre-arena state
     */
    record Result(boolean captured, boolean moved, boolean cleared, boolean gameModeReset,
            boolean snapshotHeld, boolean pendingRestore) {
        Result {
            if (!moved && (cleared || gameModeReset)) {
                throw new IllegalArgumentException(
                        "a refused teleport cannot isolate a backpack or switch a game mode");
            }
            if (cleared && !snapshotHeld) {
                throw new IllegalArgumentException(
                        "an emptied backpack requires a snapshot that can give it back");
            }
            if (pendingRestore && (captured || moved || cleared || gameModeReset)) {
                throw new IllegalArgumentException(
                        "a pending restore refuses the entry before anything is captured or moved");
            }
        }

        /**
         * The same result without the pending-restore flag, the ordinary case.
         *
         * @param captured whether a new snapshot was recorded by this call
         * @param moved whether the server accepted the teleport into the arena
         * @param cleared whether this call emptied the backpack
         * @param gameModeReset whether the participant had to be switched to {@link #ROUND_GAME_MODE}
         * @param snapshotHeld whether a snapshot is held for the participant after the call
         */
        Result(boolean captured, boolean moved, boolean cleared, boolean gameModeReset,
                boolean snapshotHeld) {
            this(captured, moved, cleared, gameModeReset, snapshotHeld, false);
        }

        /** {@code captured=.. moved=.. cleared=.. gameModeReset=.. snapshotHeld=.. pendingRestore=..}. */
        String describe() {
            return "captured=" + captured + " moved=" + moved + " cleared=" + cleared
                    + " gameModeReset=" + gameModeReset + " snapshotHeld=" + snapshotHeld
                    + " pendingRestore=" + pendingRestore;
        }
    }

    private RimsArenaEntry() {
    }

    /**
     * Runs one entry in the only order that cannot lose state: record, move, then isolate.
     *
     * <p>A refused teleport returns immediately with {@code moved=false}, no backpack change and
     * the snapshot left in place - the player is still where they were, so the record is still the
     * truth and must survive for the next attempt or for {@code /pubbgame stop}.</p>
     *
     * <p>A participant whose restore was interrupted after at least one step is refused before
     * anything happens: the record no longer covers the whole backpack, so isolating them again would
     * hand the same stacks out twice on the next restore.</p>
     *
     * @param participant the participant entering the arena
     * @return what the entry did, never {@code null}
     * @throws NullPointerException when {@code participant} is {@code null}
     */
    static Result enter(Participant participant) {
        Objects.requireNonNull(participant, "participant");
        if (participant.pendingRestore()) {
            // The record and the player may both hold part of the same state: finish the restore before
            // this participant can be isolated again.
            return new Result(false, false, false, false, participant.hasSnapshot(), true);
        }
        boolean captured = false;
        if (!participant.hasSnapshot()) {
            participant.capture();
            captured = true;
        }
        if (!participant.moveToArena()) {
            // Keep the record and the backpack: nothing was isolated, so nothing may be restored later,
            // and the snapshot is still the state the player is actually in.
            return new Result(captured, false, false, false, participant.hasSnapshot());
        }
        boolean gameModeReset = false;
        if (!ROUND_GAME_MODE.equals(participant.gameMode())) {
            participant.setGameMode(ROUND_GAME_MODE);
            gameModeReset = true;
        }
        participant.clearResidue();
        if (!participant.hasSnapshot()) {
            // No record, no way back: whatever is left in the backpack stays with the player.
            return new Result(captured, true, false, gameModeReset, false);
        }
        if (participant.itemsIsolated()) {
            // A repeated join of a participant who is already in the round: never empty twice.
            return new Result(captured, true, false, gameModeReset, true);
        }
        participant.clearInventory();
        participant.markIsolated();
        return new Result(captured, true, true, gameModeReset, true);
    }
}
