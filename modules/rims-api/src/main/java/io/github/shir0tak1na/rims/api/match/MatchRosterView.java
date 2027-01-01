package io.github.shir0tak1na.rims.api.match;

import java.util.List;

/**
 * Read-only surface of a {@link MatchRoster}: the roster facts a caller may read and nothing that
 * changes them.
 *
 * <h2>Why a separate type</h2>
 * <p>{@link MatchRoster} keeps {@code join}, {@code leave}, {@code eliminate} and {@code clear}
 * public because the round orchestration and its plain unit tests build a roster directly. The
 * office therefore hands out this view instead of the live object: a command, the HUD or the arena
 * service can read the counters, but every roster change goes through
 * {@code RimsMatchOffice#join}, {@code #leave} or {@code #eliminate}. Only that choke point knows
 * that a leave during a running round is an elimination and that the last elimination has to be
 * remembered, so the rule cannot be bypassed by a caller that reached the roster directly.</p>
 *
 * <p>A view is live: it reflects later joins and eliminations of the same roster, because the
 * roster itself sits behind the interface. The list accessors still return an immutable copy in
 * join order, so a caller can neither mutate the roster through them nor observe a half-written
 * collection.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Not thread-safe; server thread only, like
 * {@link MatchRoster}.</p>
 */
public interface MatchRosterView {
    /**
     * Whether {@code id} is registered in this roster, alive or already eliminated.
     *
     * @param id participant id
     * @return {@code true} when the id is in the roster
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean isParticipant(String id);

    /**
     * Whether {@code id} is a participant the roster still counts as alive.
     *
     * @param id participant id
     * @return {@code true} only for a registered participant that was not eliminated or removed
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean isAlive(String id);

    /** Legacy {@code #match_players}: registered participants, minus the leavers. */
    int matchPlayers();

    /** Legacy {@code alive}: participants still alive right now. */
    int aliveCount();

    /** Immutable copy of the participant ids, in join order. */
    List<String> ids();

    /** Immutable copy of the still-alive participant ids, in join order. */
    List<String> aliveIds();
}
