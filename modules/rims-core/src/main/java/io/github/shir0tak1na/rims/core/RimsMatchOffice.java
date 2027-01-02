package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchRosterView;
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
 * caller passes the participant id in, so the composition root keeps the choice of player name
 * versus UUID in one place.</p>
 *
 * <p>The roster is owned here: {@link #join(String)}, {@link #leave(String, RimsEliminationEffects)}
 * and {@link #eliminate(String)} are the only ways to change it, and {@link #roster()} hands out a
 * read-only {@link MatchRosterView}. A leave during a running round is therefore an elimination for
 * every caller, not only for the command that remembered to test the state.</p>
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

    /** What one {@code /pubbgame leave} did. */
    enum LeaveKind {
        /** The id was not registered; nothing changed. */
        NOT_IN_ROSTER,
        /** The round had not started: the participant is removed from the roster entirely. */
        PRE_MATCH_LEFT,
        /** The round was running: the leave was turned into a full elimination. */
        ELIMINATED,
        /** The participant was already eliminated when they asked to leave; nothing was announced. */
        ALREADY_ELIMINATED
    }

    /**
     * Outcome of one {@link #leave(String, RimsEliminationEffects)}.
     *
     * <p>Carries the counters the command renders, so the handler never has to read the roster again
     * after the mutation and cannot print a stale participant or survivor count.</p>
     *
     * @param kind what the leave did
     * @param id participant id the leave was about
     * @param players registered participants after the leave, the legacy {@code #match_players}
     * @param alive participants still alive after the leave, the legacy {@code alive}
     */
    record LeaveResult(LeaveKind kind, String id, int players, int alive) {
        LeaveResult {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(id, "id");
            if (players < 0 || alive < 0) {
                throw new IllegalArgumentException("roster counters must not be negative");
            }
        }

        /** Whether this call eliminated the participant, as opposed to a plain pre-round leave. */
        boolean eliminated() {
            return kind == LeaveKind.ELIMINATED;
        }

        /** Whether the roster still lists the participant after the call. */
        boolean accepted() {
            return kind == LeaveKind.PRE_MATCH_LEFT || kind == LeaveKind.ELIMINATED;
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

    /**
     * Read-only view of the roster: counters, ids and membership, and nothing that changes them.
     *
     * <p>The field stays private and mutable, so the ordering rules of {@link #join(String)},
     * {@link #leave(String, RimsEliminationEffects)} and {@link #eliminate(String)} live in one
     * place. Everything outside this class - the command handlers, the boss bar, the arena service -
     * sees the {@link MatchRosterView} only, which is why a roster change cannot skip the office.</p>
     */
    MatchRosterView roster() {
        return roster;
    }

    /**
     * Registers one participant, the roster half of {@code /pubbgame join}.
     *
     * <p>Joining twice changes nothing, and a repeated join never revives an already eliminated
     * participant: the legacy {@code #match_players} had already counted them and only death removed
     * them from {@code alive}. The next round starts after {@link #start()} or {@link #stop()}.</p>
     *
     * @param id participant id
     * @return {@code true} when the roster grew
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean join(String id) {
        return roster.join(id);
    }

    /**
     * {@code /pubbgame leave}: removes a participant before the round, eliminates them during it.
     *
     * <p>The phase gate lives here, not in the command handler. The legacy sign-up allowed leaving
     * until the round started; once the flow reached {@link MatchState#RUNNING} ({@code state
     * matches 4..}) the participant is part of the round, and simply dropping them from the roster
     * would leave the survivor count describing a tournament nobody can win. The leave is therefore
     * routed through the same {@link RimsEliminationChain} as a death: the roster marks them dead,
     * they become a spectator, they are parked at the spectator spawn and the elimination is
     * announced exactly once.</p>
     *
     * <p>Before the round the old semantics stay: only the roster changes. A repeated leave during
     * the round is idempotent and reports {@link LeaveKind#ALREADY_ELIMINATED} without a second
     * announcement or a second survivor count.</p>
     *
     * @param id participant id
     * @param effects the server-side half of an in-round elimination
     * @return what the leave did, with the counters the command renders
     * @throws NullPointerException when {@code id} or {@code effects} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    LeaveResult leave(String id, RimsEliminationEffects effects) {
        Objects.requireNonNull(effects, "effects");
        if (!roster.isParticipant(id)) {
            return new LeaveResult(LeaveKind.NOT_IN_ROSTER, id, roster.matchPlayers(), roster.aliveCount());
        }
        if (isLiveRound(flow.state())) {
            EliminationOutcome outcome = RimsEliminationChain.eliminate(this, id, effects);
            LeaveKind kind = outcome.eliminated() ? LeaveKind.ELIMINATED : LeaveKind.ALREADY_ELIMINATED;
            return new LeaveResult(kind, id, roster.matchPlayers(), roster.aliveCount());
        }
        roster.leave(id);
        return new LeaveResult(LeaveKind.PRE_MATCH_LEFT, id, roster.matchPlayers(), roster.aliveCount());
    }

    /**
     * The phases in which leaving a round is a forfeit: the fight is on.
     *
     * <p>The legacy gate was {@code state matches 4..}, an open-ended range that also covered
     * {@link MatchState#FINAL} and {@link MatchState#SETTLE}. Once the outcome is recorded those are
     * the settling phases, not the fight, and treating a {@code leave} there as an elimination marked
     * the winner dead and left them a spectator until an operator ran {@code /pubbgame stop}. A leave
     * in those phases is therefore a plain leave, which the caller follows with the pre-arena restore,
     * so an eliminated participant can also walk out of a decided round and get their state back.</p>
     *
     * @param state the state the flow is in
     * @return {@code true} for {@link MatchState#RUNNING} and {@link MatchState#DEATHMATCH}
     */
    private static boolean isLiveRound(MatchState state) {
        return state == MatchState.RUNNING || state == MatchState.DEATHMATCH;
    }

    /**
     * Forgets every round fact of this server run; called when a server instance starts.
     *
     * <p>The office is owned by one composition root, so a reloaded server in the same JVM would
     * otherwise inherit the previous world's roster, flow state and last outcome - A-03's "old
     * instance state read by a new instance", one level up from the snapshots.</p>
     */
    void reset() {
        flow.setState(MatchState.IDLE);
        lastOutcome = null;
        lastEliminatedId = null;
        roster.clear();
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

    /** Ticks a decided round stays in {@link MatchState#SETTLE} before settling, the legacy 200t. */
    static final int SETTLE_DISPLAY_TICKS = 200;

    /**
     * Admit a new round: {@link MatchState#IDLE} to {@link MatchState#CLEARING}, the legacy
     * {@code plan/admit}.
     *
     * <p>The legacy order is admit → build → airdrop; this method is the first step and keeps the
     * roster (sign-ups survive the admission). {@link #start()} remains the shortcut that jumps
     * straight to {@link MatchState#AIRDROP} for a run that needs no map build.</p>
     *
     * @return empty when admitted, otherwise the reason it was rejected
     */
    Optional<String> admit() {
        MatchState current = flow.state();
        if (current != MatchState.IDLE) {
            return Optional.of("当前 state=" + RimsFlowFormat.stateLabel(current) + "，只有 IDLE 可以受理新对局");
        }
        flow.setState(MatchState.CLEARING);
        lastOutcome = null;
        lastEliminatedId = null;
        return Optional.empty();
    }

    /**
     * Start building the map: {@link MatchState#CLEARING} to {@link MatchState#BUILDING}.
     *
     * @return empty when the build phase started, otherwise the reason it was rejected
     */
    Optional<String> beginBuild() {
        MatchState current = flow.state();
        if (current != MatchState.CLEARING) {
            return Optional.of("当前 state=" + RimsFlowFormat.stateLabel(current) + "，只有 CLEARING 可以进入建图");
        }
        flow.setState(MatchState.BUILDING);
        return Optional.empty();
    }

    /**
     * The map is ready: {@link MatchState#BUILDING} to {@link MatchState#AIRDROP}, the legacy
     * {@code game/lobby_go}.
     *
     * @return empty when the round moved to the airdrop, otherwise the reason it was rejected
     */
    Optional<String> lobbyGo() {
        MatchState current = flow.state();
        if (current != MatchState.BUILDING) {
            return Optional.of("当前 state=" + RimsFlowFormat.stateLabel(current) + "，只有 BUILDING 可以进入空投");
        }
        flow.setState(MatchState.AIRDROP);
        return Optional.empty();
    }

    /**
     * Drop a round that never got past its preparation: {@link MatchState#CLEARING} or
     * {@link MatchState#BUILDING} back to {@link MatchState#IDLE}.
     *
     * <p>Used when the map build fails or the operator cancels it. The roster is kept so the
     * participants can sign up again; the next admission clears nothing they own.</p>
     *
     * @param reason why the round was dropped, for the log line
     * @return {@code true} when a preparation phase was dropped
     */
    boolean abort(String reason) {
        MatchState current = flow.state();
        if (current != MatchState.CLEARING && current != MatchState.BUILDING) {
            return false;
        }
        flow.setState(MatchState.IDLE);
        lastOutcome = null;
        lastEliminatedId = null;
        return true;
    }

    /**
     * Registers a player who joined the arena mid-round, the legacy {@code game/join_match}.
     *
     * <p>Only a live round (4..7) admits: a lobby or a decided round has nothing to join. A player
     * who is already a participant - including an eliminated one, who stays in the roster - is
     * refused, which is what keeps an eliminated spectator from re-entering as a survivor.</p>
     *
     * @param id participant id
     * @return {@code true} when the player became a participant of the running round
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean admitMidRound(String id) {
        MatchState current = flow.state();
        if (current.code() < MatchState.RUNNING.code() || current == MatchState.SETTLE) {
            return false;
        }
        if (roster.isParticipant(id)) {
            return false;
        }
        return roster.join(id);
    }

    /**
     * Closes a decided round once its display window is over: {@link MatchState#SETTLE} back to
     * {@link MatchState#IDLE}, the legacy {@code game/settle} 200 ticks after {@code win}/{@code draw}.
     *
     * @return {@code true} on the tick the round was closed
     */
    boolean settleIfDue() {
        if (flow.state() != MatchState.SETTLE || flow.timer() < SETTLE_DISPLAY_TICKS) {
            return false;
        }
        roster.clear();
        lastEliminatedId = null;
        flow.setState(MatchState.IDLE);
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
        // A decided round keeps its SETTLE banner for 200 ticks (legacy schedule settle 200t), then
        // drops the roster. Checking before the one-shot guard matters: lastOutcome stays non-null
        // through the window, so the guard would otherwise return early forever.
        if (settleIfDue()) {
            return false;
        }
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
