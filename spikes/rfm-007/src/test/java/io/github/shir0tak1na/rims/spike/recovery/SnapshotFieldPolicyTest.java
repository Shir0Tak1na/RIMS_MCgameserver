package io.github.shir0tak1na.rims.spike.recovery;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SnapshotFieldPolicyTest {
    @Test void allowlistKeepsRecoveryFieldsAndDropsUnownedOrSensitiveFields() {
        List<String> observed = List.of("Brain", "post_effects", "SleepTimer", "Invulnerable", "FallFlying", "PortalCooldown", "AbsorptionAmount",
                "abilities", "recipeBook", "DeathTime", "XpSeed", "XpTotal", "UUID", "playerGameType", "seenCredits", "Motion", "Health",
                "foodSaturationLevel", "fall_distance", "Air", "OnGround", "Dimension", "Rotation", "XpLevel", "warden_spawn_tracker",
                "Score", "Pos", "Fire", "XpP", "EnderItems", "attributes", "DataVersion", "foodLevel", "foodExhaustionLevel",
                "spawn_extra_particles_on_fall", "HurtTime", "SelectedItemSlot", "Inventory", "foodTickTimer");
        List<String> kept = SnapshotFieldPolicy.retained(observed);
        for (String field : List.of("Inventory", "SelectedItemSlot", "XpLevel", "XpP", "XpTotal", "Health", "foodLevel", "foodSaturationLevel", "abilities", "playerGameType", "Dimension", "Pos", "Rotation", "Motion")) assertTrue(kept.contains(field), field);
        List<String> dropped = SnapshotFieldPolicy.discarded(observed);
        for (String field : List.of("UUID", "recipeBook", "EnderItems", "Brain", "attributes", "Score", "DataVersion", "DeathTime", "warden_spawn_tracker")) assertTrue(dropped.contains(field), field);
        for (String field : dropped) assertFalse(kept.contains(field), field);
        assertEquals(kept.size() + dropped.size(), observed.size());
        assertEquals(List.of("Inventory", "SelectedItemSlot"), SnapshotFieldPolicy.retained(List.of("SelectedItemSlot", "UUID", "Inventory")));
    }

    @Test void safeReturnKeepsOnlyNonLocationOwnedFields() throws Exception {
        assertTrue(SnapshotFieldPolicy.OWNED_FIELDS.containsAll(SnapshotFieldPolicy.SAFE_RETURN_DROPPED_FIELDS));
        assertEquals(Set.of("Dimension", "Pos", "Rotation", "Motion", "FallFlying"), SnapshotFieldPolicy.SAFE_RETURN_DROPPED_FIELDS);
        assertFalse(SnapshotFieldPolicy.OWNED_FIELDS.contains("UUID"));
        assertFalse(SnapshotFieldPolicy.OWNED_FIELDS.contains("EnderItems"));
        assertFalse(SnapshotFieldPolicy.OWNED_FIELDS.contains("attributes"));
        assertFalse(SnapshotFieldPolicy.OWNED_FIELDS.contains("fabric:attachments"));
        assertTrue(SnapshotFieldPolicy.OWNED_FIELDS.contains("Inventory"));
        assertTrue(SnapshotFieldPolicy.OWNED_FIELDS.contains("Health"));
        assertTrue(SnapshotFieldPolicy.OWNED_FIELDS.contains("XpLevel"));
        assertTrue(SnapshotFieldPolicy.retained(List.of()).isEmpty());
        assertTrue(SnapshotFieldPolicy.discarded(List.of()).isEmpty());
    }
}
