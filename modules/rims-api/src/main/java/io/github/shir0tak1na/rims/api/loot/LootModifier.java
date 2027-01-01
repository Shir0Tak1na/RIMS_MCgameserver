package io.github.shir0tak1na.rims.api.loot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * One optional draw-time modifier of a loot entry (authoring schema 2, {@code modifiers}).
 *
 * <p>A modifier is not part of the frozen {@code LootCatalog} identity: the catalog only describes the
 * weighted graph, while this value object describes what happens to the {@code ItemStack} after the
 * draw picked an entry. The type-specific grammar is validated by the canonical constructor, so every
 * instance is already legal; {@link LootTable} adds the modifiers to its own canonical encoding and
 * therefore to {@code contentHash}, while the catalog hash stays untouched.
 *
 * <p>Five types are frozen by v1:
 * <ul>
 *   <li>{@code enchant_randomly} - draw a random compatible enchantment out of a {@code #ns:path} group</li>
 *   <li>{@code enchant_curse} - roll one Bernoulli trial and, on a hit, write one compatible curse</li>
 *   <li>{@code set_enchantments} - write a fixed enchantment id to level map</li>
 *   <li>{@code set_damage} - set the damage component to a fraction of the maximum durability</li>
 *   <li>{@code set_components} - set presentation components, currently {@code lore} only</li>
 * </ul>
 *
 * <p>{@link LootTable} preserves declaration order: modifiers are applied one after another, so
 * {@code set_enchantments} after {@code enchant_randomly} wins for the same enchantment. The one
 * exception is {@link #MAX_CURSES_PER_ENTRY}: a curse already on the entry is never doubled.
 */
public sealed interface LootModifier permits LootModifier.EnchantRandomly, LootModifier.EnchantCurse,
        LootModifier.SetEnchantments, LootModifier.SetDamage, LootModifier.SetComponents {
    /** JSON {@code type} of {@link EnchantRandomly}. */
    String TYPE_ENCHANT_RANDOMLY = "enchant_randomly";
    /** JSON {@code type} of {@link SetEnchantments}. */
    String TYPE_SET_ENCHANTMENTS = "set_enchantments";
    /** JSON {@code type} of {@link SetDamage}. */
    String TYPE_SET_DAMAGE = "set_damage";
    /** JSON {@code type} of {@link SetComponents}. */
    String TYPE_SET_COMPONENTS = "set_components";
    /** JSON {@code type} of {@link EnchantCurse}. */
    String TYPE_ENCHANT_CURSE = "enchant_curse";
    /** Enchantment group {@link EnchantCurse} falls back to when the author omits {@code group}. */
    String DEFAULT_CURSE_GROUP = "#rims:curse";

    /** Smallest accepted enchantment level, inclusive. */
    int MIN_LEVEL = 1;
    /** Largest accepted enchantment level, inclusive. */
    int MAX_LEVEL = 255;
    /** Largest accepted number of enchantments in one {@link SetEnchantments}. */
    int MAX_ENCHANTMENTS = 64;
    /** Largest accepted number of lore lines in one {@link SetComponents}. */
    int MAX_LORE_LINES = 32;
    /** Largest accepted length of one lore line, in UTF-16 code units. */
    int MAX_LORE_LINE_LENGTH = 256;
    /** Largest accepted number of modifiers on one entry. */
    int MAX_PER_ENTRY = 16;
    /** Default probability of the single {@link EnchantCurse} trial, in {@code [0.0, 1.0]}. */
    double DEFAULT_CHANCE = 0.20d;
    /** Largest number of curses one entry may end up with, whichever modifier writes them. */
    int MAX_CURSES_PER_ENTRY = 1;

    /** Authoring {@code type} word of this modifier. */
    String type();

    /** Short operator-facing description, e.g. {@code enchant_randomly #rims:weapon l1..3}. */
    String describe();

    /** True when {@code candidate} is a lowercase {@code namespace:path} id of at most 256 characters. */
    static boolean isNamespacedId(String candidate) {
        return LootModifierRules.isNamespacedId(candidate);
    }

    /** True when {@code candidate} is a {@code #namespace:path} group reference, as used by tags. */
    static boolean isGroupReference(String candidate) {
        return LootModifierRules.isGroupReference(candidate);
    }

    /** Draws one enchantment out of an enchantment tag group and applies it to the item. */
    record EnchantRandomly(String group, int minLevel, int maxLevel) implements LootModifier {
        public EnchantRandomly {
            if (!isGroupReference(group)) {
                throw new IllegalArgumentException("group must be written as #namespace:path, e.g. #rims:weapon, got "
                        + group);
            }
            if (minLevel < MIN_LEVEL || minLevel > MAX_LEVEL) {
                throw new IllegalArgumentException("minLevel " + minLevel + " outside [" + MIN_LEVEL + ", "
                        + MAX_LEVEL + "]");
            }
            if (maxLevel < MIN_LEVEL || maxLevel > MAX_LEVEL) {
                throw new IllegalArgumentException("maxLevel " + maxLevel + " outside [" + MIN_LEVEL + ", "
                        + MAX_LEVEL + "]");
            }
            if (minLevel > maxLevel) {
                throw new IllegalArgumentException("minLevel " + minLevel + " exceeds maxLevel " + maxLevel);
            }
        }

        /** Modifier with the default {@code [1,1]} level range. */
        public EnchantRandomly(String group) {
            this(group, MIN_LEVEL, MIN_LEVEL);
        }

        @Override
        public String type() {
            return TYPE_ENCHANT_RANDOMLY;
        }

        @Override
        public String describe() {
            return TYPE_ENCHANT_RANDOMLY + " " + group + " l" + minLevel + ".." + maxLevel;
        }
    }

    /**
     * Rolls one independent Bernoulli trial and, on a hit, writes one curse out of a group.
     *
     * <p>{@code chance} is the hit probability in {@code [0.0, 1.0]}; {@code 0} means the entry never
     * gets a curse. The written enchantment is drawn out of {@code group} and must satisfy
     * {@code Enchantment.canEnchant} for the drawn item, so an item that accepts no member of the group
     * is left untouched. The trial is independent of every other roll, so one seed still reproduces the
     * whole stack. An entry never carries more than {@link #MAX_CURSES_PER_ENTRY} curse: a later
     * {@code enchant_curse} is skipped, and {@code set_enchantments} skips the curse ids that would
     * exceed the limit.
     */
    record EnchantCurse(String group, int minLevel, int maxLevel, double chance) implements LootModifier {
        public EnchantCurse {
            if (!isGroupReference(group)) {
                throw new IllegalArgumentException("group must be written as #namespace:path, e.g. "
                        + DEFAULT_CURSE_GROUP + ", got " + group);
            }
            if (minLevel < MIN_LEVEL || minLevel > MAX_LEVEL) {
                throw new IllegalArgumentException("minLevel " + minLevel + " outside [" + MIN_LEVEL + ", "
                        + MAX_LEVEL + "]");
            }
            if (maxLevel < MIN_LEVEL || maxLevel > MAX_LEVEL) {
                throw new IllegalArgumentException("maxLevel " + maxLevel + " outside [" + MIN_LEVEL + ", "
                        + MAX_LEVEL + "]");
            }
            if (minLevel > maxLevel) {
                throw new IllegalArgumentException("minLevel " + minLevel + " exceeds maxLevel " + maxLevel);
            }
            if (Double.isNaN(chance) || chance < 0.0d || chance > 1.0d) {
                throw new IllegalArgumentException("chance " + chance + " outside [0.0, 1.0]");
            }
        }

        /** Modifier with the default {@code #rims:curse} group, {@code [1,1]} levels and 20% chance. */
        public EnchantCurse() {
            this(DEFAULT_CURSE_GROUP, MIN_LEVEL, MIN_LEVEL, DEFAULT_CHANCE);
        }

        /** Modifier with the default {@code [1,1]} levels and the default 20% chance. */
        public EnchantCurse(String group) {
            this(group, MIN_LEVEL, MIN_LEVEL, DEFAULT_CHANCE);
        }

        /** Modifier with the default 20% chance. */
        public EnchantCurse(String group, int minLevel, int maxLevel) {
            this(group, minLevel, maxLevel, DEFAULT_CHANCE);
        }

        @Override
        public String type() {
            return TYPE_ENCHANT_CURSE;
        }

        @Override
        public String describe() {
            return TYPE_ENCHANT_CURSE + " " + group + " l" + minLevel + ".." + maxLevel + " chance "
                    + BigDecimal.valueOf(chance).stripTrailingZeros().toPlainString();
        }
    }

    /** Writes a fixed enchantment id to level map; ids are sorted so equality ignores map order. */
    record SetEnchantments(Map<String, Integer> enchantments) implements LootModifier {
        public SetEnchantments {
            Objects.requireNonNull(enchantments, "enchantments");
            if (enchantments.isEmpty()) {
                throw new IllegalArgumentException("set_enchantments must declare at least one enchantment");
            }
            if (enchantments.size() > MAX_ENCHANTMENTS) {
                throw new IllegalArgumentException("set_enchantments declares " + enchantments.size()
                        + " enchantments; limit is " + MAX_ENCHANTMENTS);
            }
            TreeMap<String, Integer> sorted = new TreeMap<>();
            for (Map.Entry<String, Integer> member : enchantments.entrySet()) {
                String id = member.getKey();
                Integer level = member.getValue();
                if (!isNamespacedId(id)) {
                    throw new IllegalArgumentException("enchantment id must be lowercase namespace:path, got " + id);
                }
                if (level == null || level < MIN_LEVEL || level > MAX_LEVEL) {
                    throw new IllegalArgumentException("enchantment " + id + " level " + level
                            + " outside [" + MIN_LEVEL + ", " + MAX_LEVEL + "]");
                }
                sorted.put(id, level);
            }
            enchantments = Collections.unmodifiableMap(sorted);
        }

        @Override
        public String type() {
            return TYPE_SET_ENCHANTMENTS;
        }

        @Override
        public String describe() {
            StringBuilder text = new StringBuilder(TYPE_SET_ENCHANTMENTS).append(' ');
            int index = 0;
            for (Map.Entry<String, Integer> member : enchantments.entrySet()) {
                if (index++ > 0) text.append(',');
                text.append(member.getKey()).append('=').append(member.getValue());
            }
            return text.toString();
        }
    }

    /** Sets the damage component to a uniformly drawn fraction of the item's maximum durability. */
    record SetDamage(double min, double max) implements LootModifier {
        public SetDamage {
            checkFraction(min, "min");
            checkFraction(max, "max");
            if (min > max) {
                throw new IllegalArgumentException("min damage " + min + " exceeds max damage " + max);
            }
        }

        private static void checkFraction(double value, String name) {
            if (Double.isNaN(value) || value < 0.0d || value > 1.0d) {
                throw new IllegalArgumentException("damage " + name + " " + value + " outside [0.0, 1.0]");
            }
        }

        @Override
        public String type() {
            return TYPE_SET_DAMAGE;
        }

        @Override
        public String describe() {
            return TYPE_SET_DAMAGE + " " + min + ".." + max;
        }
    }

    /** Sets presentation components; v1 supports {@code lore} lines only. */
    record SetComponents(List<String> lore) implements LootModifier {
        public SetComponents {
            Objects.requireNonNull(lore, "lore");
            if (lore.isEmpty()) {
                throw new IllegalArgumentException("set_components must declare at least one lore line");
            }
            if (lore.size() > MAX_LORE_LINES) {
                throw new IllegalArgumentException("lore declares " + lore.size() + " lines; limit is "
                        + MAX_LORE_LINES);
            }
            List<String> copy = new ArrayList<>(lore.size());
            for (int index = 0; index < lore.size(); index++) {
                String line = lore.get(index);
                if (line == null) throw new NullPointerException("lore[" + index + "]");
                if (line.length() > MAX_LORE_LINE_LENGTH) {
                    throw new IllegalArgumentException("lore[" + index + "] is " + line.length()
                            + " characters; limit is " + MAX_LORE_LINE_LENGTH);
                }
                copy.add(line);
            }
            lore = List.copyOf(copy);
        }

        @Override
        public String type() {
            return TYPE_SET_COMPONENTS;
        }

        @Override
        public String describe() {
            return TYPE_SET_COMPONENTS + " lore[" + lore.size() + "]";
        }
    }
}