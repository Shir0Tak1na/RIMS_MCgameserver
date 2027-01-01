package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Objects;
import java.util.Optional;

/**
 * Minimal PUBB round orchestration: owns the {@link MatchFlow}, the {@link MatchRoster} and the one
 * transition the roster decides, so a round can actually be started and finished without the
 * not-yet-migrated map generation, airdrop and arena dimension.
 *
 * <h2>Lifecycle</h2>
 * <ul>
 *   <li>{@link #start()} - {@link MatchState#IDLE} to {@link MatchState#AIRDROP}; rejected with a
 *       reason in any other state;</li>
 *   <li>{@link #beginRunning()} - {@link MatchState#AIRDROP} (or {@link MatchState#IDLE}, which skips
 *       the drop) to {@link MatchState#RUNNING};</li>
 *   <li>{@link #stop()} - {@link MatchState#SETTLE} then {@link MatchState#IDLE}, clearing the roster;</li>
 *   <li>{@link #tick()} - once per server tick, after {@link MatchFlow#tick()}: asks the roster whether
 *       the round is decided and, when it is, records the outcome and moves the flow to
 *       {@link MatchState#SETTLE} - the legacy {@code state 6} of {@code win} and {@code draw}.</li>
 * </ul>
 *
 * <h2>One outcome per round</h2>
 * <p>The legacy {@code check.mcfunction} compared {@code state matches 4..}, an open-ended range, so
 * it kept matching after {@code state 6} had been written. The office therefore stops evaluating as
 * soon as it has recorded an outcome, and only {@link #start()} / {@link #beginRunning()} re-arm it.
 * A round is reported exactly once even though {@link MatchState#SETTLE} still satisfies the roster
 * predicate.</p>
 *
 * <h2>Participants</h2>
 * <p>This slice only knows the participants a command registered; it never scans the world. The
 * caller passes the participant id to {@link #roster()}, so the composition root keeps the choice of
 * player name versus UUID in one place.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Not thread-safe; server thread only, like
 * {@link MatchFlow}.</p>
 */
final class RimsMatchOffice {
    /**
     * One decided round: what was decided and who won it.
     *
     * <p>{@code winnerId} is the surviving participant of a {@link MatchRoster.Outcome#VICTORY} and
     * always {@code null} for a {@link MatchRoster.Outcome#DRAW}, matching the legacy {@code draw}
     * branch that named no winner.</p>
     *
     * @param outcome what the roster decided
     * @param winnerId winning participant id, {@code null} for a draw
     */
    record Result(MatchRoster.Outcome outcome, String winnerId) {
        Result {
            Objects.requireNonNull(outcome, "outcome");
            if (outcome == MatchRoster.Outcome.VICTORY && winnerId == null) {
                throw new IllegalArgumentException("a victory requires the winning participant id");
            }
            if (outcome == MatchRoster.Outcome.DRAW && winnerId != null) {
                throw new IllegalArgumentException("a draw has no winner, got " + winnerId);
            }
        }

        /** The winning participant id, empty for a draw. */
        Optional<String> winner() {
            return Optional.ofNullable(winnerId);
        }
    }

    private final MatchFlow flow;
    private final MatchRoster roster = new MatchRoster();
    private Result lastOutcome;

    /** Participant id of the most recent elimination in this round; {@code null} between rounds. */
    private String lastEliminatedId;

    /**
     * Creates the office for one flow; the caller keeps ownership of that flow and drives its tick.
     *
     * @param flow the state machine this office transitions
     */
    RimsMatchOffice(MatchFlow flow) {
        this.flow = Objects.requireNonNull(flow, "flow");
    }

    /** The state machine this office drives. */
    MatchFlow flow() {
        return flow;
    }

    /** The live roster; commands register and eliminate participants through it. */
    MatchRoster roster() {
        return roster;
    }

    /** The outcome of the most recent round, empty while no round has been decided. */
    Optional<Result> lastOutcome() {
        return Optional.ofNullable(lastOutcome);
    }

    /** Whether {@code id} is registered in the round's roster, alive or already eliminated. */
    boolean isParticipant(String id) {
        return roster.isParticipant(id);
    }

    /** Whether {@code id} is a participant the round has already eliminated. */
    boolean isEliminated(String id) {
        return roster.isParticipant(id) && !roster.isAlive(id);
    }

    /** Participants eliminated in this round: the roster size minus the survivors, the legacy {@code alive} gap. */
    int eliminatedCount() {
        return roster.matchPlayers() - roster.aliveCount();
    }

