package io.github.shir0tak1na.rims.games.pubb.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Locks the pure map plan: the legacy grid geometry, the legacy weighted pick, and the new promise
 * that one seed means one plan.
 */
class PubbMapPlanTest {
    private static PubbMapPlan plan(long seed) {
        return PubbMapPlan.generate(seed, PubbMapModules.legacy(), false);
    }

    /** The legacy grid: 5x5 cells of 48 blocks, minimum corner -120, maximum 119. */
    @Test
    void theGridCoversTheWholeMap() {
        assertEquals(240, PubbMapPlan.SIZE);
        assertEquals(-120, PubbMapPlan.MIN);
        assertEquals(119, PubbMapPlan.MAX);
        assertEquals(PubbMapPlan.SIZE - 1, PubbMapPlan.MAX - PubbMapPlan.MIN);
        assertEquals(0, PubbMapPlan.SLOTS % PubbMapPlan.GRID);

        assertEquals(-120, PubbMapPlan.xFor(0));
        assertEquals(-120, PubbMapPlan.zFor(0));
        assertEquals(72, PubbMapPlan.xFor(4));
        assertEquals(-120, PubbMapPlan.zFor(4));
        assertEquals(-120, PubbMapPlan.xFor(20));
        assertEquals(72, PubbMapPlan.zFor(20));
        assertEquals(72, PubbMapPlan.xFor(24));
        assertEquals(72, PubbMapPlan.zFor(24));
        // Every cell is 48 wide, and the last one ends exactly on MAX.
        assertEquals(PubbMapPlan.MAX, PubbMapPlan.xFor(24) + PubbMapPlan.CELL - 1);
        assertEquals(PubbMapPlan.MAX, PubbMapPlan.zFor(24) + PubbMapPlan.CELL - 1);
    }

    @Test
    void aPlanHasOneSlotPerCellInBuildOrder() {
        PubbMapPlan plan = plan(42L);

        assertEquals(25, plan.slots().size());
        for (int index = 0; index < plan.slots().size(); index++) {
            PubbMapPlan.Slot slot = plan.slots().get(index);
            assertEquals(index, slot.index());
            assertEquals(PubbMapPlan.xFor(index), slot.x());
            assertEquals(PubbMapPlan.zFor(index), slot.z());
            assertTrue(slot.x() >= PubbMapPlan.MIN && slot.x() <= PubbMapPlan.MAX);
            assertTrue(slot.z() >= PubbMapPlan.MIN && slot.z() <= PubbMapPlan.MAX);
        }
        assertEquals(2477, plan.totalWeight());
    }

    /** The new requirement: the same seed always produces the same plan, down to the rotation. */
    @Test
    void theSameSeedProducesTheSamePlan() {
        for (long seed : new long[] {0L, 1L, 42L, -7L, Long.MAX_VALUE}) {
            PubbMapPlan first = plan(seed);
            PubbMapPlan second = plan(seed);

            assertEquals(first.slots(), second.slots(), "seed " + seed);
            assertEquals(first.describe(), second.describe());
            assertEquals(seed, second.seed());
        }
    }

    @Test
    void differentSeedsProduceDifferentPlans() {
        Set<List<String>> templates = new HashSet<>();
        for (long seed = 0L; seed < 20L; seed++) {
            List<String> ids = plan(seed).slots().stream().map(PubbMapPlan.Slot::moduleId).toList();
            templates.add(ids);
        }
        assertTrue(templates.size() > 15, "20 seeds produced only " + templates.size() + " distinct plans");
        assertNotEquals(plan(1L).slots(), plan(2L).slots());
    }

