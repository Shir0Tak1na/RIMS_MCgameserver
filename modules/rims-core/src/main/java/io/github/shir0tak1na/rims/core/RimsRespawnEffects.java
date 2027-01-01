package io.github.shir0tak1na.rims.core;

/**
 * The server-side half of the respawn correction, isolated behind a port so
 * {@link RimsRespawnRecovery} runs in a plain JUnit test.
 *
 * <h2>Why a port</h2>
 * <p>The respawn correction is two effects on one already-eliminated player: switch them back to
 * spectator and send them to the arena spectator spawn. Both are the same calls the elimination
 * path makes, so the two halves cannot drift into a spectator who is still standing in the
 * overworld. Only the effects need the server, which keeps the decision testable with a double.
 *</p>
 *
 * <h2>Contract</h2>
 * <p>{@link #toSpectator(String)} must be idempotent - a player who already is a spectator is left
 * alone. {@link #sendToSpectatorSpawn(String)} reports whether the server actually moved the
 * player: a missing {@code rims:arena} dimension returns {@code false} and the participant stays
 * where they respawned, still a spectator. Implementations may assume the caller only asks about
 * an online, eliminated participant.</p>
 *
 * <p>Server thread only; implementations import Minecraft, the interface does not.</p>
 */
interface RimsRespawnEffects {
    /**
     * Switches the participant to spectator; does nothing when they already are one.
     *
     * @param id participant id; the caller only asks about an eliminated participant
     */
    void toSpectator(String id);

    /**
     * Sends the participant to the arena spectator spawn.
     *
     * @param id participant id; the caller only asks about an eliminated participant
     * @return {@code true} when the server moved the player, {@code false} when the arena is
     *         missing or refused the teleport - the caller reports that as a warning
     */
    boolean sendToSpectatorSpawn(String id);
}
