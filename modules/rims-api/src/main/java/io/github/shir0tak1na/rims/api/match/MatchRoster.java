package io.github.shir0tak1na.rims.api.match;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * PUBB roster and survival bookkeeping: the pure-Java port of {@code pubb:game/check.mcfunction}.
 *
 * <h2>Legacy contract</h2>
 * <p>The frozen datapack counted two things every tick: how many players were still in the match
 * ({@code #match_players}, the size of the roster) and how many of them were alive ({@code alive}).
 * {@code check.mcfunction} then decided the round:</p>
 *
 * <ul>
 *   <li>{@code timer >= 200 && alive == 0} -&gt; {@code draw} and {@code state 6};</li>
 *   <li>{@code #match_players >= 2 && state matches 4.. && alive == 1} -&gt; {@code win} and
 *       {@code state 6}.</li>
 * </ul>
 *
 * <p>This class owns only the two counters and that decision. It keeps no reference to a
 * {@link MatchFlow}: the caller passes the state and the timer it observed, so the roster can be
 * evaluated from a command, a test or a future round host alike.</p>
 *
 * <h2>Identity</h2>
 * <p>A participant is a {@code String} chosen by the caller - the composition root passes the player
 * name today and can switch to the UUID without touching this class. Ids are opaque here: no
 * trimming, no case folding, no parsing. {@code null} is rejected with {@link NullPointerException}
 * and a blank id with {@link IllegalArgumentException}, because a nameless participant can never be
 * reported as the winner.</p>
 *
 * <h2>Views</h2>
 * <p>Every accessor returns an immutable copy, so a caller can neither mutate the roster through it
 * nor observe a later join or elimination. Insertion order is preserved, which makes the reported
 * roster deterministic.</p>
 *
 * <p>The mutators stay on this class so a plain JUnit test can build a roster directly, but the
 * round orchestration never hands the live object out: {@code RimsMatchOffice#roster()} answers a
 * {@link MatchRosterView}, so a command, the HUD or the arena service can read the counters and
 * still cannot bypass the office when the roster has to change.</p>
 *
 * <p>Pure Java: no Minecraft type is imported, so the class is exercised by plain JUnit tests. It is
 * not thread-safe and must be driven from the server thread, like {@link MatchFlow}.</p>
 */
public final class MatchRoster implements MatchRosterView {
    /** {@code timer} threshold of the legacy draw rule: 200 ticks, ten seconds. */
    public static final long DRAW_TIMER_TICKS = 200L;

    /** The legacy win rule only fires with at least this many participants. */
    public static final int MIN_PLAYERS_FOR_VICTORY = 2;

    /** What {@link #evaluate(MatchState, long)} decides for one observation of the round. */
    public enum Outcome {
        /** Exactly one participant is still alive: the last survivor wins. */
        VICTORY,
        /** Nobody is left alive after the draw threshold: the round is a draw. */
        DRAW
    }

    /** Participants in join order; an eliminated participant stays here until the roster is cleared. */
    private final Set<String> participants = new LinkedHashSet<>();

    /** Participants that are still alive, in join order. */
    private final Set<String> alive = new LinkedHashSet<>();

    /** Creates an empty roster. */
    public MatchRoster() {
    }

    /**
     * Adds one participant to the roster and marks them alive; joining twice changes nothing.
     *
     * <p>An already eliminated participant is <strong>not</strong> revived by a repeated join: the
     * legacy {@code scoreboard players add #match_players} had already counted them, and death removed
     * them from {@code alive} only. Use {@link #clear()} to start a new round.</p>
     *
     * @param id participant id, normally the player name or UUID
     * @return {@code true} when the roster grew, {@code false} when the id was already registered
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public boolean join(String id) {
        String checked = requireId(id);
        if (!participants.add(checked)) {
            return false;
        }
        alive.add(checked);
        return true;
    }

    /**
     * Removes one participant from the roster entirely, alive or not.
     *
     * <p>This is the {@code /pubbgame leave} path and differs from {@link #eliminate(String)}, which
     * keeps the participant in the round so the survivor count still decides the win.</p>
     *
     * @param id participant id
     * @return {@code true} when the id was registered and is now gone
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public boolean leave(String id) {
        String checked = requireId(id);
        alive.remove(checked);
        return participants.remove(checked);
    }

    /**
     * Marks one participant dead without removing them from the round.
     *
     * @param id participant id
     * @return {@code true} when the participant was alive and is now eliminated
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public boolean eliminate(String id) {
        String checked = requireId(id);
        if (!participants.contains(checked)) {
            return false;
        }
        return alive.remove(checked);
    }

    /**
     * Whether {@code id} is registered in this roster, alive or already eliminated.
     *
     * <p>The death listener asks this before it touches a player: a spectator, an operator or a
     * player who never ran {@code /pubbgame join} is not part of the round and must not be
     * eliminated by an unrelated death.</p>
     *
     * @param id participant id
     * @return {@code true} when the id is in the roster
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public boolean isParticipant(String id) {
        return participants.contains(requireId(id));
    }

    /**
     * Whether {@code id} is a participant the roster still counts as alive; the legacy {@code alive}
     * tag test.
     *
     * @param id participant id
     * @return {@code true} only for a registered participant that was not eliminated or removed
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public boolean isAlive(String id) {
        return alive.contains(requireId(id));
    }

    /** Legacy {@code #match_players}: how many participants the round started with, minus the leavers. */
    public int matchPlayers() {
        return participants.size();
    }

    /** Legacy {@code alive}: how many participants are still alive right now. */
    public int aliveCount() {
        return alive.size();
    }

    /** Immutable copy of the participant ids, in join order. */
    public List<String> ids() {
        return List.copyOf(participants);
    }

    /** Immutable copy of the still-alive participant ids, in join order. */
    public List<String> aliveIds() {
        return List.copyOf(alive);
    }

    /** Forgets every participant; the next round starts from an empty roster. */
    public void clear() {
        participants.clear();
        alive.clear();
    }

    /**
     * Applies the legacy {@code check.mcfunction} decision to one observation of the flow.
     *
     * <p>The order matches the datapack: a decided win (exactly one survivor, at least two
     * participants) is reported first, then the draw (no survivor after the threshold). Both are
     * gated on {@code state matches 4..}, the legacy open-ended range that covers {@link
     * MatchState#RUNNING}, {@link MatchState#FINAL}, {@link MatchState#SETTLE} and {@link
     * MatchState#DEATHMATCH}; every state below {@code 4} is undecided. A single-participant roster
     * never wins, because the legacy rule counted {@code #match_players >= 2}.</p>
     *
     * @param state the state the flow is in
     * @param timer the ticks spent in that state
     * @return the decided outcome, or an empty optional while the round is not decided
     * @throws NullPointerException when {@code state} is {@code null}
     */
    public Optional<Outcome> evaluate(MatchState state, long timer) {
        Objects.requireNonNull(state, "state");
        if (matchPlayers() == 0) {
            // An empty roster has no round to decide: the legacy counters only existed with a sign-up.
            return Optional.empty();
        }
        if (state.code() < MatchState.RUNNING.code()) {
            return Optional.empty();
        }
        if (matchPlayers() >= MIN_PLAYERS_FOR_VICTORY && aliveCount() == 1) {
            return Optional.of(Outcome.VICTORY);
        }
        if (timer >= DRAW_TIMER_TICKS && aliveCount() == 0) {
            return Optional.of(Outcome.DRAW);
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "MatchRoster[players=" + matchPlayers() + ", alive=" + aliveCount() + ", ids=" + ids() + "]";
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("participant id must not be blank");
        }
        return id;
    }
}
