package io.github.shir0tak1na.rims.core;

import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Respawn correction for an eliminated participant: re-apply SPECTATOR <em>and</em> send the player
 * back to the arena spectator spawn.
 *
 * <h2>Why the teleport belongs here</h2>
 * <p>An elimination switches the player to spectator and parks them at the arena spectator spawn.
 * The death screen replaces the player with a fresh one at the respawn point, and on the live
 * server that point was the overworld spawn: re-applying only {@code SPECTATOR} left an eliminated
 * participant standing in the overworld at {@code (-325, 73, 94)} while
 * {@code execute if dimension rims:arena} no longer matched. The respawn therefore repeats both
 * halves of the elimination through the same {@code sendToSpectatorSpawn} call the elimination
 * path uses, so an eliminated participant always ends up parked in the arena again.</p>
 *
 * <h2>Contract</h2>
 * <p>Only a participant the round already eliminated is touched; anybody else - a survivor,
 * somebody who never joined - is left exactly as they respawned. The call is idempotent: a second
 * invocation re-applies the game mode (already applied) and teleports again, and neither changes
 * the roster. A missing arena still leaves the player a spectator and only skips the teleport,
 * reported as a warning exactly like the elimination path.</p>
 *
 * <p>Pure Java: the server side arrives as {@link RimsRespawnEffects}. Server thread only.</p>
 */
final class RimsRespawnRecovery {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** What one respawn correction did, so the listener logs the right line. */
    enum Outcome {
        /** The player is not an eliminated participant; nothing was touched. */
        NOT_ELIMINATED,
        /** The game mode was re-applied and the player moved back into the arena. */
        PARKED,
        /** The game mode was re-applied, but the arena is missing so the player could not be moved. */
        SPECTATOR_ONLY
    }

    private RimsRespawnRecovery() {
    }

    /**
     * Re-parks one eliminated participant after the respawn screen, or reports that there was
     * nothing to correct.
     *
     * @param office the round the participant belongs to
     * @param id participant id
     * @param effects the server-side half of the correction
     * @return what the correction did, and whether the teleport itself happened
     * @throws NullPointerException when {@code office}, {@code id} or {@code effects} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    static Outcome recover(RimsMatchOffice office, String id, RimsRespawnEffects effects) {
        Objects.requireNonNull(office, "office");
        Objects.requireNonNull(effects, "effects");
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (!office.isEliminated(id)) {
            return Outcome.NOT_ELIMINATED;
        }
        // Same order as the elimination path: the game mode first, then the arena spawn, so a refused
        // teleport still leaves the player unable to keep fighting where they respawned.
        effects.toSpectator(id);
        if (!effects.sendToSpectatorSpawn(id)) {
            LOGGER.warn("[RIMS] {} respawned as an eliminated participant but could not be parked in the"
                    + " arena; the participant is SPECTATOR and stays where they respawned",
                    RimsCore.MOD_ID, id);
            return Outcome.SPECTATOR_ONLY;
        }
        LOGGER.info("[RIMS] {} re-applied SPECTATOR and sent eliminated participant {} back to the arena"
                + " spectator spawn after respawn", RimsCore.MOD_ID, id, id);
        return Outcome.PARKED;
    }
}
