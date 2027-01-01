package io.github.shir0tak1na.rims.core;

/**
 * The server-side half of one elimination, isolated behind a port so the elimination chain runs
 * without a running server and every effect is observable in a plain JUnit test.
 *
 * <h2>Why a port</h2>
 * <p>{@link RimsEliminationChain} owns the decision - roster elimination, the remembered last
 * elimination and what the survivor count is afterwards. Only three things need the server:
 * knowing whether the participant has an online player, parking that player as an arena spectator
 * and broadcasting the announcement. Expressing them as an interface keeps the chain Minecraft-free
 * and lets both the death listener and {@code /pubbgame eliminate} go through one implementation,
 * so the two paths cannot drift apart.</p>
 *
 * <h2>Contract</h2>
 * <p>{@link #toSpectator(String)} switches the game mode <strong>and</strong> moves the player; the
 * game mode is applied even when the arena dimension is missing, so its return value only reports
 * whether the teleport itself happened. An implementation must tolerate a participant with no
 * online player - the chain asks {@link #isOnline(String)} first and then skips both effects.</p>
 *
 * <p>Server thread only; implementations import Minecraft, the interface does not.</p>
 */
interface RimsEliminationEffects {
    /**
     * Whether {@code id} currently has an online player on this server.
     *
     * @param id participant id
     * @return {@code true} when the participant can be switched and teleported right now
     */
    boolean isOnline(String id);

    /**
     * Switches the participant to spectator and parks them at the arena spectator spawn.
     *
     * @param id participant id; the chain only calls this for an online participant
     * @return {@code true} when the player was moved into the arena, {@code false} when the arena is
     *         missing or refused the teleport - the spectator switch still happened
     */
    boolean toSpectator(String id);

    /**
     * Announces one elimination to every player on the server, in the elimination colour.
     *
     * <p>The implementation renders the line and must not change its text: the announcement is
     * player-visible round chat, and a bare {@code Component.literal} reaches the client white.
     * The method names the meaning instead of taking a colour, so a future victory, join or leave
     * announcement gets its own colour instead of reusing this one.</p>
     *
     * @param line the complete chat line, already formatted
     */
    void announceElimination(String line);
}
