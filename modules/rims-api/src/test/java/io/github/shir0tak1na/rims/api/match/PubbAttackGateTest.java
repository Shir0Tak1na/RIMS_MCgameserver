package io.github.shir0tak1na.rims.api.match;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the interference-weapon gate: a tool only fires between two alive participants inside the
 * arena once the round is playing, and every other combination is a silent plain hit.
 */
class PubbAttackGateTest {
    /** The one accepted combination: playing phase and all six player facts true. */
    @Test
    void aRunningRoundBetweenTwoAliveArenaParticipantsAllowsTheHit() {
        assertTrue(PubbAttackGate.allows(MatchState.RUNNING, true, true, true, true, true, true));
    }

    /** The eight-combination matrix: every refused side flag turns the hit into a plain hit. */
    @Test
    void everyRefusedConditionBlocksTheHit() {
        // 1. fully allowed.
        assertTrue(PubbAttackGate.allows(MatchState.RUNNING, true, true, true, true, true, true),
                "running round, both sides alive participants in the arena");
        // 2. the attacker never joined the round.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, false, true, true, true, true, true),
                "attacker is not a participant");
        // 3. the attacker was already eliminated.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, true, false, true, true, true, true),
                "attacker is eliminated");
        // 4. the attacker swings from another dimension.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, true, true, false, true, true, true),
                "attacker is outside the arena");
        // 5. the victim never joined the round.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, true, true, true, false, true, true),
                "target is not a participant");
        // 6. the victim is an eliminated spectator.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, true, true, true, true, false, true),
                "target is eliminated");
        // 7. the victim stands outside the arena.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, true, true, true, true, true, false),
                "target is outside the arena");
        // 8. nothing holds.
        assertFalse(PubbAttackGate.allows(MatchState.RUNNING, false, false, false, false, false, false),
                "no condition holds");
    }

    /** {@code state matches 4..}: every state below RUNNING refuses, even when every player fact holds. */
    @Test
    void everyLobbyBuildAndDropStateRefusesTheHit() {
        for (MatchState state : new MatchState[] {
                MatchState.IDLE, MatchState.CLEARING, MatchState.BUILDING, MatchState.AIRDROP}) {
            assertFalse(PubbAttackGate.allows(state, true, true, true, true, true, true), state.name());
            assertFalse(PubbAttackGate.attackerAllowed(state, true, true, true), state.name());
            assertFalse(PubbAttackGate.targetAllowed(state, true, true, true), state.name());
        }
    }

    /** {@code state matches 4..} is open ended: the legacy range also covers the decided and sudden-death states. */
    @Test
    void everyPlayingPhaseAllowsTheHit() {
        for (MatchState state : new MatchState[] {
                MatchState.RUNNING, MatchState.FINAL, MatchState.SETTLE, MatchState.DEATHMATCH}) {
            assertTrue(PubbAttackGate.allows(state, true, true, true, true, true, true), state.name());
        }
    }

    /** The two halves are the same rule, and {@code allows} is exactly their conjunction. */
    @Test
    void theTwoHalvesMatchTheCombinedGate() {
        for (MatchState state : MatchState.values()) {
            for (boolean participant : new boolean[] {true, false}) {
                for (boolean alive : new boolean[] {true, false}) {
                    for (boolean inArena : new boolean[] {true, false}) {
                        boolean half = PubbAttackGate.attackerAllowed(state, participant, alive, inArena);
                        assertTrue(half == PubbAttackGate.targetAllowed(state, participant, alive, inArena),
                                state.name());
                        assertTrue(half == PubbAttackGate.allows(state, participant, alive, inArena,
                                participant, alive, inArena), state.name());
                    }
                }
            }
        }
    }

    @Test
    void aNullStateIsRejected() {
        assertThrows(NullPointerException.class,
                () -> PubbAttackGate.allows(null, true, true, true, true, true, true));
        assertThrows(NullPointerException.class,
                () -> PubbAttackGate.attackerAllowed(null, true, true, true));
        assertThrows(NullPointerException.class,
                () -> PubbAttackGate.targetAllowed(null, true, true, true));
    }
}
