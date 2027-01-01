package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Test double for {@link RimsEliminationEffects}: records every effect and answers the online
 * question from a fixed participant set.
 *
 * <p>Models the two cases the production adapter has to survive: a participant with no online
 * player (nothing to switch or tell) and a missing arena dimension ({@link #toSpectator(String)}
 * still runs, its teleport reports {@code false}).</p>
 */
final class RecordingEliminationEffects implements RimsEliminationEffects {
    private final Set<String> online = new LinkedHashSet<>();
    private final List<String> spectators = new ArrayList<>();
    private final List<String> broadcasts = new ArrayList<>();
    private boolean arenaAvailable = true;

    RecordingEliminationEffects(String... onlineIds) {
        online.addAll(List.of(onlineIds));
    }

    /** Every participant is offline: the roster-only elimination path. */
    static RecordingEliminationEffects nobodyOnline() {
        return new RecordingEliminationEffects();
    }

    /** {@code rims:arena} does not resolve: the game mode is still applied, the teleport is not. */
    RecordingEliminationEffects withArenaMissing() {
        arenaAvailable = false;
        return this;
    }

    @Override
    public boolean isOnline(String id) {
        return online.contains(id);
    }

    @Override
    public boolean toSpectator(String id) {
        spectators.add(id);
        return arenaAvailable;
    }

    @Override
    public void broadcast(String line) {
        broadcasts.add(line);
    }

    /** Participants the chain asked to park as arena spectators, in call order. */
    List<String> spectators() {
        return List.copyOf(spectators);
    }

    /** Announcements the chain broadcast, in call order. */
    List<String> broadcasts() {
        return List.copyOf(broadcasts);
    }
}
