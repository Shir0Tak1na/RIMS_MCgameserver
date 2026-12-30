package io.github.shir0tak1na.rims.spike.recovery;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Explicit allowlist of vanilla player NBT fields this experiment may persist and overwrite. */
public final class SnapshotFieldPolicy {
    public static final Set<String> OWNED_FIELDS = Set.of(
            "Inventory", "SelectedItemSlot",
            "XpLevel", "XpP", "XpTotal", "XpSeed",
            "Health", "AbsorptionAmount",
            "foodLevel", "foodSaturationLevel", "foodExhaustionLevel", "foodTickTimer",
            "active_effects", "post_effects",
            "abilities", "playerGameType", "FallFlying",
            "Dimension", "Pos", "Rotation", "Motion");
    public static final Set<String> SAFE_RETURN_DROPPED_FIELDS = Set.of("Dimension", "Pos", "Rotation", "Motion", "FallFlying");
    private SnapshotFieldPolicy() {}

    public static List<String> discarded(Collection<String> presentFields) {
        List<String> dropped = new ArrayList<>();
        for (String field : presentFields) if (!OWNED_FIELDS.contains(field)) dropped.add(field);
        dropped.sort(String::compareTo);
        return List.copyOf(dropped);
    }

    public static List<String> retained(Collection<String> presentFields) {
        List<String> kept = new ArrayList<>();
        for (String field : presentFields) if (OWNED_FIELDS.contains(field)) kept.add(field);
        kept.sort(String::compareTo);
        return List.copyOf(kept);
    }
}
