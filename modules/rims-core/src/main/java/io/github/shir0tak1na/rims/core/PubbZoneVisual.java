package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.zone.PubbZonePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws the ring with particles - the server-side visual for vanilla clients.
 *
 * <h2>Why not the world border</h2>
 * <p>The border's texture and its collision both come from the same synced {@code WorldBorder} on the
 * client, so a server cannot show the texture without also giving the client a wall. The players run
 * vanilla clients and the mod is server-side, so the ring is drawn with particles instead: vanilla
 * clients render them, nothing blocks movement, and the damage stays with {@code PubbZoneExposure}.</p>
 *
 * <h2>Shape</h2>
 * <p>Four edges of the ring, sampled every {@link #STEP_BLOCKS} blocks, one red dust particle at the
 * column's surface height plus one above it, so the line reads as a wall from a distance without
 * flooding the client with packets.</p>
 */
final class PubbZoneVisual {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Blocks between two sampled points of one edge. */
    static final int STEP_BLOCKS = 2;

    /** Red dust, the tone of the classic border. */
    private static final DustParticleOptions RING_DUST =
            new DustParticleOptions(DustParticleOptions.REDSTONE_PARTICLE_COLOR, 1.2F);

    private PubbZoneVisual() {
    }

    /**
     * Draws one ring once.
     *
     * @param arena the loaded arena level
     * @param ring the ring to draw
     * @return how many particles were requested
     * @throws NullPointerException when an argument is {@code null}
     */
    static int draw(ServerLevel arena, PubbZonePlan.Ring ring) {
        java.util.Objects.requireNonNull(arena, "arena");
        java.util.Objects.requireNonNull(ring, "ring");
        int half = ring.sizeMilli() / 2;
        int minX = Math.floorDiv(ring.centerXMilli() - half, PubbZonePlan.MILLI);
        int maxX = Math.floorDiv(ring.centerXMilli() + half, PubbZonePlan.MILLI);
        int minZ = Math.floorDiv(ring.centerZMilli() - half, PubbZonePlan.MILLI);
        int maxZ = Math.floorDiv(ring.centerZMilli() + half, PubbZonePlan.MILLI);
        int drawn = 0;
        for (int x = minX; x <= maxX; x += STEP_BLOCKS) {
            drawn += edge(arena, x, minZ);
            drawn += edge(arena, x, maxZ);
        }
        for (int z = minZ; z <= maxZ; z += STEP_BLOCKS) {
            drawn += edge(arena, minX, z);
            drawn += edge(arena, maxX, z);
        }
        LOGGER.debug("[RIMS] ring drawn: size={} samples={}", ring.sizeBlocks(), drawn);
        return drawn;
    }

    /** One column of the wall: a particle on the surface and one two blocks above it. */
    private static int edge(ServerLevel arena, int x, int z) {
        BlockPos column = new BlockPos(x, 0, z);
        int surface = arena.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        arena.sendParticles(RING_DUST, x + 0.5D, surface + 0.5D, z + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        arena.sendParticles(RING_DUST, x + 0.5D, surface + 2.5D, z + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        return 2;
    }
}
