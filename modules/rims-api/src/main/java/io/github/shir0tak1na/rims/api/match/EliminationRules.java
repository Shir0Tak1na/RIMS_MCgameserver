package io.github.shir0tak1na.rims.api.match;

import java.util.Objects;

/**
 * Death-to-elimination rule: the pure-Java gate of the legacy {@code pubb:game/check.mcfunction}
 * death branch and of {@code pubb:game/eliminate}.
 *
 * <h2>Legacy contract</h2>
 * <p>Every tick the frozen datapack looked for players that still carried the {@code alive} tag and
 * whose {@code rims_death} objective was at least {@code 1}, and sent each of them to
 * {@code pubb:game/eliminate}. That function removed the {@code alive} tag, marked the player as
 * eliminated, switched them to spectator, announced the elimination and recounted the survivors.
 * The round outcome was not decided there: {@code check.mcfunction} asked
 * {@link MatchRoster#evaluate(MatchState, long)} on the same tick, which is why the mod-side death
 * listener only has to feed the roster and let the existing {@code pubb:game/flow} chain decide.</p>
 *
 * <p>Only the phase gate lives in this class, because the roster bookkeeping belongs to
 * {@link MatchRoster#eliminate(String)} and the spectator switch, announcement and recount belong
 * to the server wiring. The gate is the legacy {@code state matches 4..}: a death during
 * {@link MatchState#IDLE}, {@link MatchState#CLEARING}, {@link MatchState#BUILDING} or
 * {@link MatchState#AIRDROP} is a lobby, build or drop accident and must never eliminate anybody.</p>
 *
 * <p>Pure Java: no Minecraft type is imported, so the whole state/participant/alive matrix is
 * locked by a plain JUnit test. Not thread-safe; server thread only, like {@link MatchFlow}.</p>
 */
public final class EliminationRules {
    private EliminationRules() {
    }

    /**
     * Whether one death eliminates the dead player right now.
     *
     * <p>The three conditions are the legacy ones: the round must be in a playing phase
     * ({@code state matches 4..}, which covers {@link MatchState#RUNNING}, {@link MatchState#FINAL},
     * {@link MatchState#SETTLE} and {@link MatchState#DEATHMATCH}), the player must be registered in
     * the roster, and the roster must still count them alive. An already eliminated participant
     * cannot be eliminated twice, and an unregistered player - a spectator, an operator or a player
     * who joined the server but not the round - is never touched.</p>
     *
     * @param state state the flow is in
     * @param participant whether the dead player is registered in the round's roster
     * @param alive whether the roster still counts that player as alive
     * @return {@code true} only for a still-alive participant in a playing phase
     * @throws NullPointerException when {@code state} is {@code null}
     */
    public static boolean shouldEliminate(MatchState state, boolean participant, boolean alive) {
        Objects.requireNonNull(state, "state");
        return state.code() >= MatchState.RUNNING.code() && participant && alive;
    }

    /**
     * Convenience overload that reads the two roster facts from {@code roster} itself.
     *
     * <p>Takes the read-only {@link MatchRosterView} the round orchestration publishes, so the same
     * gate works for the death listener and for a command without either of them being able to
     * change the roster through it.</p>
     *
     * @param state state the flow is in
     * @param roster the round's roster, read through its read-only view
     * @param id participant id of the dead player
     * @return {@code true} only for a still-alive participant in a playing phase
     * @throws NullPointerException when {@code state} or {@code roster} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    public static boolean shouldEliminate(MatchState state, MatchRosterView roster, String id) {
        Objects.requireNonNull(roster, "roster");
        return shouldEliminate(state, roster.isParticipant(id), roster.isAlive(id));
    }
}
