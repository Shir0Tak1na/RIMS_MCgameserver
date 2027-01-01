package io.github.shir0tak1na.rims.core;

import java.util.List;

/**
 * Pure layout of {@code mapgen v0}: the four legacy colour markers and the one height they sit on.
 *
 * <h2>Why a separate class</h2>
 * <p>{@link RimsMapgenService} owns the Fabric side - asking the {@code StructureTemplateManager}
 * for a template and calling {@code StructureTemplate#placeInWorld} - and therefore cannot run
 * without a server. The offsets, the height and the template ids are plain constants, so they live
 * here and a JUnit test pins them without a Minecraft class.</p>
 *
 * <h2>Coordinates</h2>
 * <p>{@code rims:arena} is the frozen flat preset: one bedrock layer at {@code min_y = -64} plus 128
 * water layers, so the water surface is the block at {@code y = 64}. The four templates are placed
 * on that surface, one per quadrant, {@value #AXIS_OFFSET} blocks out from the arena origin - the
 * same four corners the legacy datapack built its colour pads on, with {@code pubb:} swapped to
 * {@code rims:}.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Immutable and thread-safe.</p>
 */
final class RimsMapgenLayout {
    /** Namespace of the bundled structure templates, matching {@code data/rims/structure/}. */
    static final String TEMPLATE_NAMESPACE = "rims";

    /** Blocks between the arena origin and a template origin on both horizontal axes. */
    static final int AXIS_OFFSET = 16;

    /**
     * Y of every template origin: the top water layer of the frozen flat preset.
     *
     * <p>{@code -64} is bedrock and the 128 water layers above it end here, so a template placed at
     * this height replaces water instead of floating in air or burying itself in stone.</p>
     */
    static final int PLACEMENT_Y = 64;

    /**
     * One template origin: the colour name of the legacy NBT file and its absolute arena coordinates.
     *
     * @param color bare file name under {@code data/rims/structure/}, e.g. {@code blue}
     * @param x blocks east of the arena origin
     * @param y feet height, always {@link #PLACEMENT_Y} for the four shipped slots
     * @param z blocks south of the arena origin
     */
    record Slot(String color, int x, int y, int z) {
        Slot {
            if (color == null || color.isBlank()) {
                throw new IllegalArgumentException("color must not be blank");
            }
        }

        /** The registry id the structure manager is asked for, {@code rims:<color>}. */
        String templateId() {
            return TEMPLATE_NAMESPACE + ":" + color;
        }

        /** {@code rims:blue -> -16, 64, -16}, the shape the mapgen log lines use. */
        String describe() {
            return templateId() + " -> " + x + ", " + y + ", " + z;
        }
    }

    /** North-west quadrant: the legacy blue pad. */
    static final Slot BLUE = new Slot("blue", -AXIS_OFFSET, PLACEMENT_Y, -AXIS_OFFSET);

    /** North-east quadrant: the legacy green pad. */
    static final Slot GREEN = new Slot("green", AXIS_OFFSET, PLACEMENT_Y, -AXIS_OFFSET);

    /** South-west quadrant: the legacy red pad. */
    static final Slot RED = new Slot("red", -AXIS_OFFSET, PLACEMENT_Y, AXIS_OFFSET);

    /** South-east quadrant: the legacy yellow pad. */
    static final Slot YELLOW = new Slot("yellow", AXIS_OFFSET, PLACEMENT_Y, AXIS_OFFSET);

    /** The four slots in the order they are placed: north-west, north-east, south-west, south-east. */
    private static final List<Slot> SLOTS = List.of(BLUE, GREEN, RED, YELLOW);

    private RimsMapgenLayout() {
    }

    /**
     * Every {@code mapgen v0} slot, in placement order, as an immutable snapshot.
     *
     * @return the four colour slots; the list cannot be reordered or shrunk by a caller
     */
    static List<Slot> slots() {
        return SLOTS;
    }
}