    /** Participant id of the most recent elimination in this round, empty for a fresh round. */
    Optional<String> lastEliminated() {
        return Optional.ofNullable(lastEliminatedId);
    }

    /**
     * Eliminates one participant: the roster half of the legacy {@code pubb:game/eliminate}.
     *
     * <p>This is the single choke point between a death and the roster, so the office also
     * remembers the id for {@code /pubbgame status}. The spectator switch, the broadcast and the
     * survivor recount are server-side effects and stay in {@code RimsEliminationService}: this
     * class never imports a Minecraft type.</p>
     *
     * <p>The call is idempotent - {@link MatchRoster#eliminate(String)} only reports {@code true}
     * once - and it never touches the flow, so a death that ends the round still leaves the
     * {@code pubb:game/flow} chain to record the outcome on the next tick.</p>
     *
     * @param id participant id
     * @return {@code true} when the participant was alive and is now eliminated
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean eliminate(String id) {
        if (!roster.eliminate(id)) {
            return false;
        }
        lastEliminatedId = id;
        return true;
    }

    /**
     * Starts a new round: {@link MatchState#IDLE} to {@link MatchState#AIRDROP}.
     *
     * <p>A successful start forgets the previous outcome and re-arms the one-shot decision, but it
     * keeps the roster: participants join before or after the start, and the legacy datapack also
     * carried the lobby sign-up into the round.</p>
     *
     * @return empty when the round started, otherwise the reason it was rejected
     */
    Optional<String> start() {
        MatchState current = flow.state();
        if (current != MatchState.IDLE) {
            return Optional.of("当前 state=" + RimsFlowFormat.stateLabel(current) + "，只有 IDLE 可以开始新对局");
        }
        flow.setState(MatchState.AIRDROP);
        lastOutcome = null;
        lastEliminatedId = null;
        return Optional.empty();
    }

    /**
     * Enters the round: {@link MatchState#AIRDROP} to {@link MatchState#RUNNING}, the {@code /pubbgame go}
     * shortcut that skips the airdrop. {@link MatchState#IDLE} is accepted too, so a round can be run
     * without going through {@link #start()} first.
     *
     * @return empty when the round is running, otherwise the reason it was rejected
     */
    Optional<String> beginRunning() {
        MatchState current = flow.state();
        if (current != MatchState.AIRDROP && current != MatchState.IDLE) {
            return Optional.of("当前 state=" + RimsFlowFormat.stateLabel(current)
                    + "，只有 IDLE 或 AIRDROP 可以进入对局");
        }
        flow.setState(MatchState.RUNNING);
        lastOutcome = null;
        lastEliminatedId = null;
        return Optional.empty();
    }

    /**
     * Ends the round: {@link MatchState#SETTLE} then {@link MatchState#IDLE}, and clears the roster.
     *
     * <p>Both transitions happen before the next tick, so the intermediate {@link MatchState#SETTLE}
     * is never observed with a live roster and cannot raise a second outcome. The last outcome is
     * kept for {@code /pubbgame status}; the next start forgets it.</p>
     */
    void stop() {
        flow.setState(MatchState.SETTLE);
        flow.setState(MatchState.IDLE);
        roster.clear();
        // The roster the last elimination referred to is gone, so the office forgets it too.
        lastEliminatedId = null;
    }

    /**
     * One tick of the round decision, mounted on {@code pubb:game/flow} right after
     * {@link MatchFlow#tick()}.
     *
     * <p>When the roster decides, the outcome is recorded and the flow moves to
     * {@link MatchState#SETTLE}. The method is idempotent per round: after the first decision nothing
     * else happens until {@link #start()} or {@link #beginRunning()} re-arms it.</p>
     *
     * @return {@code true} exactly on the tick the round was decided
     */
    boolean tick() {
        if (lastOutcome != null) {
            return false;
        }
        Optional<MatchRoster.Outcome> decided = roster.evaluate(flow.state(), flow.timer());
        if (decided.isEmpty()) {
            return false;
        }
        MatchRoster.Outcome outcome = decided.get();
        lastOutcome = outcome == MatchRoster.Outcome.VICTORY
                ? new Result(outcome, roster.aliveIds().get(0))
                : new Result(outcome, null);
        flow.setState(MatchState.SETTLE);
        return true;
    }

    @Override
    public String toString() {
        return "RimsMatchOffice[state=" + flow.state() + ", timer=" + flow.timer() + ", " + roster
                + ", lastOutcome=" + lastOutcome() + "]";
    }
}
