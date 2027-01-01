package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double for {@link RimsRespawnEffects}: records the two effects separately and models a
 * missing arena.
 *
 * <p>The split is the point of the double - a respawn must both re-apply the game mode and move the
 * player, so recording them as one list could not tell a teleport from a spectator switch. A
 * missing arena records no teleport at all and reports {@code false}, exactly like
 * {@code RimsArenaService#sendToSpectatorSpawn} when {@code rims:arena} does not resolve.</p>
 */
final class RecordingRespawnEffects implements RimsRespawnEffects {
    private final List<String> spectators = new ArrayList<>();
    private final List<String> teleports = new ArrayList<>();
    private boolean arenaAvailable = true;

    /** The default: {@code rims:arena} resolves and accepts the teleport. */
    RecordingRespawnEffects() {
    }

    /** {@code rims:arena} does not resolve: the game mode is still applied, the teleport is not. */
    RecordingRespawnEffects withArenaMissing() {
        arenaAvailable = false;
        return this;
    }

    @Override
    public void toSpectator(String id) {
        spectators.add(id);
    }

    @Override
    public boolean sendToSpectatorSpawn(String id) {
        if (arenaAvailable) {
            teleports.add(id);
        }
        return arenaAvailable;
    }

    /** Participants the correction switched back to spectator, in call order. */
    List<String> spectators() {
        return List.copyOf(spectators);
    }

    /** Participants the correction actually moved to the arena spectator spawn, in call order. */
    List<String> teleports() {
        return List.copyOf(teleports);
    }
}
