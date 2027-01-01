package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * PUBB interference primitives shared by the pure rules and the Fabric adapter.
 * Legacy references: interference/apply/*, interference/qilin_slot_* and the
 * pubb:qilin_disarmable item tag.
 */
public final class PubbInterferenceTools {
    /** Legacy give uses light_gray_stained_glass_pane with max_stack_size=1. */
    public static final String POLLUTION_PANE = "minecraft:light_gray_stained_glass_pane";
    public static final int POLLUTION_PANE_MAX_STACK_SIZE = 1;
    /** shuffler_go repeats one random pair swap twelve times. */
    public static final int TIDY_SWAP_ROUNDS = 12;
    /** Qilin scans 27 storage + 9 hotbar + 4 armour slots and never the offhand. */
    public static final int QILIN_SCAN_SLOTS = PubbPlayerInventory.ARMORY_SLOTS;

    private static final Set<String> QILIN_DISARMABLE = Set.of(
            "minecraft:wooden_sword", "minecraft:stone_sword", "minecraft:iron_sword",
            "minecraft:golden_sword", "minecraft:diamond_sword", "minecraft:netherite_sword",
            "minecraft:wooden_axe", "minecraft:stone_axe", "minecraft:iron_axe",
            "minecraft:golden_axe", "minecraft:diamond_axe", "minecraft:netherite_axe",
            "minecraft:wooden_pickaxe", "minecraft:stone_pickaxe", "minecraft:iron_pickaxe",
            "minecraft:golden_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe",
            "minecraft:wooden_shovel", "minecraft:stone_shovel", "minecraft:iron_shovel",
            "minecraft:golden_shovel", "minecraft:diamond_shovel", "minecraft:netherite_shovel",
            "minecraft:wooden_hoe", "minecraft:stone_hoe", "minecraft:iron_hoe",
            "minecraft:golden_hoe", "minecraft:diamond_hoe", "minecraft:netherite_hoe",
            "minecraft:bow", "minecraft:crossbow", "minecraft:trident", "minecraft:mace",
            "minecraft:shield", "minecraft:shears",
            "minecraft:leather_helmet", "minecraft:leather_chestplate",
            "minecraft:leather_leggings", "minecraft:leather_boots",
            "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate",
            "minecraft:chainmail_leggings", "minecraft:chainmail_boots",
            "minecraft:iron_helmet", "minecraft:iron_chestplate",
            "minecraft:iron_leggings", "minecraft:iron_boots",
            "minecraft:golden_helmet", "minecraft:golden_chestplate",
            "minecraft:golden_leggings", "minecraft:golden_boots",
            "minecraft:turtle_helmet",
            "minecraft:diamond_helmet", "minecraft:diamond_chestplate",
            "minecraft:diamond_leggings", "minecraft:diamond_boots",
            "minecraft:netherite_helmet", "minecraft:netherite_chestplate",
            "minecraft:netherite_leggings", "minecraft:netherite_boots");

    private PubbInterferenceTools() {}

    /**
     * Membership of #pubb:qilin_disarmable. Callers pass the id the tag would match:
     * the vanilla carrier id in game, or the authored id inside the pure model.
     */
    public static boolean isQilinDisarmable(String itemId) {
        return itemId != null && QILIN_DISARMABLE.contains(itemId);
    }

    /** Pollution sword hit: one non-stackable light gray pane with vanilla-like give semantics. */
    public static PubbInventory.InsertOutcome pollute(PubbInventory inventory) {
        return inventory.insert(new PubbInventory.Stack(POLLUTION_PANE, 1, ""));
    }

    /** Uniformly picks two different slots inside [0, slots). */
    public static int[] swapPair(RandomGenerator random, int slots) {
        if (slots < 2) throw new IllegalArgumentException("slots");
        int a = random.nextInt(slots);
        int b = random.nextInt(slots - 1);
        if (b >= a) b++;
        return new int[] { a, b };
    }

    /** Tidy Master: twelve independent single-pair swaps over the 36 storage slots. */
    public static PubbInventory tidyMaster(PubbInventory inventory, RandomGenerator random) {
        PubbInventory current = inventory;
        for (int round = 0; round < TIDY_SWAP_ROUNDS; round++) {
            int[] pair = swapPair(random, PubbInventory.TOTAL_SLOTS);
            current = current.swap(pair[0], pair[1]);
        }
        return current;
    }

    /** Circular cursor over the 40-slot armory; returns -1 when nothing matches the tag. */
    public static int firstDisarmableSlot(PubbPlayerInventory inventory, int start) {
        for (int offset = 0; offset < QILIN_SCAN_SLOTS; offset++) {
            int index = Math.floorMod(start + offset, QILIN_SCAN_SLOTS);
            PubbInventory.Stack stack = inventory.slot(index);
            if (stack != null && isQilinDisarmable(stack.itemId())) return index;
        }
        return -1;
    }
}