package io.github.shir0tak1na.rims.games.pubb.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * The build plan of one arena map: 25 ordered slots, each with a template, a position and a rotation.
 *
 * <h2>Why a plan instead of placing while drawing</h2>
 * <p>The legacy {@code mapgen} drew a module and placed it in the same tick, so the only record of what
 * the map was supposed to be was the world itself: a failed placement, a retry or a rebuild could not
 * be compared against anything. A plan is that record - deterministic from a seed, printable in one
 * line, and diffable in a test - and the executor of the next slice is a dumb consumer of it.</p>
 *
 * <h2>What is legacy and what is new</h2>
 * <ul>
 *   <li>legacy: the 5x5 grid of 48-block cells over {@code x,z in -120..119}, the per-cell weighted
 *       pick with replacement, the module base y, and the rotation names;</li>
 *   <li>new: the plan is generated from a {@code long} seed, so the same seed yields the same plan.
 *       The legacy generator used {@code random value} with no seed and was not reproducible; that
 *       requirement comes from the review, not from the old datapack.</li>
 * </ul>
 *
 * <h2>Selection semantics</h2>
 * <p>The legacy pick drew {@code random value 1..totalWeight} and walked the registry subtracting each
 * weight, so module {@code M} owns exactly {@code w(M)} consecutive values of that range. This class
 * reproduces that mapping with {@link Random#nextInt(int)} + 1 over the same registry order, so the
 * probability of every module is unchanged ({@code w / total}) - only the source of randomness is now
 * a seeded {@link Random}.</p>
 *
 * <p>Pure Java: no Minecraft type is imported, so the whole plan is a plain unit test.</p>
 */
public final class PubbMapPlan {
    /** Cells per side of the grid: {@code 5 x 5 = 25} modules. */
    public static final int GRID = 5;

    /** Edge length of one module cell in blocks. */
    public static final int CELL = 48;

    /** Total slots of one plan, {@code GRID * GRID}. */
    public static final int SLOTS = GRID * GRID;

    /** Width and height of the map in blocks, {@code CELL * GRID}. */
    public static final int SIZE = CELL * GRID;

    /** Lowest block coordinate of the map, inclusive. */
    public static final int MIN = -120;

    /** Highest block coordinate of the map, inclusive ({@code MIN + SIZE - 1}). */
    public static final int MAX = MIN + SIZE - 1;

    /**
     * The four place-template rotations, in the order the legacy {@code random value 1..4} mapped to them
     * ({@code 1 = none}, {@code 2 = clockwise_90}, {@code 3 = 180}, {@code 4 = counterclockwise_90}).
     */
    public enum Rotation {
        /** No rotation. */
        NONE("none"),
        /** Quarter turn clockwise. */
        CLOCKWISE_90("clockwise_90"),
        /** Half turn. */
        HALF_180("180"),
        /** Quarter turn counter-clockwise. */
        COUNTERCLOCKWISE_90("counterclockwise_90");

        private final String legacyName;

        Rotation(String legacyName) {
            this.legacyName = legacyName;
        }

        /** The name the legacy {@code place template} macro used. */
        public String legacyName() {
            return legacyName;
        }
    }

    /**
     * One slot of the plan.
     *
     * @param index slot number 0..24, in build order
     * @param moduleId registry id of the chosen module
     * @param templateId structure template to place
     * @param x west edge of the cell (the template minimum corner)
     * @param y bottom face of the template
     * @param z north edge of the cell (the template minimum corner)
     * @param rotation rotation the template is placed with
     * @param indoorFunction legacy indoor loot-point function, {@code null} when the module has none
     * @param pit whether this slot needs the underground carve
     */
    public record Slot(int index, String moduleId, String templateId, int x, int y, int z,
            Rotation rotation, String indoorFunction, boolean pit) {
        public Slot {
            if (index < 0 || index >= SLOTS) {
                throw new IllegalArgumentException("slot index out of range: " + index);
            }
            Objects.requireNonNull(moduleId, "moduleId");
            Objects.requireNonNull(templateId, "templateId");
            Objects.requireNonNull(rotation, "rotation");
            if (x < MIN || x > MAX || z < MIN || z > MAX) {
                throw new IllegalArgumentException("slot " + index + " is outside the map: " + x + "," + z);
            }
        }
    }

    private final long seed;
    private final boolean randomRotation;
    private final int totalWeight;
    private final List<Slot> slots;

    private PubbMapPlan(long seed, boolean randomRotation, int totalWeight, List<Slot> slots) {
        this.seed = seed;
        this.randomRotation = randomRotation;
        this.totalWeight = totalWeight;
        this.slots = List.copyOf(slots);
    }

    /**
     * Generates the plan for one seed.
     *
     * @param seed the seed; the same seed and registry always produce the same plan
     * @param modules the module registry, in selection order
     * @param randomRotation whether rotations are drawn per slot (legacy {@code mg_rot=1}); otherwise
     *        every slot is {@link Rotation#NONE}, the legacy default
     * @return the plan, never {@code null}
     * @throws NullPointerException when {@code modules} is {@code null}
     * @throws IllegalArgumentException when the registry is empty
     */
    public static PubbMapPlan generate(long seed, List<PubbMapModules.Module> modules,
            boolean randomRotation) {
        Objects.requireNonNull(modules, "modules");
        if (modules.isEmpty()) {
            throw new IllegalArgumentException("a map plan needs at least one module");
        }
        int total = PubbMapModules.totalWeight(modules);
        Random random = new Random(seed);
        List<Slot> slots = new ArrayList<>(SLOTS);
        for (int index = 0; index < SLOTS; index++) {
            PubbMapModules.Module picked = pick(modules, total, random);
            Rotation rotation = randomRotation
                    ? Rotation.values()[random.nextInt(Rotation.values().length)]
                    : Rotation.NONE;
            slots.add(new Slot(index, picked.id(), picked.templateId(), xFor(index),
                    picked.baseY(), zFor(index), rotation, picked.indoorFunction(), picked.pit()));
        }
        return new PubbMapPlan(seed, randomRotation, total, slots);
    }

    /** The legacy weighted pick: one value in {@code 1..total}, then walk the registry subtracting. */
    private static PubbMapModules.Module pick(List<PubbMapModules.Module> modules, int total,
            Random random) {
        int roll = random.nextInt(total) + 1;
        for (PubbMapModules.Module module : modules) {
            roll -= module.weight();
            if (roll <= 0) {
                return module;
            }
        }
        // Unreachable while totalWeight is the sum of the weights; a wrong registry must not silently
        // pick the first module, so fail loudly instead.
        throw new IllegalStateException("the weighted pick fell through the registry; total=" + total);
    }

    /**
     * West edge of one cell; the template minimum corner, not the cell centre.
     *
     * @param index slot number 0..24
     * @return {@code -120 + (index % 5) * 48}
     * @throws IllegalArgumentException when the index is out of range
     */
    public static int xFor(int index) {
        checkIndex(index);
        return MIN + (index % GRID) * CELL;
    }

    /**
     * North edge of one cell.
     *
     * @param index slot number 0..24
     * @return {@code -120 + (index / 5) * 48}
     * @throws IllegalArgumentException when the index is out of range
     */
    public static int zFor(int index) {
        checkIndex(index);
        return MIN + (index / GRID) * CELL;
    }

    private static void checkIndex(int index) {
        if (index < 0 || index >= SLOTS) {
            throw new IllegalArgumentException("slot index out of range: " + index);
        }
    }

    /** The slots in build order. */
    public List<Slot> slots() {
        return slots;
    }

    /** The seed this plan was generated from. */
    public long seed() {
        return seed;
    }

    /** Whether rotations were drawn per slot. */
    public boolean randomRotation() {
        return randomRotation;
    }

    /** The summed weight of the registry, the denominator of every probability. */
    public int totalWeight() {
        return totalWeight;
    }

    /** {@code seed=.. rotation=.. totalWeight=.. slots=25}, the shape a server log line can carry. */
    public String describe() {
        return "seed=" + seed + " rotation=" + (randomRotation ? "random" : "none")
                + " totalWeight=" + totalWeight + " slots=" + slots.size();
    }

    @Override
    public String toString() {
        return "PubbMapPlan[" + describe() + "]";
    }
}
