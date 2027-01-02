package io.github.shir0tak1na.rims.games.pubb.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Locks the transcribed container recipes and the deterministic fill: counts, category weights, the
 * per-item tier roll and the metal table.
 */
class PubbLootDistributorTest {
    @Test
    void theRecipesMatchTheLegacyTables() {
        PubbLootRecipes.Recipe rare = PubbLootRecipes.rare();
        PubbLootRecipes.Recipe epic = PubbLootRecipes.epic();
        PubbLootRecipes.Recipe legendary = PubbLootRecipes.legendary();

        assertEquals(14, rare.rolls());
        assertEquals(16, epic.rolls());
        assertEquals(18, legendary.rolls());
        assertEquals(100, rare.totalWeight());
        assertEquals(100, epic.totalWeight());
        assertEquals(100, legendary.totalWeight());

        // ammo is folded into material by the v2 conversion: 7+12, 10+7, 20+5.
        assertEquals(19, rare.mergedWeights().get("material"));
        assertEquals(17, epic.mergedWeights().get("material"));
        assertEquals(25, legendary.mergedWeights().get("material"));
        assertEquals(8, rare.mergedWeights().size());
        assertEquals(100, rare.mergedWeights().values().stream().mapToInt(Integer::intValue).sum());

        assertEquals(4, rare.guaranteedMetals().size());
        assertEquals(Set.of("minecraft:copper_ingot", "minecraft:iron_ingot", "minecraft:gold_ingot",
                "minecraft:diamond"),
                Set.copyOf(rare.guaranteedMetals().stream().map(PubbLootRecipes.Metal::itemId).toList()));

        PubbLootRecipes.Recipe carepackage = PubbLootRecipes.carepackage();
        assertEquals(0, carepackage.rolls());
        assertEquals(3, carepackage.fixedPools().size());
        assertTrue(carepackage.guaranteedMetals().isEmpty());
    }

