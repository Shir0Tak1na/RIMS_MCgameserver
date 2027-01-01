package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Stream;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Locks the runtime application of loot modifiers against a fake but real enchantment registry: the
 * two corrected groups are bound as tags exactly like the shipped {@code data/} files, and the six
 * enchantments the task names are registered with their vanilla item compatibility.
 */
class LootModifierApplierTest {
    private static final Set<String> WEAPON = Set.of("minecraft:sharpness", "minecraft:fire_aspect",
            "minecraft:knockback");
    private static final Set<String> TOOLS = Set.of("minecraft:efficiency", "minecraft:silk_touch",
            "minecraft:fortune");
    private static final String BINDING_CURSE = "minecraft:binding_curse";
    private static final String VANISHING_CURSE = "minecraft:vanishing_curse";
    private static final Set<String> CURSES = Set.of(BINDING_CURSE, VANISHING_CURSE);
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        bindCarrier("iron_sword", 1, 250);
        bindCarrier("diamond_pickaxe", 1, 1561);
        bindCarrier("stick", 64, null);
        registries = enchantments();
    }

    private static void bindCarrier(String carrier, int maxStack, Integer maxDamage) {
        var item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(carrier));
        var builder = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, maxStack);
        if (maxDamage != null) builder.set(DataComponents.MAX_DAMAGE, maxDamage);
        item.builtInRegistryHolder().bindComponents(builder.build());
    }

    /**
     * Registers the enchantments the task names plus the two vanilla curses, and binds the groups exactly
     * like the shipped {@code data/rims/tags/enchantment/} files. {@code binding_curse} accepts the test
     * sword and {@code vanishing_curse} only the pickaxe, so one roll proves the compatibility filter also
     * runs inside the curse group.
     */
    private static HolderLookup.Provider enchantments() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        List<Holder<Enchantment>> weapon = List.of(
                enchantment(registry, "sharpness", Items.IRON_SWORD, 5),
                enchantment(registry, "fire_aspect", Items.IRON_SWORD, 2),
                enchantment(registry, "knockback", Items.IRON_SWORD, 2));
        List<Holder<Enchantment>> tools = List.of(
                enchantment(registry, "efficiency", Items.DIAMOND_PICKAXE, 5),
                enchantment(registry, "silk_touch", Items.DIAMOND_PICKAXE, 1),
                enchantment(registry, "fortune", Items.DIAMOND_PICKAXE, 3));
        List<Holder<Enchantment>> curses = List.of(
                enchantment(registry, "binding_curse", Items.IRON_SWORD, 1),
                enchantment(registry, "vanishing_curse", Items.DIAMOND_PICKAXE, 1));
        Map<TagKey<Enchantment>, List<Holder<Enchantment>>> tags = new LinkedHashMap<>();
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "weapon")),
                weapon);
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "pickaxe")),
                tools);
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "curse")),
                curses);
        registry.bindTags(tags);
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    private static Holder<Enchantment> enchantment(MappedRegistry<Enchantment> registry, String id, Item item,
            int maxLevel) {
        return registry.register(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(id)),
                new Enchantment(Component.literal(id),
                        Enchantment.definition(HolderSet.direct(item.builtInRegistryHolder()), 10, maxLevel,
                                Enchantment.constantCost(1), Enchantment.constantCost(21), 1,
                                EquipmentSlotGroup.MAINHAND),
                        HolderSet.<Enchantment>empty(), DataComponentMap.EMPTY),
                RegistrationInfo.BUILT_IN);
    }

    private static Map<String, Integer> enchantmentsOf(ItemStack stack) {
        ItemEnchantments component = stack.get(DataComponents.ENCHANTMENTS);
        Map<String, Integer> result = new LinkedHashMap<>();
        if (component == null) return result;
        for (Holder<Enchantment> holder : component.keySet()) {
            result.put(holder.unwrapKey().orElseThrow().identifier().toString(), component.getLevel(holder));
        }
        return result;
    }

    private static Map<String, Integer> cursesOf(ItemStack stack) {
        Map<String, Integer> found = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> member : enchantmentsOf(stack).entrySet()) {
            if (CURSES.contains(member.getKey())) found.put(member.getKey(), member.getValue());
        }
        return found;
    }

    private static String onlyEnchantment(ItemStack stack) {
        Map<String, Integer> found = enchantmentsOf(stack);
        assertEquals(1, found.size(), () -> found.toString());
        return found.keySet().iterator().next();
    }

    @Test void swordRollsOnlyWeaponGroupEnchantments() {
        for (int seed = 0; seed < 200; seed++) {
            LootModifierApplier.Applied applied = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                    List.of(new LootModifier.EnchantRandomly("#rims:weapon")), registries,
                    new SplittableRandom(seed));
            String id = onlyEnchantment(applied.stack());
            assertTrue(WEAPON.contains(id), () -> id);
            assertEquals(1, applied.descriptions().size());
        }
    }

    @Test void pickaxeRollsOnlyToolGroupAndReachesSilkTouchAndFortune() {
        Set<String> seen = new LinkedHashSet<>();
        for (int seed = 0; seed < 400; seed++) {
            ItemStack stack = LootModifierApplier.apply(new ItemStack(Items.DIAMOND_PICKAXE),
                    List.of(new LootModifier.EnchantRandomly("#rims:pickaxe")), registries,
                    new SplittableRandom(seed)).stack();
            String id = onlyEnchantment(stack);
            assertTrue(TOOLS.contains(id), () -> id);
            seen.add(id);
        }
        assertEquals(TOOLS, seen);
        assertTrue(seen.contains("minecraft:silk_touch"));
        assertTrue(seen.contains("minecraft:fortune"));
    }

    @Test void aGroupWithNoCompatibleEnchantmentIsSkippedAfterTheRetryBudget() {
        CountingRandom random = new CountingRandom(77L);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(new ItemStack(Items.DIAMOND_PICKAXE),
                List.of(new LootModifier.EnchantRandomly("#rims:weapon")), registries, random);
        assertEquals(32, LootModifierApplier.MAX_RETRIES);
        assertEquals(LootModifierApplier.MAX_RETRIES, random.candidateRolls);
        assertTrue(enchantmentsOf(applied.stack()).isEmpty());
        assertTrue(applied.descriptions().isEmpty());
    }

    @Test void enchantRandomlyHonoursItsLevelRange() {
        for (int seed = 0; seed < 100; seed++) {
            ItemStack stack = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                    List.of(new LootModifier.EnchantRandomly("#rims:weapon", 2, 3)), registries,
                    new SplittableRandom(seed)).stack();
            int level = enchantmentsOf(stack).values().iterator().next();
            assertTrue(level >= 2 && level <= 3, () -> "level " + level);
        }
    }

    @Test void enchantCurseHitsAboutTwentyPercentOfOneHundredThousandDraws() {
        int draws = 100_000;
        int hits = 0;
        SplittableRandom random = new SplittableRandom(20_240_110L);
        for (int index = 0; index < draws; index++) {
            ItemStack stack = new ItemStack(Items.IRON_SWORD);
            LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                    List.of(new LootModifier.EnchantCurse()), registries, random);
            if (enchantmentsOf(stack).isEmpty()) {
                assertTrue(applied.descriptions().isEmpty(), () -> applied.descriptions().toString());
            } else {
                assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(stack),
                        () -> enchantmentsOf(stack).toString());
                assertEquals(1, applied.descriptions().size(), () -> applied.descriptions().toString());
                hits++;
            }
        }
        double rate = hits / (double) draws;
        assertEquals(0.20d, LootModifier.DEFAULT_CHANCE);
        assertTrue(Math.abs(rate - LootModifier.DEFAULT_CHANCE) <= 0.002d, () -> "curse rate " + rate);
    }

    @Test void enchantCurseWithZeroChanceNeverWritesACurse() {
        SplittableRandom random = new SplittableRandom(7L);
        for (int index = 0; index < 100_000; index++) {
            ItemStack stack = new ItemStack(Items.IRON_SWORD);
            LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                    List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.0d)), registries, random);
            assertTrue(enchantmentsOf(stack).isEmpty(), () -> enchantmentsOf(stack).toString());
            assertTrue(applied.descriptions().isEmpty());
        }
    }

    @Test void anEntryNeverEndsUpWithTwoCurses() {
        LootModifier certain = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);
        ItemStack twice = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(twice, List.of(certain, certain),
                registries, new SplittableRandom(31L));
        assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(twice));
        assertEquals(1, applied.descriptions().size(), () -> applied.descriptions().toString());

        // set_enchantments writes the curse first, so the later enchant_curse is skipped outright.
        ItemStack written = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied second = LootModifierApplier.apply(written,
                List.of(new LootModifier.SetEnchantments(Map.of(BINDING_CURSE, 1)), certain), registries,
                new SplittableRandom(32L));
        assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(written));
        assertEquals(List.of(BINDING_CURSE + "=1"), second.descriptions());

        // A later set_enchantments cannot add a second curse either, but keeps its ordinary ids.
        ItemStack reversed = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied third = LootModifierApplier.apply(reversed,
                List.of(certain, new LootModifier.SetEnchantments(Map.of(BINDING_CURSE, 3, VANISHING_CURSE, 1,
                        "minecraft:sharpness", 2))), registries, new SplittableRandom(33L));
        assertEquals(Map.of(BINDING_CURSE, 1, "minecraft:sharpness", 2), enchantmentsOf(reversed));
        assertEquals(2, third.descriptions().size(), () -> third.descriptions().toString());
    }

    @Test void anIncompatibleCurseGroupWritesNothingAndDoesNotThrow() {
        HolderLookup.Provider pickaxeOnly = pickaxeOnlyCurseProvider();
        CountingRandom random = new CountingRandom(41L);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(sword,
                List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)), pickaxeOnly, random);
        assertNull(sword.get(DataComponents.ENCHANTMENTS));
        assertTrue(applied.descriptions().isEmpty());
        assertEquals(LootModifierApplier.MAX_RETRIES, random.candidateRolls);

        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        LootModifierApplier.apply(pickaxe, List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)),
                pickaxeOnly, new SplittableRandom(42L));
        assertEquals(Map.of(VANISHING_CURSE, 1), enchantmentsOf(pickaxe));
    }

    /**
     * A provider whose {@code #rims:curse} holds one curse only the pickaxe accepts: the sword is a
     * perfectly enchantable carrier, so a skipped roll can only come from the compatibility filter.
     */
    private static HolderLookup.Provider pickaxeOnlyCurseProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        List<Holder<Enchantment>> curses = List.of(
                enchantment(registry, "vanishing_curse", Items.DIAMOND_PICKAXE, 1));
        registry.bindTags(Map.of(TagKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("rims", "curse")), curses));
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    @Test void setEnchantmentsWritesDeclaredLevels() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.SetEnchantments(Map.of("minecraft:sharpness", 5,
                        "minecraft:knockback", 2))), registries, new SplittableRandom(3L));
        assertEquals(Map.of("minecraft:sharpness", 5, "minecraft:knockback", 2), enchantmentsOf(stack));
        assertEquals(List.of("minecraft:knockback=2,minecraft:sharpness=5"), applied.descriptions());
        LootModifierApplier.apply(stack,
                List.of(new LootModifier.SetEnchantments(Map.of("minecraft:sharpness", 3))), registries,
                new SplittableRandom(4L));
        assertEquals(3, enchantmentsOf(stack).get("minecraft:sharpness"));
        assertEquals(2, enchantmentsOf(stack).size());
    }

    @Test void unknownEnchantmentIdSkipsTheModifierWithoutThrowing() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.SetEnchantments(Map.of("minecraft:absent", 1))), registries,
                new SplittableRandom(5L));
        assertNull(stack.get(DataComponents.ENCHANTMENTS));
        assertTrue(applied.descriptions().isEmpty());
    }

    @Test void setDamageWritesTheDamageComponentProportionally() {
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        assertEquals(1561, stack.getMaxDamage());
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.SetDamage(0.5, 0.5)), registries, new SplittableRandom(6L));
        assertEquals(781, stack.get(DataComponents.DAMAGE).intValue());
        assertEquals(List.of("damage=781"), applied.descriptions());
        Set<Integer> observed = new LinkedHashSet<>();
        for (int seed = 0; seed < 100; seed++) {
            ItemStack rolled = LootModifierApplier.apply(new ItemStack(Items.DIAMOND_PICKAXE),
                    List.of(new LootModifier.SetDamage(0.05, 0.95)), registries,
                    new SplittableRandom(seed)).stack();
            int damage = rolled.get(DataComponents.DAMAGE).intValue();
            assertTrue(damage >= 78 && damage <= 1483, () -> "damage " + damage);
            observed.add(damage);
        }
        assertTrue(observed.size() > 90, () -> "damage values " + observed.size());
    }

    @Test void setDamageSkipsItemsWithoutDurability() {
        ItemStack stick = new ItemStack(Items.STICK);
        assertEquals(0, stick.getMaxDamage());
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stick,
                List.of(new LootModifier.SetDamage(0.5, 0.5)), registries, new SplittableRandom(7L));
        assertNull(stick.get(DataComponents.DAMAGE));
        assertTrue(applied.descriptions().isEmpty());
    }

    @Test void setComponentsWritesTheLoreLinesInOrder() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.SetComponents(List.of("RARE | 稀有", "RIMS"))), registries,
                new SplittableRandom(8L));
        ItemLore lore = stack.get(DataComponents.LORE);
        assertNotNull(lore);
        assertEquals(List.of(Component.literal("RARE | 稀有"), Component.literal("RIMS")), lore.lines());
        assertEquals(List.of("lore[2]"), applied.descriptions());
    }

    @Test void anUnknownGroupIsSkippedAndLaterModifiersStillRun() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.EnchantRandomly("#rims:absent"),
                        new LootModifier.SetDamage(0.5, 0.5)), registries, new SplittableRandom(9L));
        assertNull(stack.get(DataComponents.ENCHANTMENTS));
        assertEquals(125, stack.get(DataComponents.DAMAGE).intValue());
        assertEquals(List.of("damage=125"), applied.descriptions());
    }

    @Test void missingRegistriesSkipsEnchantmentsButKeepsDamageAndLore() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack,
                List.of(new LootModifier.EnchantRandomly("#rims:weapon"),
                        new LootModifier.SetEnchantments(Map.of("minecraft:sharpness", 1)),
                        new LootModifier.SetDamage(0.5, 0.5),
                        new LootModifier.SetComponents(List.of("X"))), null, new SplittableRandom(10L));
        assertNull(stack.get(DataComponents.ENCHANTMENTS));
        assertEquals(125, stack.get(DataComponents.DAMAGE).intValue());
        assertNotNull(stack.get(DataComponents.LORE));
        assertEquals(List.of("damage=125", "lore[1]"), applied.descriptions());
    }

    @Test void theSameSeedReplaysTheSameEnrichedStack() {
        List<LootModifier> modifiers = List.of(
                new LootModifier.EnchantRandomly("#rims:weapon", 1, 3),
                new LootModifier.SetDamage(0.1, 0.9),
                new LootModifier.SetComponents(List.of("RARE")));
        LootModifierApplier.Applied first = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                modifiers, registries, new SplittableRandom(99L));
        LootModifierApplier.Applied second = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                modifiers, registries, new SplittableRandom(99L));
        assertTrue(ItemStack.matches(first.stack(), second.stack()));
        assertEquals(first.descriptions(), second.descriptions());
        LootModifierApplier.Applied third = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                modifiers, registries, new SplittableRandom(100L));
        assertEquals(first.descriptions().size(), third.descriptions().size());
    }

    @Test void anEmptyModifierListChangesNothing() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(stack, List.of(), registries,
                new SplittableRandom(11L));
        assertEquals(List.of(), applied.descriptions());
        assertTrue(applied.stack().getComponentsPatch().isEmpty());
        assertThrows(NullPointerException.class,
                () -> LootModifierApplier.apply(null, List.of(), registries, new SplittableRandom(1L)));
        assertThrows(NullPointerException.class,
                () -> LootModifierApplier.apply(stack, null, registries, new SplittableRandom(1L)));
        assertThrows(NullPointerException.class, () -> LootModifierApplier.apply(stack, List.of(), registries, null));
    }

    /** Counts only candidate rolls, so the retry budget is observable instead of merely implied. */
    private static final class CountingRandom implements java.util.random.RandomGenerator {
        private final SplittableRandom delegate;
        private int candidateRolls;

        CountingRandom(long seed) {
            this.delegate = new SplittableRandom(seed);
        }

        @Override
        public long nextLong() {
            return delegate.nextLong();
        }

        @Override
        public int nextInt(int bound) {
            candidateRolls++;
            return delegate.nextInt(bound);
        }
    }
}
