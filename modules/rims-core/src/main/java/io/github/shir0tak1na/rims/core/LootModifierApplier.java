package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Applies the draw-time {@link LootModifier} list of a drawn loot entry to a real {@code ItemStack}.
 *
 * <p>Resolution is best effort by design: the loot table is data, so an operator can reference an
 * enchantment id or an enchantment group that this server does not ship. Such a modifier is skipped
 * with one {@code LOGGER.warn} instead of aborting the draw, because the alternative is an exception
 * on the server thread of a live command. A skipped enchantment modifier also records *why* it was
 * skipped (see {@link EnchantOutcome}) so the operator can tell an authoring mistake from a roll that
 * simply ran out of budget.
 *
 * <p>Two rules shape the result, and both look at the stack itself:
 *
 * <ul>
 *   <li><b>Global curse set.</b> The curse definition is the server's own {@code minecraft:curse}
 *       enchantment tag ({@link EnchantmentTags#CURSE}), not the groups this entry happens to declare.
 *       The authored {@code #rims:curse} group is only the fallback used, with one warning per
 *       process, when that tag is missing or empty. Ordinary enchantment modifiers ({@code enchant_randomly},
 *       {@code set_enchantments}) run first and {@code enchant_curse} runs last, so the curse rule
 *       observes the entry's final enchantment set: an entry that already carries any curse of the
 *       global set never gains a second one ({@link LootModifier#MAX_CURSES_PER_ENTRY}).</li>
 *   <li><b>No exclusivity check.</b> {@code enchant_randomly} only asks
 *       {@link Enchantment#canEnchant}, so mutually exclusive pairs such as {@code protection} and
 *       {@code blast_protection} coexist on one stack. That is the frozen design: the loot author
 *       decides which enchantments an entry may carry, and item compatibility is the only filter.</li>
 * </ul>
 *
 * <p>{@code enchant_randomly} draws with replacement from the whole group and gives up after
 * {@link #MAX_RETRIES} rolls; on giving up it reports {@link EnchantOutcome#NO_COMPATIBLE} only when no
 * member can ever fit the item, and {@link EnchantOutcome#EXHAUSTED} when a compatible member exists
 * but the budget never drew it. {@code enchant_curse} rolls one independent Bernoulli trial first:
 * only a hit spends the candidate rolls. Every roll and every level comes from the caller's
 * {@link RandomGenerator}, so one seed reproduces the same stack, including the discarded re-rolls.
 */
final class LootModifierApplier {
    /** Attempts to find an enchantment of the group that the drawn item accepts. */
    static final int MAX_RETRIES = 32;
    /** Authoritative global curse definition: the server's {@code minecraft:curse} enchantment tag. */
    private static final TagKey<Enchantment> GLOBAL_CURSE_TAG = EnchantmentTags.CURSE;
    /** Authored fallback group, consulted only when {@link #GLOBAL_CURSE_TAG} is missing or empty. */
    private static final TagKey<Enchantment> FALLBACK_CURSE_TAG =
            tagOf(LootModifier.DEFAULT_CURSE_GROUP);
    private static final Logger LOGGER = LoggerFactory.getLogger("rims");
    /**
     * Set once the authored {@code #rims:curse} fallback has been announced, so a server that never
     * binds {@code minecraft:curse} logs the misconfiguration once per process instead of once per draw.
     */
    private static final AtomicBoolean FALLBACK_WARNING_EMITTED = new AtomicBoolean();

    private LootModifierApplier() {}

    /**
     * Clears the once-per-process fallback warning, so a test can prove that it is emitted again after
     * the reset. Production code never calls this: the warning is supposed to stay silent for the rest
     * of the process.
     */
    static void resetFallbackWarningForTests() {
        FALLBACK_WARNING_EMITTED.set(false);
    }

    /**
     * One enchantment modifier that changed nothing, with the reason it changed nothing.
     *
     * @param modifier the operator-facing recipe of the modifier, e.g. {@code enchant_randomly #rims:weapon l1..3}
     * @param outcome why it changed nothing; never {@link EnchantOutcome#APPLIED}
     */
    record Skip(String modifier, EnchantOutcome outcome) {
        Skip {
            Objects.requireNonNull(modifier, "modifier");
            Objects.requireNonNull(outcome, "outcome");
            if (outcome == EnchantOutcome.APPLIED) {
                throw new IllegalArgumentException("an applied modifier is not a skip");
            }
        }
    }

    /**
     * One entry's global curse view: the members that count as a curse plus where that set came from.
     *
     * @param members the enchantments that count as a curse
     * @param authoritative true when the members come from {@code minecraft:curse}, false when the
     *        authored {@code #rims:curse} fallback had to stand in for it
     */
    record CurseSet(Set<Holder<Enchantment>> members, boolean authoritative) {
        CurseSet {
            Objects.requireNonNull(members, "members");
            members = Set.copyOf(members);
        }

        /** The set a draw uses when it never needs a curse decision. */
        static CurseSet unused() {
            return new CurseSet(Set.of(), true);
        }

        boolean contains(Holder<Enchantment> holder) {
            return members.contains(holder);
        }

        /** Operator-facing name of the set this draw used. */
        String describe() {
            return authoritative ? "minecraft:curse" : LootModifier.DEFAULT_CURSE_GROUP + " (fallback)";
        }
    }

    /**
     * The enriched stack plus one short {@code id=value} description per modifier that changed it.
     *
     * @param stack the same stack instance that was mutated, never a copy
     * @param descriptions descriptions in application order; a skipped modifier contributes nothing
     * @param skips enchantment modifiers that changed nothing, in application order; {@code set_damage}
     *        and {@code set_components} failures stay log-only because they have a single cause
     */
    record Applied(ItemStack stack, List<String> descriptions, List<Skip> skips) {
        Applied {
            Objects.requireNonNull(stack, "stack");
            descriptions = List.copyOf(descriptions);
            skips = List.copyOf(skips);
        }

        /** The first enchantment modifier that changed nothing, in application order. */
        Optional<Skip> firstFailure() {
            return skips.isEmpty() ? Optional.empty() : Optional.of(skips.getFirst());
        }
    }

    /**
     * Applies every modifier: ordinary enchantment modifiers in declaration order first,
     * {@code enchant_curse} last, so the one-curse rule observes the entry's final enchantment set.
     *
     * @param stack stack to mutate; later modifiers see the changes of earlier ones
     * @param modifiers validated modifiers of the drawn entry
     * @param registries running server registries; {@code null} means no enchantment registry is bound
     * @param random the draw's generator, used for every random choice
     * @return the enriched stack, the applied descriptions and the enchantment modifiers that failed
     */
    static Applied apply(ItemStack stack, List<LootModifier> modifiers, HolderLookup.Provider registries,
            RandomGenerator random) {
        return apply(stack, modifiers, registries, random, LOGGER::warn);
    }

    /**
     * Same as {@link #apply(ItemStack, List, HolderLookup.Provider, RandomGenerator)}, with the fallback
     * curse warning routed to {@code warnings}: a test can then pin the wording and prove the fallback
     * warns once per process instead of once per modifier or once per draw.
     */
    static Applied apply(ItemStack stack, List<LootModifier> modifiers, HolderLookup.Provider registries,
            RandomGenerator random, Consumer<String> warnings) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(modifiers, "modifiers");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(warnings, "warnings");
        if (modifiers.isEmpty()) return new Applied(stack, List.of(), List.of());
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries == null ? null
                : registries.lookup(Registries.ENCHANTMENT).orElse(null);
        CurseSet curses = curseSet(enchantments, modifiers, warnings);
        List<String> descriptions = new ArrayList<>(modifiers.size());
        List<Skip> skips = new ArrayList<>(0);
        // Phase 1: ordinary enchantment, damage and presentation modifiers, in declaration order.
        for (LootModifier modifier : modifiers) {
            if (modifier instanceof LootModifier.EnchantCurse) continue;
            String description = applyOne(stack, modifier, enchantments, random, curses, skips);
            if (description != null) descriptions.add(description);
        }
        // Phase 2: curses last, at most one per entry, judged against the global curse set.
        boolean curseApplied = false;
        for (LootModifier modifier : modifiers) {
            if (!(modifier instanceof LootModifier.EnchantCurse enchantCurse)) continue;
            String description = applyEnchantCurse(stack, modifier, enchantCurse, enchantments, random, curses,
                    curseApplied, skips);
            if (description != null) {
                descriptions.add(description);
                curseApplied = true;
            }
        }
        return new Applied(stack, descriptions, skips);
    }

    private static String applyOne(ItemStack stack, LootModifier modifier,
            HolderLookup.RegistryLookup<Enchantment> enchantments, RandomGenerator random, CurseSet curses,
            List<Skip> skips) {
        if (modifier instanceof LootModifier.EnchantRandomly enchantRandomly) {
            return applyEnchantRandomly(stack, modifier, enchantRandomly, enchantments, random, skips);
        }
        if (modifier instanceof LootModifier.SetEnchantments setEnchantments) {
            return applySetEnchantments(stack, modifier, setEnchantments, enchantments, curses, skips);
        }
        if (modifier instanceof LootModifier.SetDamage setDamage) {
            return applySetDamage(stack, setDamage, random);
        }
        return applySetComponents(stack, (LootModifier.SetComponents) modifier);
    }

    private static String applyEnchantRandomly(ItemStack stack, LootModifier modifier,
            LootModifier.EnchantRandomly enchantRandomly, HolderLookup.RegistryLookup<Enchantment> enchantments,
            RandomGenerator random, List<Skip> skips) {
        if (enchantments == null) {
            return failed(stack, modifier, EnchantOutcome.NO_REGISTRY, skips,
                    "no enchantment registry is bound");
        }
        HolderSet.Named<Enchantment> group = enchantmentGroup(enchantments, enchantRandomly.group());
        if (group == null) {
            return failed(stack, modifier, EnchantOutcome.GROUP_UNRESOLVED, skips,
                    "enchantment group " + enchantRandomly.group() + " is not registered");
        }
        List<Holder<Enchantment>> candidates = members(group);
        if (candidates.isEmpty()) {
            return failed(stack, modifier, EnchantOutcome.GROUP_EMPTY, skips,
                    "enchantment group " + enchantRandomly.group() + " is empty");
        }
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            Holder<Enchantment> holder = candidates.get(random.nextInt(candidates.size()));
            if (!holder.value().canEnchant(stack)) continue;
            int level = level(enchantRandomly.minLevel(), enchantRandomly.maxLevel(), random);
            setEnchantment(stack, holder, level);
            return enchantmentName(holder) + "=" + level;
        }
        EnchantOutcome outcome = failureOf(candidates, stack);
        return failed(stack, modifier, outcome, skips, outcome == EnchantOutcome.EXHAUSTED
                ? "a compatible enchantment of " + enchantRandomly.group() + " exists but none was drawn in "
                        + MAX_RETRIES + " rolls"
                : "no enchantment of " + enchantRandomly.group() + " can enchant the item");
    }

    private static String applyEnchantCurse(ItemStack stack, LootModifier modifier,
            LootModifier.EnchantCurse enchantCurse, HolderLookup.RegistryLookup<Enchantment> enchantments,
            RandomGenerator random, CurseSet curses, boolean curseApplied, List<Skip> skips) {
        if (hasCurse(stack, curses) || curseApplied) {
            return failed(stack, modifier, EnchantOutcome.CURSE_PRESENT, skips,
                    "the entry already carries a curse of " + curses.describe() + " (limit "
                            + LootModifier.MAX_CURSES_PER_ENTRY + ")");
        }
        if (enchantments == null) {
            return failed(stack, modifier, EnchantOutcome.NO_REGISTRY, skips,
                    "no enchantment registry is bound");
        }
        HolderSet.Named<Enchantment> group = enchantmentGroup(enchantments, enchantCurse.group());
        if (group == null) {
            return failed(stack, modifier, EnchantOutcome.GROUP_UNRESOLVED, skips,
                    "enchantment group " + enchantCurse.group() + " is not registered");
        }
        List<Holder<Enchantment>> candidates = members(group);
        if (candidates.isEmpty()) {
            return failed(stack, modifier, EnchantOutcome.GROUP_EMPTY, skips,
                    "enchantment group " + enchantCurse.group() + " is empty");
        }
        // A chance miss is a normal outcome, not a failure: it consumes no roll and records no skip.
        if (!(random.nextDouble() < enchantCurse.chance())) return null;
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            Holder<Enchantment> holder = candidates.get(random.nextInt(candidates.size()));
            if (!holder.value().canEnchant(stack)) continue;
            int level = level(enchantCurse.minLevel(), enchantCurse.maxLevel(), random);
            setEnchantment(stack, holder, level);
            return enchantmentName(holder) + "=" + level;
        }
        EnchantOutcome outcome = failureOf(candidates, stack);
        return failed(stack, modifier, outcome, skips, outcome == EnchantOutcome.EXHAUSTED
                ? "a compatible curse of " + enchantCurse.group() + " exists but none was drawn in "
                        + MAX_RETRIES + " rolls"
                : "no curse of " + enchantCurse.group() + " can enchant the item");
    }

    /**
     * Resolves the global curse set of one draw: the server's {@code minecraft:curse} tag first, the
     * authored {@code #rims:curse} group only when that tag is missing or empty. The fallback warns once
     * per process ({@link #FALLBACK_WARNING_EMITTED}) - not once per modifier and not once per draw - so a
     * misconfigured registry cannot flood the log no matter how often the table is drawn.
     *
     * <p>The set is resolved once and then reused for every modifier, so a curse written earlier in the
     * same entry is judged by exactly the same definition as a curse the item already carried.
     */
    private static CurseSet curseSet(HolderLookup.RegistryLookup<Enchantment> enchantments,
            List<LootModifier> modifiers, Consumer<String> warnings) {
        if (enchantments == null || !needsCurseSet(modifiers)) return CurseSet.unused();
        HolderSet.Named<Enchantment> global = namedGroup(enchantments, GLOBAL_CURSE_TAG);
        if (global != null && global.size() > 0) return new CurseSet(Set.copyOf(members(global)), true);
        HolderSet.Named<Enchantment> fallback = namedGroup(enchantments, FALLBACK_CURSE_TAG);
        Set<Holder<Enchantment>> fallbackMembers = fallback == null ? Set.of()
                : new LinkedHashSet<>(members(fallback));
        if (FALLBACK_WARNING_EMITTED.compareAndSet(false, true)) {
            warnings.accept("RIMS loot: enchantment tag " + GLOBAL_CURSE_TAG.location()
                    + " is missing or empty; the one-curse rule falls back to "
                    + LootModifier.DEFAULT_CURSE_GROUP + " (" + fallbackMembers.size() + " member(s))");
        }
        return new CurseSet(fallbackMembers, false);
    }

    /** True when some modifier of the entry asks whether the stack already carries a curse. */
    private static boolean needsCurseSet(List<LootModifier> modifiers) {
        for (LootModifier modifier : modifiers) {
            if (modifier instanceof LootModifier.EnchantCurse) return true;
            if (modifier instanceof LootModifier.SetEnchantments) return true;
        }
        return false;
    }

    private static boolean hasCurse(ItemStack stack, CurseSet curses) {
        if (curses.members().isEmpty()) return false;
        for (Holder<Enchantment> holder : currentEnchantments(stack).keySet()) {
            if (curses.contains(holder)) return true;
        }
        return false;
    }

    private static String applySetEnchantments(ItemStack stack, LootModifier modifier,
            LootModifier.SetEnchantments setEnchantments, HolderLookup.RegistryLookup<Enchantment> enchantments,
            CurseSet curses, List<Skip> skips) {
        if (enchantments == null) {
            return failed(stack, modifier, EnchantOutcome.NO_REGISTRY, skips,
                    "no enchantment registry is bound");
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchantments(stack));
        StringBuilder description = new StringBuilder();
        boolean curseWritten = hasCurse(stack, curses);
        for (var member : setEnchantments.enchantments().entrySet()) {
            Identifier id = Identifier.tryParse(member.getKey());
            Holder.Reference<Enchantment> holder = id == null ? null
                    : enchantments.get(ResourceKey.create(Registries.ENCHANTMENT, id)).orElse(null);
            if (holder == null) {
                return failed(stack, modifier, EnchantOutcome.UNKNOWN_ENCHANTMENT, skips,
                        "unknown enchantment " + member.getKey());
            }
            if (curses.contains(holder)) {
                if (curseWritten) {
                    LOGGER.warn("RIMS loot modifier {} skipped {} for {}: the entry already carries a curse"
                            + " of {} (limit {})", modifier.describe(), member.getKey(), itemId(stack),
                            curses.describe(), LootModifier.MAX_CURSES_PER_ENTRY);
                    continue;
                }
                curseWritten = true;
            }
            mutable.set(holder, member.getValue());
            if (!description.isEmpty()) description.append(',');
            description.append(member.getKey()).append('=').append(member.getValue());
        }
        if (description.isEmpty()) return null;
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
        return description.toString();
    }

    private static String applySetDamage(ItemStack stack, LootModifier.SetDamage modifier,
            RandomGenerator random) {
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: the item declares no maximum durability",
                    LootModifier.TYPE_SET_DAMAGE, itemId(stack));
            return null;
        }
        double proportion = modifier.min() == modifier.max()
                ? modifier.min()
                : random.nextDouble(modifier.min(), modifier.max());
        int damage = (int) Math.round(proportion * maxDamage);
        damage = Math.max(0, Math.min(maxDamage, damage));
        stack.set(DataComponents.DAMAGE, damage);
        return "damage=" + damage;
    }

    private static String applySetComponents(ItemStack stack, LootModifier.SetComponents modifier) {
        List<Component> lines = new ArrayList<>(modifier.lore().size());
        for (String line : modifier.lore()) lines.add(Component.literal(line));
        stack.set(DataComponents.LORE, new ItemLore(List.copyOf(lines)));
        return "lore[" + modifier.lore().size() + "]";
    }

    /**
     * Logs the skip once and records its outcome, so the command line can name the same reason the log
     * carries instead of one generic "incompatible" wording for every failure.
     */
    private static String failed(ItemStack stack, LootModifier modifier, EnchantOutcome outcome,
            List<Skip> skips, String reason) {
        LOGGER.warn("RIMS loot modifier {} skipped for {}: {}", modifier.describe(), itemId(stack), reason);
        skips.add(new Skip(modifier.describe(), outcome));
        return null;
    }

    /**
     * Failure kind of a group after the whole retry budget: no member can ever fit the item
     * ({@link EnchantOutcome#NO_COMPATIBLE}) versus a compatible member the with-replacement rolls never
     * drew ({@link EnchantOutcome#EXHAUSTED}). This runs only on the failure path, so the roll sequence and
     * its distribution are untouched.
     */
    private static EnchantOutcome failureOf(List<Holder<Enchantment>> candidates, ItemStack stack) {
        for (Holder<Enchantment> holder : candidates) {
            if (holder.value().canEnchant(stack)) return EnchantOutcome.EXHAUSTED;
        }
        return EnchantOutcome.NO_COMPATIBLE;
    }

    private static int level(int minLevel, int maxLevel, RandomGenerator random) {
        return minLevel == maxLevel ? minLevel : random.nextInt(maxLevel - minLevel + 1) + minLevel;
    }

    private static void setEnchantment(ItemStack stack, Holder<Enchantment> holder, int level) {
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchantments(stack));
        mutable.set(holder, level);
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
    }

    private static ItemEnchantments currentEnchantments(ItemStack stack) {
        ItemEnchantments current = stack.get(DataComponents.ENCHANTMENTS);
        return current == null ? ItemEnchantments.EMPTY : current;
    }

    private static List<Holder<Enchantment>> members(HolderSet<Enchantment> group) {
        List<Holder<Enchantment>> holders = new ArrayList<>();
        for (Holder<Enchantment> holder : group) {
            if (holder != null) holders.add(holder);
        }
        return holders;
    }

    private static HolderSet.Named<Enchantment> enchantmentGroup(
            HolderLookup.RegistryLookup<Enchantment> enchantments, String group) {
        Identifier id = Identifier.tryParse(group.substring(1));
        if (id == null) return null;
        return namedGroup(enchantments, TagKey.create(Registries.ENCHANTMENT, id));
    }

    /** Bound tag lookup: an absent or unbound tag is indistinguishable from an empty group. */
    private static HolderSet.Named<Enchantment> namedGroup(
            HolderLookup.RegistryLookup<Enchantment> enchantments, TagKey<Enchantment> tag) {
        HolderSet.Named<Enchantment> group = enchantments.get(tag).orElse(null);
        return group == null || !group.isBound() ? null : group;
    }

    private static TagKey<Enchantment> tagOf(String group) {
        return TagKey.create(Registries.ENCHANTMENT, Identifier.parse(group.substring(1)));
    }

    private static String enchantmentName(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(key -> key.identifier().toString()).orElse("<unbound enchantment>");
    }

    private static String itemId(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
