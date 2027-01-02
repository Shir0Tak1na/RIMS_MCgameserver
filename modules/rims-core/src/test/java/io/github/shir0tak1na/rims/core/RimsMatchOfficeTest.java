package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Locks the minimal round orchestration: start only from idle, the go shortcut, the stop reset, the
 * one-shot win / draw decision mounted on the {@code pubb:game/flow} chain, the leave-is-an-
 * elimination rule of a running round and the read-only roster view the office publishes.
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
        office.join("alice");
        office.join("bob");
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
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        assertTrue(office.eliminate("bob"));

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
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.eliminate("alice");
        office.eliminate("bob");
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
        office.join("alice");
        office.join("bob");
        office.eliminate("bob");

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
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.eliminate("bob");
        assertTrue(office.tick());

        office.stop();
        assertTrue(office.beginRunning().isEmpty());
        office.join("carol");
        office.join("dave");
        office.eliminate("dave");

        assertTrue(office.tick());
        assertEquals("carol", office.lastOutcome().orElseThrow().winnerId());
    }

    @Test
    void eliminateIsIdempotentAndLeavesTheFlowAlone() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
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
        office.join("alice");
        office.join("bob");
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
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());

        assertTrue(office.eliminate("bob"));
        assertTrue(office.tick());

        assertEquals(MatchState.SETTLE, flow.state());
        assertEquals("alice", office.lastOutcome().orElseThrow().winnerId());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
    }

    @Test
    void leaveBeforeTheRoundOnlyTouchesTheRoster() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");

        RimsMatchOffice.LeaveResult result = office.leave("alice", effects);

        assertEquals(RimsMatchOffice.LeaveKind.PRE_MATCH_LEFT, result.kind());
        assertFalse(result.eliminated());
        assertTrue(result.accepted());
        assertEquals(1, result.players());
        assertEquals(1, result.alive());
        assertEquals(List.of("bob"), office.roster().ids());
        assertEquals(List.of("bob"), office.roster().aliveIds());
        // A pre-round leave is not an elimination: no spectator switch, no announcement, no memory.
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.broadcasts());
        assertEquals(Optional.empty(), office.lastEliminated());
        assertEquals(MatchState.IDLE, flow.state());
    }

    @Test
    void leaveInTheAirdropStaysAPlainLeave() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        assertTrue(office.start().isEmpty());
        assertEquals(MatchState.AIRDROP, flow.state());
        office.join("alice");
        office.join("bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");

        RimsMatchOffice.LeaveResult result = office.leave("alice", effects);

        assertEquals(RimsMatchOffice.LeaveKind.PRE_MATCH_LEFT, result.kind());
        assertEquals(1, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of(), effects.broadcasts());
    }

    @Test
    void leaveDuringTheRoundIsAnEliminationWithTheFullSideEffects() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");

        RimsMatchOffice.LeaveResult result = office.leave("bob", effects);

        assertEquals(RimsMatchOffice.LeaveKind.ELIMINATED, result.kind());
        assertTrue(result.eliminated());
        assertTrue(result.accepted());
        assertEquals(2, result.players());
        assertEquals(1, result.alive());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of("alice"), office.roster().aliveIds());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("[PUBB] bob 被淘汰"), effects.broadcasts());

        // Idempotent while the round is still being fought: a repeated leave announces nothing and
        // does not drop a second survivor.
        RimsMatchOffice.LeaveResult again = office.leave("bob", effects);

        assertEquals(RimsMatchOffice.LeaveKind.ALREADY_ELIMINATED, again.kind());
        assertFalse(again.eliminated());
        assertFalse(again.accepted());
        assertEquals(1, again.alive());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("[PUBB] bob 被淘汰"), effects.broadcasts());

        // The leave alone does not decide the round: the mounted one-shot decision still runs.
        assertEquals(MatchState.RUNNING, flow.state());
        assertTrue(office.tick());
        assertEquals(MatchRoster.Outcome.VICTORY, office.lastOutcome().orElseThrow().outcome());
    }

    /**
     * A decided round is no longer a fight: a {@code leave} in {@code FINAL} or {@code SETTLE} is a
     * plain leave, so the winner is not marked dead and an eliminated participant can walk out and be
     * restored instead of waiting for an operator to run {@code /pubbgame stop}.
     */
    @Test
    void leaveAfterTheRoundWasDecidedIsAPlainLeave() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.eliminate("bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");
        assertTrue(office.tick());
        assertEquals(MatchState.SETTLE, flow.state());

        RimsMatchOffice.LeaveResult winner = office.leave("alice", effects);

        assertEquals(RimsMatchOffice.LeaveKind.PRE_MATCH_LEFT, winner.kind());
        assertFalse(winner.eliminated());
        assertEquals(1, winner.players());
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.broadcasts());
        // The eliminated participant can leave the decided round too.
        RimsMatchOffice.LeaveResult eliminated = office.leave("bob", effects);
        assertEquals(RimsMatchOffice.LeaveKind.PRE_MATCH_LEFT, eliminated.kind());
        assertEquals(0, office.roster().matchPlayers());
        assertEquals(List.of(), effects.spectators());
    }

    /** A fresh server instance starts from an empty round: no roster, no state, no last outcome (A-03). */
    @Test
    void resetForgetsTheRoundOfThePreviousServer() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
        assertTrue(office.beginRunning().isEmpty());
        office.eliminate("bob");
        assertTrue(office.tick());
        assertEquals(MatchState.SETTLE, flow.state());
        assertTrue(office.lastOutcome().isPresent());
        assertEquals(Optional.of("bob"), office.lastEliminated());

        office.reset();

        assertEquals(MatchState.IDLE, flow.state());
        assertEquals(0, office.roster().matchPlayers());
        assertEquals(0, office.roster().aliveCount());
        assertEquals(Optional.empty(), office.lastOutcome());
        assertEquals(Optional.empty(), office.lastEliminated());
    }

    @Test
    void leaveForAnUnknownIdChangesNothing() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        assertTrue(office.beginRunning().isEmpty());
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "carol");

        RimsMatchOffice.LeaveResult result = office.leave("carol", effects);

        assertEquals(RimsMatchOffice.LeaveKind.NOT_IN_ROSTER, result.kind());
        assertFalse(result.eliminated());
        assertEquals(1, result.players());
        assertEquals(1, result.alive());
        assertEquals(List.of("alice"), office.roster().ids());
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.broadcasts());
        assertEquals(Optional.empty(), office.lastEliminated());
    }

    @Test
    void theOfficePublishesTheRosterAsAReadOnlyView() {
        RimsMatchOffice office = new RimsMatchOffice(new MatchFlow());
        // Compile-time proof: roster() is typed as the view, so no caller can join, leave or
        // eliminate through it and every roster change has to go through the office.
        MatchRosterView view = office.roster();
        assertTrue(view.ids().isEmpty());
        Set<String> declared = new HashSet<>();
        for (Method method : MatchRosterView.class.getMethods()) {
            declared.add(method.getName());
        }
        for (String forbidden : List.of("join", "leave", "eliminate", "clear")) {
            assertFalse(declared.contains(forbidden), "MatchRosterView must not declare " + forbidden);
        }

        assertTrue(office.join("alice"));
        assertEquals(List.of("alice"), view.ids());
        assertEquals(List.of("alice"), view.aliveIds());
        // The lists are copies, so a caller cannot rewrite the roster through the view.
        assertThrows(UnsupportedOperationException.class, () -> view.ids().add("bob"));
        assertThrows(UnsupportedOperationException.class, () -> view.aliveIds().clear());
        assertEquals(1, view.matchPlayers());
        assertTrue(view.isParticipant("alice"));
        assertTrue(view.isAlive("alice"));

        // The view is live: it observes the office's own mutations.
        assertTrue(office.eliminate("alice"));
        assertEquals(List.of("alice"), view.ids());
        assertEquals(List.of(), view.aliveIds());
        assertEquals(1, view.matchPlayers());
        assertEquals(0, view.aliveCount());
        assertFalse(view.isAlive("alice"));
        assertFalse(view.isParticipant("bob"));
        assertThrows(IllegalArgumentException.class, () -> view.isAlive(" "));
    }

    /** The D4 order: admit -> build -> airdrop, each step only from its own predecessor. */
    @Test
    void theLegacyPreparationOrderIsFollowed() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);

        assertEquals(Optional.empty(), office.admit());
        assertEquals(MatchState.CLEARING, flow.state());
        assertEquals(Optional.empty(), office.beginBuild());
        assertEquals(MatchState.BUILDING, flow.state());
        assertEquals(Optional.empty(), office.lobbyGo());
        assertEquals(MatchState.AIRDROP, flow.state());

        // Each step is refused outside its own predecessor.
        assertEquals(MatchState.AIRDROP, flow.state());
        assertTrue(office.admit().isPresent());
        assertTrue(office.beginBuild().isPresent());
        assertTrue(office.lobbyGo().isPresent());
        assertEquals(MatchState.AIRDROP, flow.state());
    }

    /** A round cannot enter RUNNING while the map is still being built. */
    @Test
    void theRoundCannotRunWhileTheMapIsBuilding() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.admit();
        office.beginBuild();

        assertTrue(office.beginRunning().isPresent());
        assertEquals(MatchState.BUILDING, flow.state());

        office.lobbyGo();
        assertEquals(Optional.empty(), office.beginRunning());
        assertEquals(MatchState.RUNNING, flow.state());
    }

    /** A failed or cancelled build drops the preparation instead of leaving the round stuck. */
    @Test
    void abortOnlyLeavesAPreparationPhase() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.admit();
        office.beginBuild();

        assertTrue(office.abort("build failed"));
        assertEquals(MatchState.IDLE, flow.state());

        assertFalse(office.abort("nothing to abort"));
        office.beginRunning();
        assertFalse(office.abort("running"));
        assertEquals(MatchState.RUNNING, flow.state());
    }

    /** SETTLE keeps its display window for 200 ticks, then the roster is dropped (legacy settle 200t). */
    @Test
    void theSettleWindowClosesTheDecidedRound() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.join("bob");
        office.beginRunning();
        office.eliminate("bob");
        assertTrue(office.tick());
        assertEquals(MatchState.SETTLE, flow.state());
        assertEquals(2, office.roster().matchPlayers(), "SETTLE keeps the roster for the display");

        // The window is exactly the legacy 200 ticks: the round is still settled before it and back
        // at IDLE right after, with the roster dropped.
        int ticks = 0;
        while (flow.state() == MatchState.SETTLE && ticks < 500) {
            flow.tick();
            office.tick();
            ticks++;
        }
        assertEquals(MatchState.IDLE, flow.state());
        assertTrue(ticks >= RimsMatchOffice.SETTLE_DISPLAY_TICKS,
                "the display window closed after " + ticks + " ticks");
        assertTrue(ticks <= RimsMatchOffice.SETTLE_DISPLAY_TICKS + 1,
                "the display window closed after " + ticks + " ticks");
        assertEquals(0, office.roster().matchPlayers());
        assertFalse(office.tick(), "a closed round decides nothing");
    }

    /** The legacy game/join_match rule: only a live round and only a newcomer. */
    @Test
    void aLatecomerOnlyJoinsALiveRoundOnce() {
        MatchFlow flow = new MatchFlow();
        RimsMatchOffice office = new RimsMatchOffice(flow);
        office.join("alice");
        office.beginRunning();

        assertTrue(office.admitMidRound("carol"));
        assertTrue(office.roster().isParticipant("carol"));
        assertFalse(office.admitMidRound("carol"), "a participant cannot be added twice");
        assertFalse(office.admitMidRound("alice"), "an existing participant is refused");
        assertEquals(2, office.roster().matchPlayers());

        office.stop();
        assertEquals(0, office.roster().matchPlayers(), "stop clears the roster");
        office.admit();
        assertFalse(office.admitMidRound("dave"), "a lobby round has nothing to join");
        assertEquals(0, office.roster().matchPlayers());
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
        host.matchOffice().join("alice");
        host.matchOffice().join("bob");
        assertTrue(host.matchOffice().beginRunning().isEmpty());
        host.matchOffice().eliminate("bob");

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
