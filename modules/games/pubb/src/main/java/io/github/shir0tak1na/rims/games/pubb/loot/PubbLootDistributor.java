package io.github.shir0tak1na.rims.games.pubb.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/**
 * Decides what one loot container holds, deterministically from a seed.
 *
 * <h2>What it does</h2>
 * <p>One container = the guaranteed metal of its tier (picked by the legacy weights, count uniform in
 * its range) plus {@code N} category rolls. Each roll picks a category with the container's category
 * weights and then rolls its own tier (90/9/1 for rare, 90/10 for epic, always legendary for
 * legendary), exactly like {@code roll/<tier>/<category>.json} did.</p>
 *
 * <h2>What it does not do</h2>
 * <p>It never touches a world and never draws the item itself: the result is a list of pool ids
 * ({@code rims:pubb/<tier>/<category>}) and item/count pairs, which the Minecraft side feeds into
 * {@code LootCatalog} and the container inventory. That keeps the probability model unit-testable and
 * leaves the item instantiation to one adapter.</p>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbLootDistributor {
    /** Slots of a shulker box; a fill that needs more has to spill, which is a later decision. */
    public static final int CONTAINER_SLOTS = 27;

    /** One guaranteed item with its count. */
    public record ItemDraw(String itemId, int count) {
        public ItemDraw {
            Objects.requireNonNull(itemId, "itemId");
            if (count < 1) {
                throw new IllegalArgumentException("count must be positive: " + count);
            }
        }
    }

    /** One roll against a v2 category pool. */
    public record PoolDraw(String poolId) {
        public PoolDraw {
            Objects.requireNonNull(poolId, "poolId");
            if (poolId.isBlank()) {
                throw new IllegalArgumentException("pool id must not be blank");
            }
        }
    }

    /**
     * What one container holds.
     *
     * @param recipe the recipe that produced it
     * @param startTier the container's start tier
     * @param guaranteed guaranteed items, empty for the care package
     * @param rolls category rolls plus the fixed care-package pools, in draw order
     */
    public record Fill(PubbLootRecipes.Recipe recipe, PubbLootRecipes.Tier startTier,
            List<ItemDraw> guaranteed, List<PoolDraw> rolls) {
        public Fill {
            Objects.requireNonNull(recipe, "recipe");
            Objects.requireNonNull(startTier, "startTier");
            guaranteed = List.copyOf(guaranteed);
            rolls = List.copyOf(rolls);
        }

        /** How many draws the container needs; one per slot. */
        public int totalDraws() {
            return guaranteed.size() + rolls.size();
        }

        /** Whether every draw fits in one container. */
        public boolean fitsContainer() {
            return totalDraws() <= CONTAINER_SLOTS;
        }
    }

    private PubbLootDistributor() {
    }

    /**
     * The start tier of one container read from the legacy 60/90 config.
     *
     * @param seed the container seed
     * @param tier1Percent cumulative Rare percentage (60 by default)
     * @param tier2Percent cumulative Rare+Epic percentage (90 by default)
     * @return the start tier
     * @throws IllegalArgumentException when the percentages are out of order or range
     */
    public static PubbLootRecipes.Tier startTier(long seed, int tier1Percent, int tier2Percent) {
        if (tier1Percent < 0 || tier2Percent < tier1Percent || tier2Percent > 100) {
            throw new IllegalArgumentException("bad tier split: " + tier1Percent + "/" + tier2Percent);
        }
        int roll = new Random(seed).nextInt(100) + 1;
        if (roll <= tier1Percent) {
            return PubbLootRecipes.Tier.RARE;
        }
        return roll <= tier2Percent ? PubbLootRecipes.Tier.EPIC : PubbLootRecipes.Tier.LEGENDARY;
    }

    /**
     * Fills one container from a recipe, deterministically.
     *
     * @param recipe the container recipe
     * @param startTier the container's start tier
     * @param seed the container seed; the same recipe and seed always yield the same fill
     * @return the fill, never {@code null}
     * @throws NullPointerException when an argument is {@code null}
     */
    public static Fill fill(PubbLootRecipes.Recipe recipe, PubbLootRecipes.Tier startTier, long seed) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(startTier, "startTier");
        Random random = new Random(seed ^ 0x5DEECE66DL);
        List<ItemDraw> guaranteed = new ArrayList<>();
        if (!recipe.guaranteedMetals().isEmpty()) {
            PubbLootRecipes.Metal metal = pickMetal(recipe.guaranteedMetals(), random);
            int count = metal.minCount() + random.nextInt(metal.countRange());
            guaranteed.add(new ItemDraw(metal.itemId(), count));
        }
        List<PoolDraw> rolls = new ArrayList<>();
        int totalWeight = recipe.totalWeight();
        for (int index = 0; index < recipe.rolls(); index++) {
            int categoryRoll = random.nextInt(totalWeight) + 1;
            String category = recipe.categoryFor(categoryRoll).orElseThrow(() ->
                    new IllegalStateException("category roll " + categoryRoll + " fell through " + recipe.id()));
            PubbLootRecipes.Tier tier = PubbLootRecipes.itemTier(startTier, random.nextDouble());
            rolls.add(new PoolDraw("rims:pubb/" + tier.name().toLowerCase(Locale.ROOT) + "/" + category));
        }
        for (String fixed : recipe.fixedPools()) {
            rolls.add(new PoolDraw("rims:pubb/" + fixed));
        }
        return new Fill(recipe, startTier, guaranteed, rolls);
    }

    /** One guaranteed metal by the legacy per-entry weights. */
    private static PubbLootRecipes.Metal pickMetal(List<PubbLootRecipes.Metal> metals, Random random) {
        int total = 0;
        for (PubbLootRecipes.Metal metal : metals) {
            total += metal.entryWeight();
        }
        int roll = random.nextInt(total) + 1;
        for (PubbLootRecipes.Metal metal : metals) {
            roll -= metal.entryWeight();
            if (roll <= 0) {
                return metal;
            }
        }
        throw new IllegalStateException("the metal pick fell through: total=" + total);
    }

    /**
     * One whole container from a seed: the start tier and the fill from the same seed.
     *
     * @param seed the container seed
     * @param tier1Percent cumulative Rare percentage
     * @param tier2Percent cumulative Rare+Epic percentage
     * @return the fill
     */
    public static Fill fillFor(long seed, int tier1Percent, int tier2Percent) {
        PubbLootRecipes.Tier tier = startTier(seed, tier1Percent, tier2Percent);
        return fill(PubbLootRecipes.of(tier), tier, seed);
    }
}
