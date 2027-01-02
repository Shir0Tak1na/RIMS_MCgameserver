package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.zone.PubbZonePlan;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Drives the vanilla world border of the arena level from the zone plan, as a visual.
 *
 * <h2>Why the vanilla border</h2>
 * <p>It is the cheapest way to draw the ring: the client already renders the red force field, and in
 * 26.x the border is stored in the level's own {@code SavedDataStorage}, so {@code rims:arena}'s
 * border never touches the overworld's.</p>
 *
 * <h2>What it costs</h2>
 * <p>The border is not only a texture: {@code Entity} treats {@code WorldBorder#getCollisionShape()}
 * as a wall, so players outside are pushed back in and cannot walk further out. The legacy ring was a
 * pure display and let players stand in the fog, so adopting the border changes that rule - the
 * distance term of the damage model can only grow as far as the shrink left a player outside.</p>
 *
 * <p>The border's own damage is disabled ({@code damagePerBlock = 0}, {@code safeZone = size}) so the
 * damage stays with {@code PubbZoneExposure}.</p>
 */
final class PubbZoneBorder {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** The vanilla default size, restored when the ring is cleared. */
    private static final double VANILLA_DEFAULT_SIZE = 29_999_984.0D;

    private PubbZoneBorder() {
    }

    /**
     * Sets the arena border to one ring.
     *
     * @param arena the loaded arena level
     * @param centerX the ring centre x in blocks
     * @param centerZ the ring centre z in blocks
     * @param size the ring size in blocks
     * @return the applied border, empty when the level is {@code null}
     * @throws NullPointerException when {@code arena} is {@code null}
     */
    static Optional<WorldBorder> apply(ServerLevel arena, double centerX, double centerZ, int size) {
        java.util.Objects.requireNonNull(arena, "arena");
        WorldBorder border = arena.getWorldBorder();
        border.setCenter(centerX, centerZ);
        border.setSize(size);
        border.setDamagePerBlock(0.0D);
        border.setSafeZone(size);
        border.setWarningBlocks(0);
        return Optional.of(border);
    }

    /**
     * Applies one tier of the zone plan at the arena centre.
     *
     * @param arena the loaded arena level
     * @param tier 1..6
     * @return the ring that was applied, empty when the tier has size zero or the level is absent
     */
    static Optional<PubbZonePlan.Ring> applyTier(ServerLevel arena, int tier) {
        java.util.Objects.requireNonNull(arena, "arena");
        int size = PubbZonePlan.targetSizeMilli(tier) / PubbZonePlan.MILLI;
        if (size <= 0) {
            return Optional.empty();
        }
        // The arena centre sits on the (0,0) block centre, the same convention as the zone plan.
        PubbZonePlan.Ring ring = new PubbZonePlan.Ring(500, 500, size * PubbZonePlan.MILLI);
        apply(arena, 0.5D, 0.5D, size);
        LOGGER.info("[RIMS] world border set: tier={} size={} centre=0.5,0.5", tier, size);
        return Optional.of(ring);
    }

    /**
     * Restores the vanilla default border.
     *
     * @param arena the loaded arena level
     * @return the border that was reset
     * @throws NullPointerException when {@code arena} is {@code null}
     */
    static WorldBorder reset(ServerLevel arena) {
        java.util.Objects.requireNonNull(arena, "arena");
        WorldBorder border = arena.getWorldBorder();
        border.setSize(VANILLA_DEFAULT_SIZE);
        border.setDamagePerBlock(0.0D);
        border.setSafeZone(0.0D);
        LOGGER.info("[RIMS] world border reset to the vanilla default");
        return border;
    }
}
