package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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
 * on the server thread of a live command.
 *
 * <p>{@code enchant_randomly} keeps only enchantments the drawn item is compatible with; an
 * incompatible roll is re-rolled up to {@link #MAX_RETRIES} times and then the whole modifier is
 * skipped. {@code enchant_curse} rolls one independent Bernoulli trial first: only a hit spends the
 * candidate rolls, and the entry still ends up with at most
 * {@link LootModifier#MAX_CURSES_PER_ENTRY} curse. Every roll and every level comes from the caller's
 * {@link RandomGenerator}, so one seed reproduces the same stack, including the discarded re-rolls.
 */
final class LootModifierApplier {
    /** Attempts to find an enchantment of the group that the drawn item accepts. */
    static final int MAX_RETRIES = 32;
    private static final Logger LOGGER = LoggerFactory.getLogger("rims");

    private LootModifierApplier() {}

    /**
     * The enriched stack plus one short {@code id=value} description per modifier that changed it.
     *
     * @param stack the same stack instance that was mutated, never a copy
     * @param descriptions descriptions in application order; a skipped modifier contributes nothing
     */
    record Applied(ItemStack stack, List<String> descriptions) {
        Applied {
            Objects.requireNonNull(stack, "stack");
            descriptions = List.copyOf(descriptions);
        }
    }

    /**
     * Applies every modifier in declaration order.
     *
     * @param stack stack to mutate; later modifiers see the changes of earlier ones
     * @param modifiers validated modifiers of the drawn entry
     * @param registries running server registries; {@code null} means no enchantment registry is bound
     * @param random the draw's generator, used for every random choice
     * @return the enriched stack and the applied descriptions
     */
    static Applied apply(ItemStack stack, List<LootModifier> modifiers, HolderLookup.Provider registries,
            RandomGenerator random) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(modifiers, "modifiers");
        Objects.requireNonNull(random, "random");
        if (modifiers.isEmpty()) return new Applied(stack, List.of());
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries == null ? null
                : registries.lookup(Registries.ENCHANTMENT).orElse(null);
        Set<Holder<Enchantment>> curses = curseCandidates(modifiers, enchantments);
        boolean cursePresent = hasCurse(stack, curses);
        List<String> descriptions = new ArrayList<>(modifiers.size());
        for (int index = 0; index < modifiers.size(); index++) {
            LootModifier modifier = modifiers.get(index);
            String description = applyOne(stack, modifier, enchantments, random, curses, cursePresent);
            if (description != null) descriptions.add(description);
            cursePresent = cursePresent || hasCurse(stack, curses);
        }
        return new Applied(stack, descriptions);
    }

    private static String applyOne(ItemStack stack, LootModifier modifier,
            HolderLookup.RegistryLookup<Enchantment> enchantments, RandomGenerator random,
            Set<Holder<Enchantment>> curses, boolean cursePresent) {
        if (modifier instanceof LootModifier.EnchantRandomly enchantRandomly) {
            return applyEnchantRandomly(stack, enchantRandomly, enchantments, random);
        }
        if (modifier instanceof LootModifier.EnchantCurse enchantCurse) {
            return applyEnchantCurse(stack, enchantCurse, enchantments, random, cursePresent);
        }
        if (modifier instanceof LootModifier.SetEnchantments setEnchantments) {
            return applySetEnchantments(stack, setEnchantments, enchantments, curses, cursePresent);
        }
        if (modifier instanceof LootModifier.SetDamage setDamage) {
            return applySetDamage(stack, setDamage, random);
        }
        return applySetComponents(stack, (LootModifier.SetComponents) modifier);
    }

    private static String applyEnchantRandomly(ItemStack stack, LootModifier.EnchantRandomly modifier,
            HolderLookup.RegistryLookup<Enchantment> enchantments, RandomGenerator random) {
        if (enchantments == null) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: no enchantment registry is bound",
                    LootModifier.TYPE_ENCHANT_RANDOMLY, itemId(stack));
            return null;
        }
        HolderSet.Named<Enchantment> group = enchantmentGroup(enchantments, modifier.group());
        if (group == null) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: enchantment group {} is not registered",
                    LootModifier.TYPE_ENCHANT_RANDOMLY, itemId(stack), modifier.group());
            return null;
        }
        List<Holder<Enchantment>> candidates = new ArrayList<>();
        for (Holder<Enchantment> holder : group) {
            if (holder != null) candidates.add(holder);
        }
        if (candidates.isEmpty()) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: enchantment group {} is empty",
                    LootModifier.TYPE_ENCHANT_RANDOMLY, itemId(stack), modifier.group());
            return null;
        }
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            Holder<Enchantment> holder = candidates.get(random.nextInt(candidates.size()));
            if (!holder.value().canEnchant(stack)) continue;
            int level = modifier.minLevel() == modifier.maxLevel()
                    ? modifier.minLevel()
                    : random.nextInt(modifier.maxLevel() - modifier.minLevel() + 1) + modifier.minLevel();
            setEnchantment(stack, holder, level);
            return enchantmentName(holder) + "=" + level;
        }
        LOGGER.warn("RIMS loot modifier {} skipped for {}: no enchantment of {} fits the item after {} attempts",
                LootModifier.TYPE_ENCHANT_RANDOMLY, itemId(stack), modifier.group(), MAX_RETRIES);
        return null;
    }

    private static String applyEnchantCurse(ItemStack stack, LootModifier.EnchantCurse modifier,
            HolderLookup.RegistryLookup<Enchantment> enchantments, RandomGenerator random,
            boolean cursePresent) {
        if (cursePresent) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: the entry already carries a curse (limit {})",
                    LootModifier.TYPE_ENCHANT_CURSE, itemId(stack), LootModifier.MAX_CURSES_PER_ENTRY);
            return null;
        }
        if (enchantments == null) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: no enchantment registry is bound",
                    LootModifier.TYPE_ENCHANT_CURSE, itemId(stack));
            return null;
        }
        HolderSet.Named<Enchantment> group = enchantmentGroup(enchantments, modifier.group());
        if (group == null) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: enchantment group {} is not registered",
                    LootModifier.TYPE_ENCHANT_CURSE, itemId(stack), modifier.group());
            return null;
        }
        List<Holder<Enchantment>> candidates = new ArrayList<>();
        for (Holder<Enchantment> holder : group) {
            if (holder != null) candidates.add(holder);
        }
        if (candidates.isEmpty()) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: enchantment group {} is empty",
                    LootModifier.TYPE_ENCHANT_CURSE, itemId(stack), modifier.group());
            return null;
        }
        if (!(random.nextDouble() < modifier.chance())) return null;
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            Holder<Enchantment> holder = candidates.get(random.nextInt(candidates.size()));
            if (!holder.value().canEnchant(stack)) continue;
            int level = modifier.minLevel() == modifier.maxLevel()
                    ? modifier.minLevel()
                    : random.nextInt(modifier.maxLevel() - modifier.minLevel() + 1) + modifier.minLevel();
            setEnchantment(stack, holder, level);
            return enchantmentName(holder) + "=" + level;
        }
        LOGGER.warn("RIMS loot modifier {} skipped for {}: no curse of {} fits the item after {} attempts",
                LootModifier.TYPE_ENCHANT_CURSE, itemId(stack), modifier.group(), MAX_RETRIES);
        return null;
    }

    /**
     * Members of every {@code enchant_curse} group the entry declares, resolved once up front so the
     * one-curse cap observes the same set before and after every modifier, including the curses a
     * {@code set_enchantments} map writes.
     */
    private static Set<Holder<Enchantment>> curseCandidates(List<LootModifier> modifiers,
            HolderLookup.RegistryLookup<Enchantment> enchantments) {
        Set<Holder<Enchantment>> candidates = new LinkedHashSet<>();
        if (enchantments == null) return candidates;
        for (LootModifier modifier : modifiers) {
            if (!(modifier instanceof LootModifier.EnchantCurse enchantCurse)) continue;
            HolderSet.Named<Enchantment> group = enchantmentGroup(enchantments, enchantCurse.group());
            if (group == null) continue;
            for (Holder<Enchantment> holder : group) {
                if (holder != null) candidates.add(holder);
            }
        }
        return candidates;
    }

    private static boolean hasCurse(ItemStack stack, Set<Holder<Enchantment>> curses) {
        if (curses.isEmpty()) return false;
        ItemEnchantments current = stack.get(DataComponents.ENCHANTMENTS);
        if (current == null) return false;
        for (Holder<Enchantment> holder : current.keySet()) {
            if (curses.contains(holder)) return true;
        }
        return false;
    }

    private static String applySetEnchantments(ItemStack stack, LootModifier.SetEnchantments modifier,
            HolderLookup.RegistryLookup<Enchantment> enchantments, Set<Holder<Enchantment>> curses,
            boolean cursePresent) {
        if (enchantments == null) {
            LOGGER.warn("RIMS loot modifier {} skipped for {}: no enchantment registry is bound",
                    LootModifier.TYPE_SET_ENCHANTMENTS, itemId(stack));
            return null;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchantments(stack));
        StringBuilder description = new StringBuilder();
        boolean curseWritten = cursePresent;
        for (var member : modifier.enchantments().entrySet()) {
            Identifier id = Identifier.tryParse(member.getKey());
            Holder.Reference<Enchantment> holder = id == null ? null
                    : enchantments.get(ResourceKey.create(Registries.ENCHANTMENT, id)).orElse(null);
            if (holder == null) {
                LOGGER.warn("RIMS loot modifier {} skipped for {}: unknown enchantment {}",
                        LootModifier.TYPE_SET_ENCHANTMENTS, itemId(stack), member.getKey());
                return null;
            }
            if (curses.contains(holder)) {
                if (curseWritten) {
                    LOGGER.warn("RIMS loot modifier {} skipped {} for {}: the entry already carries a curse"
                            + " (limit {})", LootModifier.TYPE_SET_ENCHANTMENTS, member.getKey(),
                            itemId(stack), LootModifier.MAX_CURSES_PER_ENTRY);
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

    private static void setEnchantment(ItemStack stack, Holder<Enchantment> holder, int level) {
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchantments(stack));
        mutable.set(holder, level);
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
    }

    private static ItemEnchantments currentEnchantments(ItemStack stack) {
        ItemEnchantments current = stack.get(DataComponents.ENCHANTMENTS);
        return current == null ? ItemEnchantments.EMPTY : current;
    }

    private static HolderSet.Named<Enchantment> enchantmentGroup(
            HolderLookup.RegistryLookup<Enchantment> enchantments, String group) {
        Identifier id = Identifier.tryParse(group.substring(1));
        if (id == null) return null;
        return enchantments.get(TagKey.create(Registries.ENCHANTMENT, id)).orElse(null);
    }

    private static String enchantmentName(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(key -> key.identifier().toString()).orElse("<unbound enchantment>");
    }

    private static String itemId(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}