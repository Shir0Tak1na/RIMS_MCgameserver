package io.github.shir0tak1na.rims.games.pubb.loot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The container recipes of the legacy loot system, transcribed once.
 *
 * <h2>Why the recipes are data and not derived from the v2 pools</h2>
 * <p>Loot v2 holds the per-tier category pools (weights of items inside one category), but a container
 * is more than a category draw: it is "one guaranteed metal plus N rolls, each roll choosing a category
 * by weight, each item then choosing its own tier". The conversion from the legacy offers kept the
 * category weights inside a pool but lost the roll count, the guaranteed metal and the category
 * weights of the container itself - so these recipes are transcribed from
 * {@code main:data/pubb/loot_table/tier/*.json} and {@code main:data/pubb/loot_table/offer/<tier>/metal.json}
 * and pinned by a unit test instead of being inferred.</p>
 *
 * <h2>Ammo</h2>
 * <p>The legacy has nine categories including {@code ammo}; the v2 conversion merges ammo into
 * {@code material}. The recipes keep the legacy numbers verbatim and expose
 * {@link Recipe#mergedWeights()} with the merge folded in, so the distributor draws from the pools that
 * actually exist without changing the distribution.</p>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbLootRecipes {
    /** The three ground tiers; the care package is a separate recipe without category rolls. */
    public enum Tier {
        RARE, EPIC, LEGENDARY
    }

    /**
     * One guaranteed metal entry: an item plus the uniform count range and the per-count weight.
     *
     * <p>The legacy table lists one entry per count, all with the same weight, so the item's share is
     * {@code weight * (maxCount - minCount + 1)} and the count is uniform in its range.</p>
     */
    public record Metal(String itemId, int minCount, int maxCount, int weight) {
        public Metal {
            Objects.requireNonNull(itemId, "itemId");
            if (minCount < 1 || maxCount < minCount) {
                throw new IllegalArgumentException("bad count range for " + itemId + ": " + minCount + ".." + maxCount);
            }
            if (weight <= 0) {
                throw new IllegalArgumentException("metal " + itemId + " has a non-positive weight: " + weight);
            }
        }

        /** How many count values this entry covers. */
        public int countRange() {
            return maxCount - minCount + 1;
        }

        /** The share of this item among the guaranteed metals: {@code weight * countRange}. */
        public int entryWeight() {
            return weight * countRange();
        }
    }

    /**
     * One container recipe.
     *
     * @param id stable id, {@code rare|epic|legendary|carepackage}
     * @param rolls how many category rolls the container makes, {@code 0} for the care package
     * @param categoryWeights legacy category weights (nine categories, ammo included)
     * @param guaranteedMetals the guaranteed metal table, empty for the care package
     * @param fixedPools pools drawn once each, in order; used by the care package
     */
    public record Recipe(String id, int rolls, Map<String, Integer> categoryWeights,
            List<Metal> guaranteedMetals, List<String> fixedPools) {
        public Recipe {
            Objects.requireNonNull(id, "id");
            if (rolls < 0) {
                throw new IllegalArgumentException("rolls must not be negative: " + rolls);
            }
            categoryWeights = Map.copyOf(categoryWeights);
            guaranteedMetals = List.copyOf(guaranteedMetals);
            fixedPools = List.copyOf(fixedPools);
            if (rolls > 0 && categoryWeights.isEmpty()) {
                throw new IllegalArgumentException("recipe " + id + " rolls without category weights");
            }
        }

        /** Summed category weight of one roll. */
        public int totalWeight() {
            int total = 0;
            for (int weight : categoryWeights.values()) {
                total += weight;
            }
            return total;
        }

        /**
         * The weights after the v2 merge: {@code ammo} is folded into {@code material}.
         *
         * @return the eight v2 categories and their weights, in a stable order
         */
        public Map<String, Integer> mergedWeights() {
            Map<String, Integer> merged = new LinkedHashMap<>();
            for (String category : List.of("weapon", "armor", "tool", "tactic", "material", "block",
                    "food", "potion")) {
                merged.put(category, categoryWeights.getOrDefault(category, 0));
            }
            merged.merge("material", categoryWeights.getOrDefault("ammo", 0), Integer::sum);
            return Map.copyOf(merged);
        }

        /** The category a roll lands on, or empty when the roll is out of range. */
        public Optional<String> categoryFor(int roll) {
            int remaining = roll;
            for (Map.Entry<String, Integer> entry : mergedWeights().entrySet()) {
                remaining -= entry.getValue();
                if (remaining <= 0) {
                    return Optional.of(entry.getKey());
                }
            }
            return Optional.empty();
        }
    }

    private PubbLootRecipes() {
    }

    /** The rare container: one metal plus fourteen rolls, 6:3:1 tier split upstream. */
    public static Recipe rare() {
        return new Recipe("rare", 14,
                Map.of("weapon", 9, "armor", 10, "tool", 16, "tactic", 11, "material", 7,
                        "block", 12, "food", 15, "ammo", 12, "potion", 8),
                List.of(new Metal("minecraft:copper_ingot", 1, 8, 3),
                        new Metal("minecraft:iron_ingot", 1, 8, 3),
                        new Metal("minecraft:gold_ingot", 1, 8, 2),
                        new Metal("minecraft:diamond", 1, 4, 2)),
                List.of());
    }

    /** The epic container: one metal plus sixteen rolls. */
    public static Recipe epic() {
        return new Recipe("epic", 16,
                Map.of("weapon", 6, "armor", 13, "tool", 13, "tactic", 16, "material", 10,
                        "block", 10, "food", 9, "ammo", 7, "potion", 16),
                List.of(new Metal("minecraft:copper_ingot", 1, 12, 1666667),
                        new Metal("minecraft:iron_ingot", 1, 12, 2500000),
                        new Metal("minecraft:gold_ingot", 1, 12, 2500000),
                        new Metal("minecraft:diamond", 1, 6, 3333333)),
                List.of());
    }

    /** The legendary container: one metal plus eighteen rolls. */
    public static Recipe legendary() {
        return new Recipe("legendary", 18,
                Map.of("weapon", 6, "armor", 11, "tool", 9, "tactic", 16, "material", 20,
                        "block", 16, "food", 10, "ammo", 5, "potion", 7),
                List.of(new Metal("minecraft:copper_ingot", 1, 16, 1),
                        new Metal("minecraft:iron_ingot", 1, 16, 2),
                        new Metal("minecraft:gold_ingot", 1, 16, 2),
                        new Metal("minecraft:diamond", 1, 8, 6)),
                List.of());
    }

    /** The care package: three fixed pools, one draw each, no category rolls. */
    public static Recipe carepackage() {
        return new Recipe("carepackage", 0, Map.of(), List.of(),
                List.of("carepackage/artifact", "carepackage/supplies", "carepackage/metal"));
    }

    /** The three ground tiers, in ascending rarity. */
    public static List<Recipe> ground() {
        return List.of(rare(), epic(), legendary());
    }

    /** The recipe of one ground tier. */
    public static Recipe of(Tier tier) {
        return switch (tier) {
            case RARE -> rare();
            case EPIC -> epic();
            case LEGENDARY -> legendary();
        };
    }

    /**
     * The per-item tier roll of the legacy {@code roll/<tier>/<category>} tables.
     *
     * <p>A rare item rolls 90/9/1 (rare/epic/legendary), an epic item 90/10, a legendary item is
     * always legendary. The roll is per item, not per container.</p>
     *
     * @param start the container's start tier
     * @param roll a value in {@code [0, 1)}
     * @return the tier this item is drawn from
     */
    public static Tier itemTier(Tier start, double roll) {
        if (start == Tier.RARE) {
            if (roll < 0.90D) {
                return Tier.RARE;
            }
            return roll < 0.99D ? Tier.EPIC : Tier.LEGENDARY;
        }
        if (start == Tier.EPIC) {
            return roll < 0.90D ? Tier.EPIC : Tier.LEGENDARY;
        }
        return Tier.LEGENDARY;
    }
}
