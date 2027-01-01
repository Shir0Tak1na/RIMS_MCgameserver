package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the minimal round orchestration: start only from idle, the go shortcut, the stop reset, and
 * the one-shot win / draw decision mounted on the {@code pubb:game/flow} chain.
 */
class RimsMatchOfficeTest {
    @Test
    void startMovesAnIdleFlowToTheAirdrop() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);

        assertEquals(Optional.empty(), office.start());

        assertEquals(MatchState.AIRDROP, flow.state());
        assertEquals(0L, flow.timer());
        assertEquals(Optional.empty(), office.lastOutcome());
    }

    @Test
    void startIsRejectedOutsideIdleAndChangesNothing() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        flow.setState(MatchState.RUNNING);

        Optional<String> rejected = office.start();

        assertTrue(rejected.isPresent());
        assertTrue(rejected.get().contains("RUNNING(4)"), rejected.get());
        assertEquals(MatchState.RUNNING, flow.state());

        flow.setState(MatchState.SETTLE);
        assertTrue(office.start().isPresent());
        assertEquals(MatchState.SETTLE, flow.state());
    }

    @Test
    void goEntersTheRoundFromIdleOrTheAirdrop() {
        MatchFlow idleFlow = new MatchFlow();
        RimsMatchOffice fromIdle = new RimsMatchOffice(idleFlow);
        assertEquals(Optional.empty(), fromIdle.beginRunning());
        assertEquals(MatchState.RUNNING, idleFlow.state());

        MatchFlow dropFlow = new MatchFlow();
        RimsMatchOffice fromDrop = new RimsMatchOffice(dropFlow);
        assertTrue(fromDrop.start().isEmpty());
        assertEquals(Optional.empty(), fromDrop.beginRunning());
        assertEquals(MatchState.RUNNING, dropFlow.state());
    }

    @Test
    void goIsRejectedOnceTheRoundIsRunningOrSettling() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        flow.setState(MatchState.RUNNING);

        Optional<String> rejected = office.beginRunning();
        assertTrue(rejected.isPresent());
        assertTrue(rejected.get().contains("RUNNING(4)"), rejected.get());
        assertEquals(MatchState.RUNNING, flow.state());

        flow.setState(MatchState.SETTLE);
        assertTrue(office.beginRunning().isPresent());
        assertEquals(MatchState.SETTLE, flow.state());
    }

    @Test
    void stopReturnsToIdleAndClearsTheRoster() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());

        office.stop();

        assertEquals(MatchState.IDLE, flow.state());
        assertEquals(0, office.roster().matchPlayers());
        assertEquals(0, office.roster().aliveCount());
        assertEquals(0L, flow.timer());
    }

    @Test
    void theLastSurvivorDecidesTheRoundExactlyOnce() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());
        assertTrue(office.roster().eliminate("bob"));

        assertTrue(office.tick());

        assertEquals(MatchState.SETTLE, flow.state());
        RimsMatchOffice.Result result = office.lastOutcome().orElseThrow();
        assertEquals(MatchRoster.Outcome.VICTORY, result.outcome());
        assertEquals("alice", result.winnerId());
        assertEquals(Optional.of("alice"), result.winner());

        assertFalse(office.tick());
        assertEquals(MatchState.SETTLE, flow.state());
        assertEquals(Optional.of(result), office.lastOutcome());
    }

    @Test
    void theDrawIsRecordedWithoutAWinner() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.roster().eliminate("alice");
        office.roster().eliminate("bob");
        for (long tick = 0L; tick < MatchRoster.DRAW_TIMER_TICKS - 1L; tick++) {
            flow.tick();
        }

        assertFalse(office.tick());
        assertEquals(MatchState.RUNNING, flow.state());

        flow.tick();
        assertTrue(office.tick());
        assertEquals(MatchState.SETTLE, flow.state());
        RimsMatchOffice.Result result = office.lastOutcome().orElseThrow();
        assertEquals(MatchRoster.Outcome.DRAW, result.outcome());
        assertEquals(Optional.empty(), result.winner());
        assertThrows(IllegalArgumentException.class,
                () -> new RimsMatchOffice.Result(MatchRoster.Outcome.DRAW, "alice"));
    }

    @Test
    void nothingIsDecidedBeforeTheRoundRuns() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.roster().join("alice");
        office.roster().join("bob");
        office.roster().eliminate("bob");

        assertFalse(office.tick());

        assertTrue(office.start().isEmpty());
        assertFalse(office.tick());

        assertEquals(MatchState.AIRDROP, flow.state());
        assertEquals(Optional.empty(), office.lastOutcome());
    }

    @Test
    void aNewRoundRearmsTheOneShotDecision() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.roster().eliminate("bob");
        assertTrue(office.tick());

        office.stop();
        assertTrue(office.beginRunning().isEmpty());
        office.roster().join("carol");
        office.roster().join("dave");
        office.roster().eliminate("dave");

        assertTrue(office.tick());
        assertEquals("carol", office.lastOutcome().orElseThrow().winnerId());
    }

    @Test
    void eliminateIsIdempotentAndLeavesTheFlowAlone() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());
        MatchState state = flow.state();
        long timer = flow.timer();

        assertTrue(office.eliminate("bob"));

        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
        assertTrue(office.isParticipant("bob"));
        assertTrue(office.isEliminated("bob"));
        assertFalse(office.isEliminated("alice"));
        assertFalse(office.isEliminated("carol"));
        assertEquals(state, flow.state());
        assertEquals(timer, flow.timer());
        assertEquals(Optional.empty(), office.lastOutcome());

        assertFalse(office.eliminate("bob"));
        assertFalse(office.eliminate("carol"));
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
        assertEquals(state, flow.state());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
    }

    @Test
    void aNewRoundForgetsTheLastElimination() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.eliminate("bob"));
        assertEquals(Optional.of("bob"), office.lastEliminated());

        assertTrue(office.beginRunning().isEmpty());

        assertEquals(Optional.empty(), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());

        assertTrue(office.eliminate("alice"));
        assertEquals(Optional.of("alice"), office.lastEliminated());
        office.stop();
        assertEquals(Optional.empty(), office.lastEliminated());
        assertEquals(0, office.eliminatedCount());
        assertFalse(office.isParticipant("alice"));
    }

    @Test
    void aDeathEliminationIsDecidedByTheNextTick() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.roster().join("alice");
        office.roster().join("bob");
        assertTrue(office.beginRunning().isEmpty());

        assertTrue(office.eliminate("bob"));
        assertTrue(office.tick());

        assertEquals(MatchState.SETTLE, flow.state());
        assertEquals("alice", office.lastOutcome().orElseThrow().winnerId());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
    }

    @Test
    void aVictoryAlwaysNamesItsWinner() {
        assertThrows(IllegalArgumentException.class,
                () -> new RimsMatchOffice.Result(MatchRoster.Outcome.VICTORY, null));
    }

    @Test
    void theMatchFlowChainDrivesTheOffice() {
        RimsTickHost host = RimsTickHost.withLegacyChains();
        assertTrue(host.matchOffice().start().isEmpty());
        host.matchOffice().roster().join("alice");
        host.matchOffice().roster().join("bob");
        assertTrue(host.matchOffice().beginRunning().isEmpty());
        host.matchOffice().roster().eliminate("bob");

        host.advance();

        assertEquals(MatchState.SETTLE, host.matchFlow().state());
        assertEquals(MatchRoster.Outcome.VICTORY,
                host.matchOffice().lastOutcome().orElseThrow().outcome());
        assertEquals(1L, host.chainRuns(RimsTickHost.MATCH_FLOW_CHAIN_ID));

        host.advance();
        assertEquals(MatchState.SETTLE, host.matchFlow().state());
        assertEquals(MatchRoster.Outcome.VICTORY,
                host.matchOffice().lastOutcome().orElseThrow().outcome());
    }
}
