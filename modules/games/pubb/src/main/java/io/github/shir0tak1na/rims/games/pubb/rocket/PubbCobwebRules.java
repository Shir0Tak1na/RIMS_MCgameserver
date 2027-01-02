package io.github.shir0tak1na.rims.games.pubb.rocket;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The cobweb rocket's spread rule, transcribed from the 515-line legacy {@code impact/cobweb}.
 *
 * <h2>The shape</h2>
 * <p>The legacy enumerates a sphere of radius four around the impact and, for each offset, rolls
 * {@code random 1..100 <= 30}: a thirty percent chance to place a cobweb, skipped when the block is in
 * the {@code #pubb:projectile_web_protected} tag (bedrock, barriers, container blocks, command blocks,
 * spawners and reinforced deepslate - the chests must survive so loot is not buried).</p>
 *
 * <h2>Fidelity note</h2>
 * <p>The legacy list has 257 distinct offsets; a full sphere of radius four has 265, and the per-layer
 * counts match the sphere except at {@code y = +-2} (37 vs 41). The few missing offsets are treated as
 * an omission in the legacy file and the sphere is generated instead of transcribing 257 literals.</p>
 */
public final class PubbCobwebRules {
    /** Radius of the spread sphere. */
    public static final int RADIUS = 4;

    /** Chance in percent that one offset gets a web. */
    public static final int CHANCE_PERCENT = 30;

    /** Block ids the legacy tag protects. */
    private static final Set<String> PROTECTED = Set.of(
            "minecraft:bedrock", "minecraft:barrier", "minecraft:light", "minecraft:command_block",
            "minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:jigsaw",
            "minecraft:structure_block", "minecraft:structure_void", "minecraft:end_portal",
            "minecraft:end_portal_frame", "minecraft:end_gateway", "minecraft:chest",
            "minecraft:ender_chest", "minecraft:trapped_chest", "minecraft:barrel", "minecraft:furnace",
            "minecraft:blast_furnace", "minecraft:smoker", "minecraft:hopper", "minecraft:dispenser",
            "minecraft:dropper", "minecraft:brewing_stand", "minecraft:spawner",
            "minecraft:reinforced_deepslate");

    /** One offset from the impact. */
    public record Offset(int dx, int dy, int dz) {
    }

    private static final List<Offset> SPHERE = sphere();

    private PubbCobwebRules() {
    }

    private static List<Offset> sphere() {
        List<Offset> offsets = new ArrayList<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= RADIUS * RADIUS) {
                        offsets.add(new Offset(dx, dy, dz));
                    }
                }
            }
        }
        return List.copyOf(offsets);
    }

    /** The sphere's offsets. */
    public static List<Offset> offsets() {
        return SPHERE;
    }

    /**
     * Whether a block id is protected from webs.
     *
     * @param blockId the block id, for example {@code minecraft:chest}
     * @return {@code true} when the legacy tag protects it
     */
    public static boolean protectedBlock(String blockId) {
        return PROTECTED.contains(blockId);
    }

    /**
     * Rolls the offsets that get a web for one impact.
     *
     * @param random the source of randomness
     * @return the chosen offsets, in sphere order
     * @throws NullPointerException when {@code random} is {@code null}
     */
    public static List<Offset> roll(Random random) {
        java.util.Objects.requireNonNull(random, "random");
        List<Offset> chosen = new ArrayList<>();
        for (Offset offset : SPHERE) {
            if (random.nextInt(100) < CHANCE_PERCENT) {
                chosen.add(offset);
            }
        }
        return chosen;
    }
}