    /** The legacy probability is preserved: each module owns w / total of the draws. */
    @Test
    void theDrawFrequencyFollowsTheRegistryWeights() {
        List<PubbMapModules.Module> modules = PubbMapModules.legacy();
        int total = PubbMapModules.totalWeight(modules);
        Map<String, Integer> counts = new HashMap<>();
        int slots = 0;
        for (long seed = 0L; seed < 800L; seed++) {
            for (PubbMapPlan.Slot slot : plan(seed).slots()) {
                counts.merge(slot.moduleId(), 1, Integer::sum);
                slots++;
            }
        }
        assertEquals(800 * 25, slots);
        for (PubbMapModules.Module module : modules) {
            double expected = slots * (double) module.weight() / total;
            int observed = counts.getOrDefault(module.id(), 0);
            double tolerance = Math.max(3.0D, expected * 0.35D);
            assertTrue(Math.abs(observed - expected) <= tolerance,
                    module.id() + ": expected " + expected + " +/- " + tolerance + ", got " + observed);
        }
    }

    /** The legacy default is no rotation; random rotation is opt-in. */
    @Test
    void rotationIsNoneByDefaultAndDrawnWhenAsked() {
        for (PubbMapPlan.Slot slot : plan(7L).slots()) {
            assertEquals(PubbMapPlan.Rotation.NONE, slot.rotation());
        }

        Set<PubbMapPlan.Rotation> seen = new HashSet<>();
        for (long seed = 0L; seed < 200L; seed++) {
            PubbMapPlan rotated = PubbMapPlan.generate(seed, PubbMapModules.legacy(), true);
            for (PubbMapPlan.Slot slot : rotated.slots()) {
                seen.add(slot.rotation());
            }
        }
        assertEquals(4, seen.size(), "all four rotations must occur: " + seen);
        assertEquals("none", PubbMapPlan.Rotation.NONE.legacyName());
        assertEquals("clockwise_90", PubbMapPlan.Rotation.CLOCKWISE_90.legacyName());
        assertEquals("180", PubbMapPlan.Rotation.HALF_180.legacyName());
        assertEquals("counterclockwise_90", PubbMapPlan.Rotation.COUNTERCLOCKWISE_90.legacyName());
    }

    /** The transcribed registry: 31 modules, total 2477, endfield the only pit module. */
    @Test
    void theLegacyRegistryIsTranscribedFaithfully() {
        List<PubbMapModules.Module> modules = PubbMapModules.legacy();

        assertEquals(31, modules.size());
        assertEquals(2477, PubbMapModules.totalWeight(modules));
        Set<String> ids = new HashSet<>();
        for (PubbMapModules.Module module : modules) {
            assertTrue(ids.add(module.id()), "duplicate module id " + module.id());
        }
        PubbMapModules.Module endfield = modules.stream()
                .filter(module -> module.id().equals("endfield")).findFirst().orElseThrow();
        assertTrue(endfield.pit(), "endfield is the module with the underground carve");
        assertEquals("pubb:mapgen/indoor/endfield", endfield.indoorFunction());
        assertEquals(8, modules.stream().filter(module -> module.indoorFunction() != null).count());
        assertEquals(1, modules.stream().filter(PubbMapModules.Module::pit).count());
        assertThrows(NullPointerException.class, () -> PubbMapPlan.generate(1L, null, false));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PubbMapPlan.generate(1L, List.of(), false));
        assertThrows(IllegalArgumentException.class, () -> PubbMapPlan.xFor(25));
        assertThrows(IllegalArgumentException.class, () -> PubbMapPlan.xFor(-1));
        assertThrows(IllegalArgumentException.class, () -> PubbMapPlan.zFor(99));
        assertThrows(IllegalArgumentException.class,
                () -> new PubbMapModules.Module("bad", "pubb:bad", 100, 0, null, false));
        assertThrows(IllegalArgumentException.class,
                () -> new PubbMapModules.Module("", "pubb:bad", 100, 1, null, false));
        assertThrows(IllegalArgumentException.class,
                () -> new PubbMapPlan.Slot(0, "a", "b", 500, 100, 0, PubbMapPlan.Rotation.NONE, null, false));
        assertFalse(plan(3L).slots().isEmpty());
    }
}
