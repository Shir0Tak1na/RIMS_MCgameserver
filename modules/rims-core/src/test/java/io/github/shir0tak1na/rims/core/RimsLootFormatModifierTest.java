package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootModifier;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Locks the operator-visible modifier wording of {@code /rimsloot draw} and {@code show}. */
class RimsLootFormatModifierTest {
    @Test void drawLineAppendsTheAppliedModifiers() {
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1 [+minecraft:sharpness=3, damage=241]",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1,
                        List.of("minecraft:sharpness=3", "damage=241")));
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of()));
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, null));
        assertEquals(RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1),
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of()));
    }

    /**
     * L-01: the draw line names the reason an enchantment modifier changed nothing, so "the group is empty",
     * "no member fits the item" and "the 32 rolls missed a compatible member" stay distinguishable.
     */
    @Test void drawLineNamesTheReasonAnEnchantmentModifierChangedNothing() {
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1 [+minecraft:sharpness=3]"
                        + " [!enchant_randomly #rims:weapon l1..1 -> group empty]",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of("minecraft:sharpness=3"),
                        List.of(new LootModifierApplier.Skip("enchant_randomly #rims:weapon l1..1",
                                EnchantOutcome.GROUP_EMPTY))));
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1"
                        + " [!enchant_randomly #rims:weapon l1..1 -> not drawn in 32 rolls]",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of(),
                        List.of(new LootModifierApplier.Skip("enchant_randomly #rims:weapon l1..1",
                                EnchantOutcome.EXHAUSTED))));
        assertEquals("[RIMS] draw #1 -> minecraft:diamond_sword x1",
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of(), List.of()));
        assertEquals(RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of("damage=1")),
                RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, List.of("damage=1"), null));
    }

    @Test void showEntriesAppendTheDeclaredModifierRecipes() {
        LootPool pool = new LootPool("rims:pubb/rare/weapon", List.of(
                new LootEntry.ItemEntry("minecraft:diamond_sword", 3),
                new LootEntry.ItemEntry("minecraft:iron_sword", 1)));
        List<List<LootModifier>> modifiers = List.of(
                List.of(new LootModifier.EnchantRandomly("#rims:weapon", 1, 3),
                        new LootModifier.SetDamage(0.05, 0.95)),
                List.of());
        assertEquals(List.of(
                "[RIMS]   1. item minecraft:diamond_sword weight 3 count [1,1] modifiers"
                        + " enchant_randomly #rims:weapon l1..3, set_damage 0.05..0.95",
                "[RIMS]   2. item minecraft:iron_sword weight 1 count [1,1]"),
                RimsLootFormat.showEntries(pool, List.of(CountRange.exact(1), CountRange.exact(1)),
                        modifiers));
        assertEquals(RimsLootFormat.showEntries(pool, List.of()),
                RimsLootFormat.showEntries(pool, List.of(), List.of()));
    }

    @Test void modifierDescriptionsAreStable() {
        assertEquals("enchant_randomly #rims:pickaxe l2..4",
                new LootModifier.EnchantRandomly("#rims:pickaxe", 2, 4).describe());
        assertEquals("set_enchantments minecraft:mending=1,minecraft:unbreaking=2",
                new LootModifier.SetEnchantments(Map.of("minecraft:unbreaking", 2,
                        "minecraft:mending", 1)).describe());
        assertEquals("set_damage 0.05..0.95", new LootModifier.SetDamage(0.05, 0.95).describe());
        assertEquals("set_components lore[2]", new LootModifier.SetComponents(List.of("a", "b"))
                .describe());
        assertEquals("enchant_curse #rims:curse l1..1 chance 0.2",
                new LootModifier.EnchantCurse("#rims:curse").describe());
        assertEquals("enchant_curse #rims:my_curses l2..3 chance 0",
                new LootModifier.EnchantCurse("#rims:my_curses", 2, 3, 0.0d).describe());
        assertTrue(new LootModifier.SetDamage(0.0, 1.0).describe().startsWith("set_damage"));
    }
}
