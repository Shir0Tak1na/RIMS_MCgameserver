package io.github.shir0tak1na.rims.api.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the legacy {@code check.mcfunction} bookkeeping: the two counters, the idempotent join, the
 * immutable views and the win / draw decision.
 */
class MatchRosterTest {
    @Test
    void joinRegistersOneParticipantOnce() {
        MatchRoster roster = new MatchRoster();

        assertTrue(roster.join("alice"));
        assertFalse(roster.join("alice"));
        assertEquals(1, roster.matchPlayers());
        assertEquals(1, roster.aliveCount());
        assertEquals(List.of("alice"), roster.ids());
        assertEquals(List.of("alice"), roster.aliveIds());

        assertTrue(roster.join("bob"));
        assertEquals(2, roster.matchPlayers());
        assertEquals(2, roster.aliveCount());
        assertEquals(List.of("alice", "bob"), roster.aliveIds());
    }

    @Test
    void repeatedJoinNeverRevivesAnEliminatedParticipant() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");

        assertTrue(roster.eliminate("alice"));
        assertFalse(roster.join("alice"));

        assertEquals(2, roster.matchPlayers());
        assertEquals(1, roster.aliveCount());
        assertEquals(List.of("bob"), roster.aliveIds());
    }

    @Test
    void eliminateOnlyDropsTheSurvivorCount() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");

        assertTrue(roster.eliminate("alice"));
        assertEquals(2, roster.matchPlayers());
        assertEquals(1, roster.aliveCount());
        assertEquals(List.of("alice", "bob"), roster.ids());
        assertFalse(roster.eliminate("alice"));
        assertFalse(roster.eliminate("carol"));
    }

    @Test
    void participantAndAliveQueriesMirrorTheTwoSets() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        assertTrue(roster.isParticipant("alice"));
        assertTrue(roster.isParticipant("bob"));
        assertFalse(roster.isParticipant("carol"));
        assertTrue(roster.isAlive("alice"));
        assertFalse(roster.isAlive("bob"));
        assertFalse(roster.isAlive("carol"));
        assertThrows(NullPointerException.class, () -> roster.isParticipant(null));
        assertThrows(NullPointerException.class, () -> roster.isAlive(null));
        assertThrows(IllegalArgumentException.class, () -> roster.isAlive(" "));
    }

    @Test
    void leaveRemovesTheParticipantEntirely() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");

        assertTrue(roster.leave("alice"));
        assertEquals(1, roster.matchPlayers());
        assertEquals(1, roster.aliveCount());
        assertEquals(List.of("bob"), roster.ids());
        assertFalse(roster.leave("alice"));
    }

    @Test
    void clearForgetsEverybody() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        roster.clear();

        assertEquals(0, roster.matchPlayers());
        assertEquals(0, roster.aliveCount());
        assertEquals(List.of(), roster.ids());
        assertEquals(List.of(), roster.aliveIds());
        assertEquals(Optional.empty(), roster.evaluate(MatchState.RUNNING, 500L));
    }

    @Test
    void viewsAreImmutableCopies() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");

        List<String> ids = roster.ids();
        List<String> alive = roster.aliveIds();
        roster.join("bob");
        roster.eliminate("alice");

        assertEquals(List.of("alice"), ids);
        assertEquals(List.of("alice"), alive);
        assertThrows(UnsupportedOperationException.class, () -> ids.add("carol"));
        assertThrows(UnsupportedOperationException.class, () -> alive.add("carol"));
    }

    @Test
    void nullIdIsRejectedWithNpeAndBlankIdWithIllegalArgument() {
        MatchRoster roster = new MatchRoster();

        assertThrows(NullPointerException.class, () -> roster.join(null));
        assertThrows(NullPointerException.class, () -> roster.leave(null));
        assertThrows(NullPointerException.class, () -> roster.eliminate(null));
        assertThrows(IllegalArgumentException.class, () -> roster.join(""));
        assertThrows(IllegalArgumentException.class, () -> roster.join("   "));
        assertThrows(IllegalArgumentException.class, () -> roster.eliminate(""));
        assertEquals(0, roster.matchPlayers());
    }

    @Test
    void oneSurvivorWinsOnceTheRoundIsRunning() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        assertEquals(Optional.of(MatchRoster.Outcome.VICTORY),
                roster.evaluate(MatchState.RUNNING, 0L));
    }

    @Test
    void theDrawNeedsTheLegacyTwoHundredTickThreshold() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("alice");
        roster.eliminate("bob");

        assertEquals(Optional.empty(), roster.evaluate(MatchState.RUNNING, 199L));
        assertEquals(Optional.of(MatchRoster.Outcome.DRAW),
                roster.evaluate(MatchState.RUNNING, MatchRoster.DRAW_TIMER_TICKS));
        assertEquals(Optional.of(MatchRoster.Outcome.DRAW), roster.evaluate(MatchState.RUNNING, 500L));
    }

    @Test
    void undecidedStatesAndUndecidedRostersStayEmpty() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        assertEquals(Optional.empty(), roster.evaluate(MatchState.IDLE, 500L));
        assertEquals(Optional.empty(), roster.evaluate(MatchState.CLEARING, 500L));
        assertEquals(Optional.empty(), roster.evaluate(MatchState.BUILDING, 500L));
        assertEquals(Optional.empty(), roster.evaluate(MatchState.AIRDROP, 500L));

        MatchRoster nobodyLeft = new MatchRoster();
        nobodyLeft.join("alice");
        nobodyLeft.eliminate("alice");
        assertEquals(Optional.empty(), nobodyLeft.evaluate(MatchState.RUNNING, 0L));

        MatchRoster everybodyAlive = new MatchRoster();
        everybodyAlive.join("alice");
        everybodyAlive.join("bob");
        assertEquals(Optional.empty(), everybodyAlive.evaluate(MatchState.RUNNING, 500L));
    }

    @Test
    void aSingleParticipantNeverWins() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");

        assertEquals(1, roster.matchPlayers());
        assertEquals(1, roster.aliveCount());
        assertEquals(Optional.empty(), roster.evaluate(MatchState.RUNNING, 0L));
        assertEquals(Optional.empty(), roster.evaluate(MatchState.RUNNING, 500L));
    }

    @Test
    void theLegacyOpenEndedRangeDecidesAboveRunning() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.eliminate("bob");

        for (MatchState state : List.of(MatchState.FINAL, MatchState.SETTLE, MatchState.DEATHMATCH)) {
            assertEquals(Optional.of(MatchRoster.Outcome.VICTORY), roster.evaluate(state, 0L), state.name());
        }
    }

    @Test
    void nullStateIsRejected() {
        MatchRoster roster = new MatchRoster();
        assertThrows(NullPointerException.class, () -> roster.evaluate(null, 0L));
    }
}
