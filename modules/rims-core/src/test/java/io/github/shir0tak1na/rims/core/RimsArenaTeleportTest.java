package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the teleport verdict and the log line built from it.
 *
 * <p>The failing live behaviour these tests pin: {@code requested ... -> rims:arena at 0, 140, 0}
 * followed by {@code done: now=rims:arena at -319.5, 69, 103.5}. The {@code done} line must always
 * carry the coordinates read back after the attempt, and must admit it when they are not the
 * requested ones yet, instead of repeating the spawn and looking successful.
 */
class RimsArenaTeleportTest {
    /** The elimination park: {@code rims:arena} at {@code 0, 140, 0}. */
    private static final RimsArenaTeleport.Place SPECTATOR_SPAWN =
            new RimsArenaTeleport.Place("rims:arena", 0.0D, 140.0D, 0.0D);

    /** Where the observed player still was: the overworld spot they came from. */
    private static final RimsArenaTeleport.Place LOBBY =
            new RimsArenaTeleport.Place("minecraft:overworld", -319.5D, 69.0D, 103.5D);

    /** A mover that answers with a fixed verdict and reports a fixed place afterwards. */
    private static final class FakeMover implements RimsArenaTeleport.Mover {
        private final boolean accepts;
        private final RimsArenaTeleport.Place after;
        private final boolean throwsOnMove;
        private int attempts;
        private RimsArenaTeleport.Place lastTarget;
        private float lastYaw;
        private float lastPitch;

        FakeMover(boolean accepts, RimsArenaTeleport.Place after) {
            this(accepts, after, false);
        }

        FakeMover(boolean accepts, RimsArenaTeleport.Place after, boolean throwsOnMove) {
            this.accepts = accepts;
            this.after = after;
            this.throwsOnMove = throwsOnMove;
        }

        @Override
        public boolean moveTo(RimsArenaTeleport.Place target, float yaw, float pitch) {
            attempts++;
            lastTarget = target;
            lastYaw = yaw;
            lastPitch = pitch;
            if (throwsOnMove) {
                throw new IllegalStateException("server exploded");
            }
            return accepts;
        }

        @Override
        public RimsArenaTeleport.Place where() {
            return after;
        }
    }

    /** The {@code done} line carries the place read after the move, not the target again. */
    @Test
    void theDoneLineCarriesTheCoordinatesReadAfterTheTeleport() {
        FakeMover mover = new FakeMover(true, SPECTATOR_SPAWN);

        RimsArenaTeleport.Outcome outcome =
                RimsArenaTeleport.attempt("alice", SPECTATOR_SPAWN, 0.0F, 0.0F, mover);

        assertTrue(outcome.moved());
        assertTrue(outcome.positionSettled());
        assertNull(outcome.failure());
        assertEquals("player=alice now=rims:arena at 0.0, 140.0, 0.0", outcome.doneLine());
        assertEquals(1, mover.attempts);
        assertEquals(SPECTATOR_SPAWN, mover.lastTarget);
        assertEquals(0.0F, mover.lastYaw);
        assertEquals(0.0F, mover.lastPitch);
    }

    /**
     * The observed contradiction: the level changed, the coordinates had not. The line must show the
     * place the player was actually at and name the arena as a target only.
     */
    @Test
    void aTeleportThatHasNotMovedThePlayerYetSaysSoInsteadOfContradictingItself() {
        FakeMover mover = new FakeMover(true, LOBBY);

        RimsArenaTeleport.Outcome outcome =
                RimsArenaTeleport.attempt("alice", SPECTATOR_SPAWN, 0.0F, 0.0F, mover);

        assertTrue(outcome.moved());
        assertFalse(outcome.positionSettled());
        assertTrue(outcome.doneLine().startsWith("player=alice now=minecraft:overworld at"),
                outcome.doneLine());
        assertTrue(outcome.doneLine().contains("-319.5, 69.0, 103.5"), outcome.doneLine());
        assertTrue(outcome.doneLine().contains("target rims:arena at 0.0, 140.0, 0.0"),
                outcome.doneLine());
        assertTrue(outcome.doneLine().contains("client acknowledgement"), outcome.doneLine());
    }

    /** A refused teleport is a warning that names the target and where the player still is. */
    @Test
    void aRefusedTeleportNamesThePlaceThePlayerStaysAt() {
        FakeMover mover = new FakeMover(false, LOBBY);

        RimsArenaTeleport.Outcome outcome =
                RimsArenaTeleport.attempt("alice", SPECTATOR_SPAWN, 0.0F, 0.0F, mover);

        assertFalse(outcome.moved());
        assertFalse(outcome.positionSettled());
        assertEquals("the server refused the teleport", outcome.failure());
        assertTrue(outcome.refusedLine().contains("target=rims:arena at 0.0, 140.0, 0.0"),
                outcome.refusedLine());
        assertTrue(outcome.refusedLine().contains("stays at minecraft:overworld at"),
                outcome.refusedLine());
        assertTrue(outcome.refusedLine().contains("-319.5, 69.0, 103.5"), outcome.refusedLine());
    }

    /** A teleport that throws is a refusal, not a crash, and keeps the exception text. */
    @Test
    void aThrowingTeleportIsARefusalNotACrash() {
        FakeMover mover = new FakeMover(false, LOBBY, true);

        RimsArenaTeleport.Outcome outcome =
                RimsArenaTeleport.attempt("alice", SPECTATOR_SPAWN, 0.0F, 0.0F, mover);

        assertFalse(outcome.moved());
        assertTrue(outcome.failure().contains("the teleport threw"), outcome.failure());
        assertTrue(outcome.refusedLine().contains("server exploded"), outcome.refusedLine());
    }

    /** An unloaded arena never even attempts the move, and says why. */
    @Test
    void aTeleportThatWasNeverAttemptedCarriesItsReason() {
        RimsArenaTeleport.Outcome outcome = RimsArenaTeleport.notAttempted("alice",
                SPECTATOR_SPAWN, LOBBY, "the arena dimension is not loaded");

        assertFalse(outcome.moved());
        assertFalse(outcome.positionSettled());
        assertTrue(outcome.refusedLine().contains("the arena dimension is not loaded"),
                outcome.refusedLine());
    }

    /** Two places are the same spot within the tolerance, and not beyond it. */
    @Test
    void twoPlacesAreTheSameSpotWithinTheTolerance() {
        RimsArenaTeleport.Place exact = new RimsArenaTeleport.Place("rims:arena", 0.0D, 100.0D, 0.0D);
        RimsArenaTeleport.Place echoed =
                new RimsArenaTeleport.Place("rims:arena", 0.00001D, 100.0D, 0.0D);
        RimsArenaTeleport.Place elsewhere =
                new RimsArenaTeleport.Place("rims:arena", 0.5D, 100.0D, 0.0D);

        assertTrue(RimsArenaTeleport.samePlace(exact, echoed));
        assertFalse(RimsArenaTeleport.samePlace(exact, elsewhere));
        assertFalse(RimsArenaTeleport.samePlace(exact,
                new RimsArenaTeleport.Place("minecraft:overworld", 0.0D, 100.0D, 0.0D)));
    }
}
