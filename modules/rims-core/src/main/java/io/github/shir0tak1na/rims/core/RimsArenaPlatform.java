package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of the arena spawn platform: the {@code 15x15} slab laid one layer below
 * {@link RimsArenaPlacement#ARENA_SPAWN}.
 *
 * <h2>Why a separate class</h2>
 * <p>{@link RimsArenaService} turns these cells into {@code BlockPos} instances and calls
 * {@code ServerLevel#setBlock}, which needs a running server. The enumeration itself - count,
 * center, layer and boundary - is plain arithmetic, so it lives here and a JUnit test pins it
 * without a Minecraft class.</p>
 *
 * <h2>One layer only</h2>
 * <p>The platform is a single horizontal layer, not a box: the reset restores exactly this layer and
 * never rolls back blocks a player placed above or below it. The column beneath the platform stays
 * untouched as well - the frozen {@code rims:arena} preset keeps its own blocks there, and filling
 * the water below is a later map-generation slice, not this one.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Immutable and thread-safe.</p>
 */
final class RimsArenaPlatform {
    /** Edge length of the square platform in blocks; odd, so the spawn column is a cell, not a corner. */
    static final int SIZE = 15;

    /** Cells between the center and the outer edge: {@code (15 - 1) / 2 = 7}. */
    static final int HALF_EXTENT = SIZE / 2;

    /** X of the platform center, the arena spawn column: {@code 0}. */
    static final int CENTER_X = (int) RimsArenaPlacement.ARENA_SPAWN.x();

    /** Z of the platform center, the arena spawn column: {@code 0}. */
    static final int CENTER_Z = (int) RimsArenaPlacement.ARENA_SPAWN.z();

    /** Feet height of the arena spawn: {@code 100}; the platform is the block a player stands on. */
    static final int SPAWN_Y = (int) RimsArenaPlacement.ARENA_SPAWN.y();

    /** The one layer the platform occupies: directly below the spawn feet, so {@code 99}. */
    static final int Y = SPAWN_Y - 1;

    /** One platform block in absolute arena coordinates. */
    record Cell(int x, int y, int z) {
    }

    private static final List<Cell> CELLS = enumerate();

    private RimsArenaPlatform() {
    }

    /**
     * Every platform cell, north-to-south inside west-to-east order, as an immutable snapshot.
     *
     * <p>The list is built once and never written again, so repeated calls return the same
     * {@code SIZE * SIZE} cells and a caller cannot shrink or reorder the platform.</p>
     *
     * @return all {@value #SIZE} times {@value #SIZE} cells of the one platform layer
     */
    static List<Cell> cells() {
        return CELLS;
    }

    /**
     * Whether {@code (x, y, z)} belongs to the platform, i.e. whether a reset may touch that block.
     *
     * @param x block x in {@code rims:arena}
     * @param y block y in {@code rims:arena}; only {@link #Y} is inside
     * @param z block z in {@code rims:arena}
     * @return {@code true} for the {@value #SIZE} times {@value #SIZE} cells of layer {@link #Y}
     */
    static boolean contains(int x, int y, int z) {
        return y == Y
                && x >= CENTER_X - HALF_EXTENT && x <= CENTER_X + HALF_EXTENT
                && z >= CENTER_Z - HALF_EXTENT && z <= CENTER_Z + HALF_EXTENT;
    }

    private static List<Cell> enumerate() {
        List<Cell> cells = new ArrayList<>(SIZE * SIZE);
        for (int x = CENTER_X - HALF_EXTENT; x <= CENTER_X + HALF_EXTENT; x++) {
            for (int z = CENTER_Z - HALF_EXTENT; z <= CENTER_Z + HALF_EXTENT; z++) {
                cells.add(new Cell(x, Y, z));
            }
        }
        return List.copyOf(cells);
    }
}
