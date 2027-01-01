package io.github.shir0tak1na.rims.api.match;

import java.util.List;
import java.util.Objects;

/**
 * PUBB match state machine: the pure-Java port of the legacy {@code pubb:game/flow} watchdog.
 *
 * <h2>Legacy contract</h2>
 * <p>The frozen datapack kept two objectives, {@code rims_game} (the state) and {@code timer}
 * (ticks spent in that state). {@code flow.mcfunction} ran once per tick and did three things:</p>
 * <ol>
 *   <li>when {@code state != last}, zero {@code timer} and then assign {@code last = state};</li>
 *   <li>increment {@code timer};</li>
 *   <li>raise one stuck alert when {@code timer} reaches the threshold of the current state.</li>
 * </ol>
 * <p>{@link #tick()} performs exactly those three steps and returns the alerts raised by that
 * tick, so the caller decides how to surface them. Because {@code timer} only grows inside one
 * state, a threshold is reached once per stay; the explicit per-state "already alerted" flag makes
 * that independent of how the timer is driven, and {@link #setState(MatchState)} clears the flag of
 * the state it enters, so leaving a state and coming back re-arms its alert.</p>
 *
 * <h2>Transitions and the timer</h2>
 * <p>{@link #setState(MatchState)} is the only way to change {@link #state()}. Setting the state
 * that is already current is a no-op - the legacy rule compares {@code state != last} - so the
 * timer keeps counting. Setting a different state zeroes the timer immediately: the timer reads
 * {@code 0} in the window between the transition and the next tick, and that next tick makes it
 * {@code 1}. The tick counter therefore never carries ticks of a previous state into a new one.</p>
 *
 * <h2>Threading</h2>
 * <p>This class is <strong>not thread-safe</strong>. Like the legacy function it replaces it must
 * only be driven from the Minecraft <strong>server thread</strong>: the composition root mounts
 * {@link #tick()} on the {@code pubb:game/flow} tick chain, which runs inside
 * {@code ServerTickEvents.END_SERVER_TICK}, and commands execute on that same thread. Reading the
 * state from any other thread, or calling any mutator off-thread, is undefined. The class keeps no
 * static mutable state, so independent instances (one per test, one per future round host) may
 * coexist.</p>
 *
 * <h2>Scope</h2>
 * <p>This slice is the watchdog only. Opening checks, the airdrop safety net and the survivor win
 * condition live in the legacy {@code check.mcfunction} and are out of scope here.</p>
 */
public final class MatchFlow {
    /** {@code state 1} threshold: clearing took longer than 10 seconds. */
    public static final long CLEARING_ALERT_TICKS = 200L;

    /** {@code state 2} threshold: map generation took longer than 90 seconds. */
    public static final long BUILDING_ALERT_TICKS = 1800L;

    /** {@code state 3} threshold: the airdrop took longer than 4 minutes. */
    public static final long AIRDROP_ALERT_TICKS = 4800L;

    /** {@code state 4} threshold: the round has been running for more than 10 minutes. */
    public static final long RUNNING_ALERT_TICKS = 12000L;

    /** Alert threshold per state, indexed by {@link MatchState#ordinal()}; {@code 0} means none. */
    private static final long[] ALERT_TICKS = new long[MatchState.values().length];
    private static final String[] ALERT_KEYS = new String[MatchState.values().length];
    private static final String[] ALERT_MESSAGES = new String[MatchState.values().length];

    static {
        registerAlert(MatchState.CLEARING, CLEARING_ALERT_TICKS, "clearing-stuck", "清场超过 10 秒");
        registerAlert(MatchState.BUILDING, BUILDING_ALERT_TICKS, "building-stuck", "建图超过 90 秒，可能卡住");
        registerAlert(MatchState.AIRDROP, AIRDROP_ALERT_TICKS, "airdrop-stuck", "空投超过 4 分钟");
        registerAlert(MatchState.RUNNING, RUNNING_ALERT_TICKS, "running-stuck", "对局超过 10 分钟");
    }

    /** States whose "already alerted" flag is set; cleared when that state is entered again. */
    private final boolean[] alertFired = new boolean[MatchState.values().length];

    private MatchState state = MatchState.IDLE;
    private MatchState lastState = MatchState.IDLE;
    private long timer;

    /** Creates a flow in {@link MatchState#IDLE} with a zero timer, the legacy {@code load.mcfunction} start. */
    public MatchFlow() {
    }

    /** Current state; {@link MatchState#IDLE} until {@link #setState(MatchState)} is called. */
    public MatchState state() {
        return state;
    }

    /**
     * Ticks spent in {@link #state()} since it was entered; {@code 0} immediately after a transition
     * and {@code 1} after the first tick that follows it.
     */
    public long timer() {
        return timer;
    }

    /**
     * The state the most recent tick observed, the legacy {@code last} objective.
     *
     * <p>It equals {@link #state()} after every tick. Between a transition and the following tick it
     * still reports the state the flow had before that transition, which is exactly the window in
     * which the legacy {@code state != last} rule had not run yet.</p>
     */
    public MatchState lastState() {
        return lastState;
    }

    /**
     * Advances the flow by exactly one server tick: the legacy {@code flow.mcfunction} body.
     *
     * <p>Step 1 resets the timer if the state changed since the previous tick and records the new
     * {@link #lastState()}; step 2 increments the timer; step 3 raises the alert of the current state
     * when the timer equals its threshold. A state without a threshold, or one whose alert already
     * fired during this stay, returns an empty list.</p>
     *
     * @return the alerts raised by this tick, usually zero or one, never {@code null}
     */
    public List<MatchAlert> tick() {
        if (state != lastState) {
            // Legacy step 1: the state moved since the last tick, so the stay restarts.
            timer = 0L;
            lastState = state;
            alertFired[state.ordinal()] = false;
        }
        // Legacy step 2.
        timer++;
        // Legacy step 3: the threshold is a point in time, so the alert fires on exactly that tick.
        int index = state.ordinal();
        long threshold = ALERT_TICKS[index];
        if (threshold == 0L || timer != threshold || alertFired[index]) {
            return List.of();
        }
        alertFired[index] = true;
        return List.of(new MatchAlert(state, timer, ALERT_KEYS[index], ALERT_MESSAGES[index]));
    }

    /**
     * Moves to {@code next}, or does nothing when it is already the current state.
     *
     * <p>A real transition zeroes {@link #timer()} and re-arms the alert of {@code next}, matching
     * the legacy rule that only a changed state resets the timer. The previous state is kept as
     * {@link #lastState()} until the next {@link #tick()} records the new one.</p>
     *
     * @param next state to enter; same-state calls are ignored, {@code null} is rejected
     * @throws NullPointerException when {@code next} is {@code null}
     */
    public void setState(MatchState next) {
        Objects.requireNonNull(next, "next");
        if (next == state) {
            return;
        }
        state = next;
        timer = 0L;
        alertFired[next.ordinal()] = false;
    }

    private static void registerAlert(MatchState state, long ticks, String key, String message) {
        ALERT_TICKS[state.ordinal()] = ticks;
        ALERT_KEYS[state.ordinal()] = key;
        ALERT_MESSAGES[state.ordinal()] = message;
    }
}
