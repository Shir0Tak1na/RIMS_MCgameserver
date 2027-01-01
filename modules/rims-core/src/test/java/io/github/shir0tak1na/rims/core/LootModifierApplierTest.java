package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import net.minecraft.tags.EnchantmentTags;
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
 *
 * <p>Two semantics are pinned here on purpose. The global curse set is the server's own
 * {@code minecraft:curse} tag, with the authored {@code #rims:curse} group only as a fallback, and
 * {@code enchant_curse} runs after every ordinary enchantment modifier. Exclusivity is deliberately
 * ignored, so mutually exclusive pairs such as {@code protection} and {@code blast_protection} coexist.
 */
class LootModifierApplierTest {
    private static final Set<String> WEAPON = Set.of("minecraft:sharpness", "minecraft:fire_aspect",
            "minecraft:knockback");
    private static final Set<String> TOOLS = Set.of("minecraft:efficiency", "minecraft:silk_touch",
            "minecraft:fortune");
    private static final String BINDING_CURSE = "minecraft:binding_curse";
    private static final String VANISHING_CURSE = "minecraft:vanishing_curse";
    private static final String CUSTOM_CURSE = "minecraft:custom_curse";
    private static final Set<String> CURSES = Set.of(BINDING_CURSE, VANISHING_CURSE);
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        bindCarrier("iron_sword", 1, 250);
        bindCarrier("diamond_pickaxe", 1, 1561);
        bindCarrier("iron_chestplate", 1, 240);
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
     * runs inside the curse group. {@code minecraft:curse} is intentionally left unbound here: every test
     * that does not bound it exercises the authored fallback.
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
        return enchantment(registry, id, item, maxLevel, HolderSet.<Enchantment>empty());
    }

    private static Holder<Enchantment> enchantment(MappedRegistry<Enchantment> registry, String id, Item item,
            int maxLevel, HolderSet<Enchantment> exclusive) {
        return registry.register(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(id)),
                new Enchantment(Component.literal(id),
                        Enchantment.definition(HolderSet.direct(item.builtInRegistryHolder()), 10, maxLevel,
                                Enchantment.constantCost(1), Enchantment.constantCost(21), 1,
                                EquipmentSlotGroup.MAINHAND),
                        exclusive, DataComponentMap.EMPTY),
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

    /** Applies with the fallback curse warning discarded, so a 100k-iteration loop does not flood the log. */
    private static LootModifierApplier.Applied applyQuiet(ItemStack stack, List<LootModifier> modifiers,
            HolderLookup.Provider provider, java.util.random.RandomGenerator random) {
        return LootModifierApplier.apply(stack, modifiers, provider, random, warning -> {});
    }

    /** Writes the named enchantments straight onto the stack, curses included, so a test can start cursed. */
    private static void seed(ItemStack stack, HolderLookup.Provider provider, String... ids) {
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (String value : ids) {
            Identifier id = value.contains(":") ? Identifier.parse(value)
                    : Identifier.withDefaultNamespace(value);
            Holder<Enchantment> holder = provider.lookup(Registries.ENCHANTMENT).orElseThrow()
                    .get(ResourceKey.create(Registries.ENCHANTMENT, id))
                    .orElseThrow();
            mutable.set(holder, 1);
        }
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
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
        // No member of the group can ever fit the pickaxe: that is an authoring error, not a roll budget.
        assertEquals(EnchantOutcome.NO_COMPATIBLE, applied.firstFailure().orElseThrow().outcome());
    }

    /**
     * L-01: three failure kinds stay distinguishable. A registered but empty group spends no roll, a group
     * whose members the item rejects spends the whole budget, and a group with a compatible member that the
     * budget never draws is reported as exhausted instead of "incompatible".
     */
    @Test void anEmptyGroupIsReportedSeparatelyFromAnIncompatibleOne() {
        CountingRandom random = new CountingRandom(71L);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD),
                List.of(new LootModifier.EnchantRandomly("#rims:empty")), emptyGroupProvider(), random);
        assertEquals(EnchantOutcome.GROUP_EMPTY, applied.firstFailure().orElseThrow().outcome());
        assertEquals(0, random.candidateRolls);
        assertTrue(applied.descriptions().isEmpty());
        assertTrue(applied.stack().get(DataComponents.ENCHANTMENTS) == null);
    }

    @Test void aCompatibleMemberTheBudgetNeverDrawsIsReportedAsExhausted() {
        FirstCandidateRandom random = new FirstCandidateRandom();
        LootModifierApplier.Applied applied = LootModifierApplier.apply(new ItemStack(Items.DIAMOND_PICKAXE),
                List.of(new LootModifier.EnchantRandomly("#rims:mixed")), mixedGroupProvider(), random);
        assertEquals(EnchantOutcome.EXHAUSTED, applied.firstFailure().orElseThrow().outcome());
        assertEquals(LootModifierApplier.MAX_RETRIES, random.candidateRolls);
        assertTrue(enchantmentsOf(applied.stack()).isEmpty());
        // The exhausted wording must never claim that no member is compatible: efficiency fits the pickaxe.
        assertFalse(EnchantOutcome.EXHAUSTED.label().contains("compatible"),
                () -> EnchantOutcome.EXHAUSTED.label());
        Set<String> labels = new LinkedHashSet<>(List.of(EnchantOutcome.GROUP_EMPTY.label(),
                EnchantOutcome.NO_COMPATIBLE.label(), EnchantOutcome.EXHAUSTED.label()));
        assertEquals(3, labels.size(), () -> labels.toString());
        assertTrue(EnchantOutcome.EXHAUSTED.label().contains(String.valueOf(LootModifierApplier.MAX_RETRIES)),
                () -> EnchantOutcome.EXHAUSTED.label());
    }

    /**
     * L-01 regression: the applier introduces no exclusivity check. The fake {@code blast_protection}
     * declares {@code protection} as its exclusive partner exactly like vanilla, and both still land.
     */
    @Test void mutuallyExclusiveEnchantmentsCoexistOnOneEntry() {
        HolderLookup.Provider armor = armorProvider();
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        LootModifierApplier.Applied applied = applyQuiet(chestplate,
                List.of(new LootModifier.EnchantRandomly("#rims:protection"),
                        new LootModifier.EnchantRandomly("#rims:blast_protection")),
                armor, new SplittableRandom(81L));
        assertEquals(Map.of("minecraft:protection", 1, "minecraft:blast_protection", 1),
                enchantmentsOf(chestplate));
        assertEquals(2, applied.descriptions().size(), () -> applied.descriptions().toString());
        assertTrue(applied.skips().isEmpty(), () -> applied.skips().toString());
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
            LootModifierApplier.Applied applied = applyQuiet(stack, List.of(new LootModifier.EnchantCurse()),
                    registries, random);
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
            LootModifierApplier.Applied applied = applyQuiet(stack,
                    List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.0d)), registries, random);
            assertTrue(enchantmentsOf(stack).isEmpty(), () -> enchantmentsOf(stack).toString());
            assertTrue(applied.descriptions().isEmpty());
        }
    }

    @Test void anEntryNeverEndsUpWithTwoCurses() {
        LootModifier certain = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);
        ItemStack twice = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = applyQuiet(twice, List.of(certain, certain), registries,
                new SplittableRandom(31L));
        assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(twice));
        assertEquals(1, applied.descriptions().size(), () -> applied.descriptions().toString());

        // set_enchantments writes the curse first, so the later enchant_curse is skipped outright.
        ItemStack written = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied second = applyQuiet(written,
                List.of(new LootModifier.SetEnchantments(Map.of(BINDING_CURSE, 1)), certain), registries,
                new SplittableRandom(32L));
        assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(written));
        assertEquals(List.of(BINDING_CURSE + "=1"), second.descriptions());

        // set_enchantments now runs before the curse, so it takes the one-curse slot and the deferred
        // enchant_curse is skipped; the ordinary ids still land and the cap still holds.
        ItemStack reversed = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied third = applyQuiet(reversed,
                List.of(certain, new LootModifier.SetEnchantments(Map.of(BINDING_CURSE, 3, VANISHING_CURSE, 1,
                        "minecraft:sharpness", 2))), registries, new SplittableRandom(33L));
        assertEquals(Map.of(BINDING_CURSE, 3, "minecraft:sharpness", 2), enchantmentsOf(reversed));
        assertEquals(List.of("minecraft:binding_curse=3,minecraft:sharpness=2"), third.descriptions());
        assertEquals(EnchantOutcome.CURSE_PRESENT, third.firstFailure().orElseThrow().outcome());

        // A curse the entry already carried keeps occupying the slot for a later set_enchantments.
        ItemStack carried = new ItemStack(Items.IRON_SWORD);
        applyQuiet(carried, List.of(certain), registries, new SplittableRandom(34L));
        LootModifierApplier.Applied fourth = applyQuiet(carried,
                List.of(new LootModifier.SetEnchantments(Map.of(VANISHING_CURSE, 1, "minecraft:sharpness", 4))),
                registries, new SplittableRandom(35L));
        assertEquals(Map.of(BINDING_CURSE, 1, "minecraft:sharpness", 4), enchantmentsOf(carried));
        assertEquals(List.of("minecraft:sharpness=4"), fourth.descriptions());
        assertEquals(1, cursesOf(carried).size(), () -> cursesOf(carried).toString());
    }

    @Test void theCurseIsAppliedAfterTheOrdinaryEnchantmentModifiers() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        LootModifier curse = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);
        LootModifierApplier.Applied applied = applyQuiet(sword,
                List.of(curse, new LootModifier.SetEnchantments(Map.of("minecraft:sharpness", 2))), registries,
                new SplittableRandom(63L));
        assertEquals(Map.of("minecraft:sharpness", 2, BINDING_CURSE, 1), enchantmentsOf(sword));
        assertEquals(List.of("minecraft:sharpness=2", BINDING_CURSE + "=1"), applied.descriptions());
    }

    /**
     * L-02: the curse definition is the server's {@code minecraft:curse} tag, so a curse that the authored
     * {@code #rims:curse} group does not list still fills the one-curse slot.
     */
    @Test void anExistingCurseOutsideTheAuthoredGroupStillBlocksTheCurseRoll() {
        HolderLookup.Provider global = globalCurseProvider();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        seed(sword, global, "custom_curse");
        LootModifierApplier.Applied applied = applyQuiet(sword,
                List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)), global,
                new SplittableRandom(61L));
        assertEquals(Map.of(CUSTOM_CURSE, 1), enchantmentsOf(sword));
        assertTrue(applied.descriptions().isEmpty());
        assertEquals(EnchantOutcome.CURSE_PRESENT, applied.firstFailure().orElseThrow().outcome());
    }

    @Test void severalExistingCursesNeverGainAnotherOne() {
        HolderLookup.Provider global = globalCurseProvider();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        seed(sword, global, "binding_curse", "custom_curse");
        assertEquals(2, enchantmentsOf(sword).size(), () -> enchantmentsOf(sword).toString());
        LootModifierApplier.Applied applied = applyQuiet(sword,
                List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d),
                        new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)),
                global, new SplittableRandom(64L));
        assertEquals(Map.of(BINDING_CURSE, 1, CUSTOM_CURSE, 1), enchantmentsOf(sword));
        assertTrue(applied.descriptions().isEmpty());
        assertEquals(2, applied.skips().size(), () -> applied.skips().toString());
        assertTrue(applied.skips().stream().allMatch(skip -> skip.outcome() == EnchantOutcome.CURSE_PRESENT));
    }

    /**
     * L-02: when the server binds {@code minecraft:curse}, that tag decides instead of the authored group.
     * A curse only {@code #rims:curse} knows is not a global curse, so the roll still runs.
     */
    @Test void theVanillaCurseTagDecidesInsteadOfTheAuthoredGroup() {
        HolderLookup.Provider provider = customOnlyGlobalProvider();
        LootModifier curse = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);

        ItemStack blocked = new ItemStack(Items.IRON_SWORD);
        seed(blocked, provider, "custom_curse");
        LootModifierApplier.Applied skipped = applyQuiet(blocked, List.of(curse), provider,
                new SplittableRandom(65L));
        assertEquals(Map.of(CUSTOM_CURSE, 1), enchantmentsOf(blocked));
        assertTrue(skipped.descriptions().isEmpty());
        assertEquals(EnchantOutcome.CURSE_PRESENT, skipped.firstFailure().orElseThrow().outcome());

        ItemStack allowed = new ItemStack(Items.IRON_SWORD);
        seed(allowed, provider, "binding_curse");
        LootModifierApplier.Applied rolled = applyQuiet(allowed, List.of(curse), provider,
                new SplittableRandom(66L));
        assertEquals(List.of(BINDING_CURSE + "=1"), rolled.descriptions());
        assertTrue(rolled.skips().isEmpty(), () -> rolled.skips().toString());
    }

    /**
     * L-02: without {@code minecraft:curse} the authored {@code #rims:curse} group stands in, and the
     * fallback warns exactly once per draw instead of once per modifier. The warning is a process-wide
     * notice, so the test starts from a clean flag.
     */
    @Test void theAuthoredGroupIsOnlyAFallbackAndWarnsOncePerDraw() {
        LootModifierApplier.resetFallbackWarningForTests();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        seed(sword, registries, BINDING_CURSE);
        LootModifier certain = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);
        List<String> warnings = new ArrayList<>();
        LootModifierApplier.Applied applied = LootModifierApplier.apply(sword,
                List.of(certain, certain, certain), registries, new SplittableRandom(62L), warnings::add);
        assertEquals(Map.of(BINDING_CURSE, 1), enchantmentsOf(sword));
        assertTrue(applied.descriptions().isEmpty());
        assertEquals(3, applied.skips().size(), () -> applied.skips().toString());
        assertEquals(1, warnings.size(), () -> warnings.toString());
        assertTrue(warnings.getFirst().contains("minecraft:curse"), () -> warnings.getFirst());
        assertTrue(warnings.getFirst().contains("#rims:curse"), () -> warnings.getFirst());
    }

    /**
     * The fallback is a process-wide misconfiguration notice: repeated draws log it once, and the
     * test-only reset makes it observable again.
     */
    @Test void theFallbackWarningIsLoggedOncePerProcess() {
        LootModifierApplier.resetFallbackWarningForTests();
        List<String> warnings = new ArrayList<>();
        LootModifier curse = new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d);
        for (int draw = 0; draw < 3; draw++) {
            LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD), List.of(curse), registries,
                    new SplittableRandom(draw + 1L), warnings::add);
        }
        assertEquals(1, warnings.size(), () -> warnings.toString());
        assertTrue(warnings.getFirst().contains("minecraft:curse"), () -> warnings.getFirst());

        LootModifierApplier.resetFallbackWarningForTests();
        LootModifierApplier.apply(new ItemStack(Items.IRON_SWORD), List.of(curse), registries,
                new SplittableRandom(9L), warnings::add);
        assertEquals(2, warnings.size(), () -> warnings.toString());
    }

    @Test void anIncompatibleCurseGroupWritesNothingAndDoesNotThrow() {
        HolderLookup.Provider pickaxeOnly = pickaxeOnlyCurseProvider();
        CountingRandom random = new CountingRandom(41L);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        LootModifierApplier.Applied applied = LootModifierApplier.apply(sword,
                List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)), pickaxeOnly, random,
                warning -> {});
        assertNull(sword.get(DataComponents.ENCHANTMENTS));
        assertTrue(applied.descriptions().isEmpty());
        assertEquals(LootModifierApplier.MAX_RETRIES, random.candidateRolls);
        assertEquals(EnchantOutcome.NO_COMPATIBLE, applied.firstFailure().orElseThrow().outcome());

        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        LootModifierApplier.apply(pickaxe, List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)),
                pickaxeOnly, new SplittableRandom(42L), warning -> {});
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

    /**
     * A server that binds {@code minecraft:curse} with one curse the authored {@code #rims:curse} group does
     * not list, plus the two authored curses: only the global tag may decide what counts as a curse.
     */
    private static HolderLookup.Provider globalCurseProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        Holder<Enchantment> binding = enchantment(registry, "binding_curse", Items.IRON_SWORD, 1);
        Holder<Enchantment> vanishing = enchantment(registry, "vanishing_curse", Items.DIAMOND_PICKAXE, 1);
        Holder<Enchantment> custom = enchantment(registry, "custom_curse", Items.IRON_SWORD, 1);
        Map<TagKey<Enchantment>, List<Holder<Enchantment>>> tags = new LinkedHashMap<>();
        tags.put(EnchantmentTags.CURSE, List.of(binding, vanishing, custom));
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "curse")),
                List.of(binding, vanishing));
        registry.bindTags(tags);
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    /** {@code minecraft:curse} knows only {@code custom_curse}; {@code #rims:curse} keeps both authored ones. */
    private static HolderLookup.Provider customOnlyGlobalProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        Holder<Enchantment> binding = enchantment(registry, "binding_curse", Items.IRON_SWORD, 1);
        Holder<Enchantment> vanishing = enchantment(registry, "vanishing_curse", Items.DIAMOND_PICKAXE, 1);
        Holder<Enchantment> custom = enchantment(registry, "custom_curse", Items.IRON_SWORD, 1);
        Map<TagKey<Enchantment>, List<Holder<Enchantment>>> tags = new LinkedHashMap<>();
        tags.put(EnchantmentTags.CURSE, List.of(custom));
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "curse")),
                List.of(binding, vanishing));
        registry.bindTags(tags);
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    /** A registry where {@code #rims:empty} is a bound tag without members. */
    private static HolderLookup.Provider emptyGroupProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        registry.bindTags(Map.of(TagKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("rims", "empty")), List.of()));
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    /** Index 0 is sword-only and index 1 fits the pickaxe, so a compatible member does exist. */
    private static HolderLookup.Provider mixedGroupProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        Holder<Enchantment> swordOnly = enchantment(registry, "sharpness", Items.IRON_SWORD, 5);
        Holder<Enchantment> pickaxeOnly = enchantment(registry, "efficiency", Items.DIAMOND_PICKAXE, 5);
        registry.bindTags(Map.of(TagKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("rims", "mixed")), List.of(swordOnly, pickaxeOnly)));
        registry.freeze();
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    /**
     * Protection and blast_protection as vanilla declares them: both fit the chestplate, and
     * blast_protection lists protection as its exclusive partner, so an exclusivity-respecting writer would
     * keep only the first.
     */
    private static HolderLookup.Provider armorProvider() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        Holder<Enchantment> protection = enchantment(registry, "protection", Items.IRON_CHESTPLATE, 4,
                HolderSet.<Enchantment>empty());
        Holder<Enchantment> blast = enchantment(registry, "blast_protection", Items.IRON_CHESTPLATE, 4,
                HolderSet.direct(protection));
        Map<TagKey<Enchantment>, List<Holder<Enchantment>>> tags = new LinkedHashMap<>();
        tags.put(TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("rims", "protection")),
                List.of(protection));
        tags.put(TagKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("rims", "blast_protection")), List.of(blast));
        registry.bindTags(tags);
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
        assertEquals(EnchantOutcome.UNKNOWN_ENCHANTMENT, applied.firstFailure().orElseThrow().outcome());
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
        assertEquals(EnchantOutcome.GROUP_UNRESOLVED, applied.firstFailure().orElseThrow().outcome());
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
        assertEquals(EnchantOutcome.NO_REGISTRY, applied.firstFailure().orElseThrow().outcome());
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
        assertEquals(List.of(), applied.skips());
        assertTrue(applied.firstFailure().isEmpty());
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

    /** Always draws candidate 0, so a two-member group deterministically exhausts its budget. */
    private static final class FirstCandidateRandom implements java.util.random.RandomGenerator {
        private int candidateRolls;

        @Override
        public long nextLong() {
            return 0L;
        }

        @Override
        public int nextInt(int bound) {
            candidateRolls++;
            return 0;
        }

        @Override
        public double nextDouble() {
            return 0.0d;
        }
    }
}