    /** The legacy category roll is a weighted pick over the merged weights. */
    @Test
    void theCategoryRollFollowsTheMergedWeights() {
        PubbLootRecipes.Recipe rare = PubbLootRecipes.rare();
        Map<String, Integer> counts = new java.util.HashMap<>();
        int rolls = 20000;
        for (int index = 0; index < rolls; index++) {
            PubbLootDistributor.Fill fill = PubbLootDistributor.fill(rare,
                    PubbLootRecipes.Tier.RARE, index);
            for (PubbLootDistributor.PoolDraw draw : fill.rolls()) {
                String category = draw.poolId().substring(draw.poolId().lastIndexOf('/') + 1);
                counts.merge(category, 1, Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> entry : rare.mergedWeights().entrySet()) {
            double expected = rolls * 14.0D * entry.getValue() / 100.0D;
            int observed = counts.getOrDefault(entry.getKey(), 0);
            double tolerance = Math.max(10.0D, expected * 0.15D);
            assertTrue(Math.abs(observed - expected) <= tolerance,
                    entry.getKey() + ": expected " + expected + " +/- " + tolerance + ", got " + observed);
        }
    }

    /** The start tier follows the 60/90 config. */
    @Test
    void theStartTierFollowsTheConfigSplit() {
        Map<PubbLootRecipes.Tier, Integer> counts = new EnumMap<>(PubbLootRecipes.Tier.class);
        int samples = 30000;
        for (int index = 0; index < samples; index++) {
            counts.merge(PubbLootDistributor.startTier(index, 60, 90), 1, Integer::sum);
        }
        assertTrue(Math.abs(counts.get(PubbLootRecipes.Tier.RARE) - samples * 0.60D) < samples * 0.02D,
                counts.toString());
        assertTrue(Math.abs(counts.get(PubbLootRecipes.Tier.EPIC) - samples * 0.30D) < samples * 0.02D,
                counts.toString());
        assertTrue(Math.abs(counts.get(PubbLootRecipes.Tier.LEGENDARY) - samples * 0.10D) < samples * 0.02D,
                counts.toString());
        assertThrows(IllegalArgumentException.class, () -> PubbLootDistributor.startTier(1L, 90, 60));
        assertThrows(IllegalArgumentException.class, () -> PubbLootDistributor.startTier(1L, -1, 90));
    }

    /** One container: the guaranteed metal plus one draw per roll, and the same seed fills the same way. */
    @Test
    void aFillIsDeterministicAndCounted() {
        PubbLootDistributor.Fill first = PubbLootDistributor.fill(PubbLootRecipes.rare(),
                PubbLootRecipes.Tier.RARE, 42L);
        PubbLootDistributor.Fill second = PubbLootDistributor.fill(PubbLootRecipes.rare(),
                PubbLootRecipes.Tier.RARE, 42L);

        assertEquals(first, second);
        assertEquals(1, first.guaranteed().size());
        assertEquals(14, first.rolls().size());
        assertEquals(15, first.totalDraws());
        assertTrue(first.fitsContainer());

        PubbLootDistributor.Fill legendary = PubbLootDistributor.fill(PubbLootRecipes.legendary(),
                PubbLootRecipes.Tier.LEGENDARY, 7L);
        assertEquals(19, legendary.totalDraws());
        assertTrue(legendary.fitsContainer());

        PubbLootDistributor.Fill carepackage = PubbLootDistributor.fill(PubbLootRecipes.carepackage(),
                PubbLootRecipes.Tier.LEGENDARY, 7L);
        assertEquals(0, carepackage.guaranteed().size());
        assertEquals(3, carepackage.rolls().size());
        assertEquals("rims:pubb/carepackage/artifact", carepackage.rolls().get(0).poolId());
    }

    /** Every guaranteed item stays inside its declared count range. */
    @Test
    void theGuaranteedMetalStaysInRange() {
        for (long seed = 0L; seed < 200L; seed++) {
            PubbLootDistributor.Fill fill = PubbLootDistributor.fill(PubbLootRecipes.rare(),
                    PubbLootRecipes.Tier.RARE, seed);
            PubbLootDistributor.ItemDraw draw = fill.guaranteed().get(0);
            PubbLootRecipes.Metal metal = PubbLootRecipes.rare().guaranteedMetals().stream()
                    .filter(candidate -> candidate.itemId().equals(draw.itemId())).findFirst().orElseThrow();
            assertTrue(draw.count() >= metal.minCount() && draw.count() <= metal.maxCount(),
                    draw.itemId() + " x" + draw.count());
        }
    }

    /** The per-item tier roll: rare 90/9/1, epic 90/10, legendary flat. */
    @Test
    void theItemTierFollowsTheLegacyWeights() {
        assertEquals(PubbLootRecipes.Tier.RARE, PubbLootRecipes.itemTier(PubbLootRecipes.Tier.RARE, 0.0D));
        assertEquals(PubbLootRecipes.Tier.EPIC, PubbLootRecipes.itemTier(PubbLootRecipes.Tier.RARE, 0.95D));
        assertEquals(PubbLootRecipes.Tier.LEGENDARY, PubbLootRecipes.itemTier(PubbLootRecipes.Tier.RARE, 0.995D));
        assertEquals(PubbLootRecipes.Tier.EPIC, PubbLootRecipes.itemTier(PubbLootRecipes.Tier.EPIC, 0.5D));
        assertEquals(PubbLootRecipes.Tier.LEGENDARY, PubbLootRecipes.itemTier(PubbLootRecipes.Tier.EPIC, 0.95D));
        assertEquals(PubbLootRecipes.Tier.LEGENDARY,
                PubbLootRecipes.itemTier(PubbLootRecipes.Tier.LEGENDARY, 0.0D));

        // The distribution, not only the boundaries: a rare start yields ~90% rare items.
        int rare = 0;
        int samples = 10000;
        for (int index = 0; index < samples; index++) {
            if (PubbLootRecipes.itemTier(PubbLootRecipes.Tier.RARE, index / (double) samples)
                    == PubbLootRecipes.Tier.RARE) {
                rare++;
            }
        }
        assertTrue(Math.abs(rare - samples * 0.90D) < samples * 0.02D, "rare share " + rare);
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class,
                () -> PubbLootDistributor.fill(null, PubbLootRecipes.Tier.RARE, 0L));
        assertThrows(NullPointerException.class,
                () -> PubbLootDistributor.fill(PubbLootRecipes.rare(), null, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> new PubbLootRecipes.Metal("minecraft:iron_ingot", 5, 2, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new PubbLootDistributor.ItemDraw("minecraft:iron_ingot", 0));
        assertThrows(IllegalArgumentException.class, () -> new PubbLootDistributor.PoolDraw(" "));
        assertFalse(PubbLootDistributor.fillFor(1L, 60, 90).rolls().isEmpty());
    }
}
