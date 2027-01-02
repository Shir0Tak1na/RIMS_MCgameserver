package io.github.shir0tak1na.rims.games.pubb.map;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The indoor loot points of the legacy map modules, transcribed once.
 *
 * <h2>Source</h2>
 * <p>{@code main:data/pubb/function/mapgen/indoor/<module>.mcfunction}: every line summons a marker
 * armor stand at {@code ~dx ~dy ~dz}. The {@code ~} base is the module origin and its bottom face -
 * {@code indoor_at_job} does {@code execute positioned $(x) $(y) $(z) run function $(indoor)} - so a
 * point is {@code (module.x + dx, module.y + dy, module.z + dz)} in world blocks.</p>
 *
 * <h2>Shape</h2>
 * <p>Eight modules carry points (endfield, iceground, jungle, kindom, mountain, pond, sand, snowdin);
 * the other 23 modules have none. The comment in the legacy files explains the selection rule: a solid
 * block under the point, two blocks of headroom, cover within fourteen blocks and at least three blocks
 * from the module edge - that is why the point tables are data and not derived geometry.</p>
 *
 * <p>The legacy headers still say "weights n/1000"; the registry has since grown to 2477, so those
 * numbers are stale comments, not the current probabilities. The coordinates are the authoritative
 * part and are copied verbatim.</p>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbIndoorPoints {
    /** Edge of a module in blocks; every offset must stay inside one module. */
    public static final int MODULE_EDGE = PubbMapPlan.CELL;

    /**
     * One indoor loot point, relative to the module origin and bottom face.
     *
     * @param dx offset along x, {@code 0..47}
     * @param dy offset above the module bottom face, {@code >= 0}
     * @param dz offset along z, {@code 0..47}
     */
    public record Point(int dx, int dy, int dz) {
        public Point {
            if (dx < 0 || dx >= MODULE_EDGE) {
                throw new IllegalArgumentException("dx outside the module: " + dx);
            }
            if (dz < 0 || dz >= MODULE_EDGE) {
                throw new IllegalArgumentException("dz outside the module: " + dz);
            }
            if (dy < 0) {
                throw new IllegalArgumentException("dy below the module bottom face: " + dy);
            }
        }
    }

    /** Points by module id, in the legacy declaration order. */
    private static final Map<String, List<Point>> LEGACY = legacy();

    private PubbIndoorPoints() {
    }

    private static Map<String, List<Point>> legacy() {
        Map<String, List<Point>> table = new LinkedHashMap<>();
        table.put("endfield", List.of(new Point(26, 10, 24), new Point(20, 15, 24), new Point(18, 19, 18), new Point(15, 9, 28), new Point(7, 5, 42), new Point(33, 3, 40), new Point(12, 4, 37)));
        table.put("iceground", List.of(new Point(13, 21, 36), new Point(30, 21, 34), new Point(19, 21, 35), new Point(10, 21, 26), new Point(24, 21, 35)));
        table.put("jungle", List.of(new Point(7, 5, 14), new Point(8, 5, 30), new Point(9, 5, 23), new Point(13, 5, 16), new Point(13, 5, 37), new Point(17, 5, 21), new Point(17, 5, 29), new Point(24, 5, 23)));
        table.put("kindom", List.of(new Point(28, 4, 25), new Point(6, 8, 10), new Point(8, 8, 43), new Point(3, 4, 3), new Point(3, 4, 18)));
        table.put("mountain", List.of(new Point(18, 5, 20), new Point(28, 7, 14), new Point(44, 10, 15), new Point(20, 7, 15), new Point(33, 8, 13)));
        table.put("pond", List.of(new Point(42, 10, 23), new Point(31, 4, 19), new Point(16, 6, 38), new Point(31, 4, 24), new Point(36, 4, 21)));
        table.put("sand", List.of(new Point(27, 7, 27), new Point(28, 7, 12), new Point(30, 6, 6), new Point(26, 7, 18), new Point(31, 7, 17)));
        table.put("snowdin", List.of(new Point(42, 6, 36), new Point(5, 7, 11), new Point(7, 9, 43), new Point(40, 6, 41), new Point(12, 9, 39)));
        return Map.copyOf(table);
    }

    /**
     * The indoor loot points of one module.
     *
     * @param moduleId registry id, for example {@code pond}
     * @return the points in declaration order; empty when the module has none
     * @throws NullPointerException when {@code moduleId} is {@code null}
     */
    public static List<Point> forModule(String moduleId) {
        Objects.requireNonNull(moduleId, "moduleId");
        return LEGACY.getOrDefault(moduleId, List.of());
    }

    /**
     * The indoor loot points behind a legacy indoor function id.
     *
     * @param indoorFunction legacy function id, for example {@code pubb:mapgen/indoor/pond}
     * @return the points, empty when the id is unknown or the module has none
     * @throws NullPointerException when {@code indoorFunction} is {@code null}
     */
    public static List<Point> forFunction(String indoorFunction) {
        Objects.requireNonNull(indoorFunction, "indoorFunction");
        int slash = indoorFunction.lastIndexOf('/');
        String moduleId = slash < 0 ? indoorFunction : indoorFunction.substring(slash + 1);
        return forModule(moduleId);
    }

    /** How many modules carry indoor points. */
    public static int moduleCount() {
        return LEGACY.size();
    }

    /** How many points the legacy tables hold in total. */
    public static int totalPoints() {
        int total = 0;
        for (List<Point> points : LEGACY.values()) {
            total += points.size();
        }
        return total;
    }
}
