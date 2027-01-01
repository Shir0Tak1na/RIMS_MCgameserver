package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Test double for the server half of a pre-arena restore: records every step in call order so a test
 * can assert the order, the payload and the failure handling without a server or a player.
 */
final class RecordingArenaRestoreEffects implements RimsArenaRestore.Effects<String> {
    private final Set<String> onlineIds = new LinkedHashSet<>();
    private final Set<String> unrestorableIds = new LinkedHashSet<>();
    private final List<String> calls = new ArrayList<>();
    private boolean itemsSucceed = true;
    private boolean positionSucceeds = true;
    private boolean gameModeSucceeds = true;
    private boolean purgeSucceeds = true;

    RecordingArenaRestoreEffects withOnline(String... ids) {
        onlineIds.addAll(List.of(ids));
        return this;
    }

    /** Marks ids that are online but cannot take the state back, e.g. a player on the death screen. */
    RecordingArenaRestoreEffects withUnrestorable(String... ids) {
        unrestorableIds.addAll(List.of(ids));
        return this;
    }

    RecordingArenaRestoreEffects withItemsFailing() {
        itemsSucceed = false;
        return this;
    }

    RecordingArenaRestoreEffects withPurgeFailing() {
        purgeSucceeds = false;
        return this;
    }

    RecordingArenaRestoreEffects withPositionFailing() {
        positionSucceeds = false;
        return this;
    }

    RecordingArenaRestoreEffects withGameModeFailing() {
        gameModeSucceeds = false;
        return this;
    }

    /** Every step recorded as {@code step:id:payload}, in the order the orchestration ran them. */
    List<String> calls() {
        return List.copyOf(calls);
    }

    @Override
    public boolean online(String id) {
        return onlineIds.contains(id);
    }

    @Override
    public boolean restorable(String id) {
        return !unrestorableIds.contains(id);
    }

    @Override
    public boolean purgeItems(String id) {
        calls.add("purge:" + id);
        return purgeSucceeds;
    }

    @Override
    public boolean restoreItems(String id, String items) {
        calls.add("items:" + id + ":" + items);
        return itemsSucceed;
    }

    @Override
    public boolean restorePosition(String id, String dimensionId, double x, double y, double z,
            float yaw, float pitch) {
        calls.add("position:" + id + ":" + dimensionId + ":" + x + "," + y + "," + z);
        return positionSucceeds;
    }

    @Override
    public boolean restoreGameMode(String id, String gameMode) {
        calls.add("mode:" + id + ":" + gameMode);
        return gameModeSucceeds;
    }
}
