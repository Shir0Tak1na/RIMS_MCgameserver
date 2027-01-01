package io.github.shir0tak1na.rims.api.match;

import java.util.Objects;

/**
 * Interference-weapon gate: the pure-Java rule that decides whether one PUBB interference hit may
 * touch a player at all.
 *
 * <h2>Why the weapons need a gate</h2>
 * <p>The six interference weapons (pollution, erosion, shuffler, qilin, corruption, disarm) are
 * ordinary typed items, so a player can carry one around the lobby, the build phase or any other
 * dimension and still hit somebody with it. The legacy datapack only ever ran the weapon bodies
 * inside a live round; without a gate the migrated items would also fire during a lobby fight, in
 * the overworld and against spectators who are no longer part of the round.</p>
 *
 * <h2>Contract</h2>
 * <p>One hit triggers an interference effect only when <em>all four</em> of these hold, for the
 * attacker and for the target independently:</p>
 * <ul>
 *   <li>the round is in a playing phase - {@code state matches 4..}, the legacy open-ended range
 *       that covers {@link MatchState#RUNNING}, {@link MatchState#FINAL}, {@link MatchState#SETTLE}
 *       and {@link MatchState#DEATHMATCH};</li>
 *   <li>the player is registered in the round roster;</li>
 *   <li>the roster still counts that player alive (an eliminated spectator is not a valid target
 *       and no longer a valid attacker);</li>
 *   <li>the player is standing in {@code rims:arena}.</li>
 * </ul>
 * <p>A refused hit is silent: the caller returns no tool and the damage stays a plain hit. Nothing
 * is announced and no error is raised, because a lobby swing with a PUBB item is normal gameplay.</p>
 *
 * <h2>Why one class</h2>
 * <p>The attacker half is evaluated where the attacker is visible - the tool resolver that sees the
 * attacker main hand - and the target half where the victim is visible - the Fabric adapter. Both
 * callers share these predicates, so one rule decides both sides, and the whole boolean matrix is
 * locked by a plain JUnit test without a server, a level or a player.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Not thread-safe; server thread only, like
 * {@link MatchFlow}.</p>
 */
public final class PubbAttackGate {
    private PubbAttackGate() {
    }

    /**
     * Whether one interference hit may apply its effect, from both sides of the hit.
     *
     * <p>The conjunction of {@link #attackerAllowed} and {@link #targetAllowed}: the resolver checks
     * the attacker half without knowing the victim, the adapter checks the victim half and then
     * applies the tool, and together they are exactly this rule.</p>
     *
     * @param state state the round flow is in
     * @param attackerParticipant whether the attacker is registered in the roster
     * @param attackerAlive whether the roster still counts the attacker alive
     * @param attackerInArena whether the attacker is standing in {@code rims:arena}
     * @param targetParticipant whether the target is registered in the roster
     * @param targetAlive whether the roster still counts the target alive
     * @param targetInArena whether the target is standing in {@code rims:arena}
     * @return {@code true} only when the round is playing and both sides are alive arena participants
     * @throws NullPointerException when {@code state} is {@code null}
     */
    public static boolean allows(MatchState state,
            boolean attackerParticipant, boolean attackerAlive, boolean attackerInArena,
            boolean targetParticipant, boolean targetAlive, boolean targetInArena) {
        return attackerAllowed(state, attackerParticipant, attackerAlive, attackerInArena)
                && targetAllowed(state, targetParticipant, targetAlive, targetInArena);
    }

    /**
     * The attacker half of {@link #allows}: the hand that swings must belong to a live participant
     * inside the arena during a playing phase.
     *
     * @param state state the round flow is in
     * @param participant whether the attacker is registered in the roster
     * @param alive whether the roster still counts the attacker alive
     * @param inArena whether the attacker is standing in {@code rims:arena}
     * @return {@code true} only for a live arena participant in a playing phase
     * @throws NullPointerException when {@code state} is {@code null}
     */
    public static boolean attackerAllowed(MatchState state, boolean participant, boolean alive,
            boolean inArena) {
        return allowed(state, participant, alive, inArena);
    }

    /**
     * The target half of {@link #allows}: the victim must be a live participant inside the arena
     * during a playing phase, so a lobby player, an operator or an eliminated spectator is never
     * polluted, eroded, shuffled, disarmed or corrupted.
     *
     * @param state state the round flow is in
     * @param participant whether the target is registered in the roster
     * @param alive whether the roster still counts the target alive
     * @param inArena whether the target is standing in {@code rims:arena}
     * @return {@code true} only for a live arena participant in a playing phase
     * @throws NullPointerException when {@code state} is {@code null}
     */
    public static boolean targetAllowed(MatchState state, boolean participant, boolean alive,
            boolean inArena) {
        return allowed(state, participant, alive, inArena);
    }

    private static boolean allowed(MatchState state, boolean participant, boolean alive,
            boolean inArena) {
        Objects.requireNonNull(state, "state");
        return state.code() >= MatchState.RUNNING.code() && participant && alive && inArena;
    }
}
