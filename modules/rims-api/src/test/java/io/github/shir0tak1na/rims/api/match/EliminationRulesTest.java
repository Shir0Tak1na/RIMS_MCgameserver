package io.github.shir0tak1na.rims.api.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the legacy death gate of {@code pubb:game/check.mcfunction}: the {@code rims_death >= 1 &&
 * alive} branch only eliminates a participant while the round is in {@code state matches 4..}, so
 * the whole 8 x 2 x 2 state/participant/alive matrix is pinned here.
 */
class EliminationRulesTest {
    @Test
    void theLegacyPhaseGateRejectsEveryLobbyStateAndAcceptsThePlayingRange() {
        for (MatchState state : MatchState.values()) {
            boolean playing = state.code() >= MatchState.RUNNING.code();
            assertEquals(playing, EliminationRules.shouldEliminate(state, true, true), state.name());
        }
        for (MatchState lobby : new MatchState[] {MatchState.IDLE, MatchState.CLEARING,
                MatchState.BUILDING, MatchState.AIRDROP}) {
            assertFalse(EliminationRules.shouldEliminate(lobby, true, true), lobby.name());
        }
        for (MatchState playing : new MatchState[] {MatchState.RUNNING, MatchState.FINAL,
                MatchState.SETTLE, MatchState.DEATHMATCH}) {
            assertTrue(EliminationRules.shouldEliminate(playing, true, true), playing.name());
        }
    }

    @Test
    void theWholeStateParticipantAliveMatrixIsPinned() {
        int checked = 0;
        for (MatchState state : MatchState.values()) {
            for (boolean participant : new boolean[] {false, true}) {
                for (boolean alive : new boolean[] {false, true}) {
                    boolean expected = state.code() >= 4 && participant && alive;
                    assertEquals(expected, EliminationRules.shouldEliminate(state, participant, alive),
                            state.name() + " participant=" + participant + " alive=" + alive);
                    checked++;
                }
            }
        }
        assertEquals(32, checked);
    }

    @Test
    void aNonParticipantOrAnAlreadyEliminatedPlayerIsNeverEliminated() {
        assertFalse(EliminationRules.shouldEliminate(MatchState.RUNNING, false, true));
        assertFalse(EliminationRules.shouldEliminate(MatchState.RUNNING, true, false));
        assertFalse(EliminationRules.shouldEliminate(MatchState.RUNNING, false, false));
        assertTrue(EliminationRules.shouldEliminate(MatchState.RUNNING, true, true));
    }

    @Test
    void theRosterOverloadReadsBothRosterFacts() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        assertTrue(EliminationRules.shouldEliminate(MatchState.RUNNING, roster, "alice"));
        assertFalse(EliminationRules.shouldEliminate(MatchState.RUNNING, roster, "bob"));
        assertFalse(EliminationRules.shouldEliminate(MatchState.RUNNING, roster, "carol"));
        assertFalse(EliminationRules.shouldEliminate(MatchState.AIRDROP, roster, "alice"));
        assertTrue(EliminationRules.shouldEliminate(MatchState.DEATHMATCH, roster, "alice"));
    }

    @Test
    void nullArgumentsAreRejectedBeforeAnyDecision() {
        assertThrows(NullPointerException.class,
                () -> EliminationRules.shouldEliminate(null, true, true));
        assertThrows(NullPointerException.class,
                () -> EliminationRules.shouldEliminate(MatchState.RUNNING, (MatchRoster) null, "alice"));
        assertThrows(NullPointerException.class,
                () -> EliminationRules.shouldEliminate(MatchState.RUNNING, new MatchRoster(), null));
        assertThrows(IllegalArgumentException.class,
                () -> EliminationRules.shouldEliminate(MatchState.RUNNING, new MatchRoster(), " "));
    }
}
