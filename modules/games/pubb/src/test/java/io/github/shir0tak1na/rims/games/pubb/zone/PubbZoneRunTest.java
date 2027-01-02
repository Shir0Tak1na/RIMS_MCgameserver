package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the ring timeline: prepare, shrink, tier by tier, ending in the deathmatch.
 */
class PubbZoneRunTest {
    private static PubbZoneRun run() {
        return PubbZoneRun.start(0, 0, 42L);
    }

    @Test
    void itStartsInPrepareOnTheOpeningRing() {
        PubbZoneRun run = run();

        assertEquals(PubbZoneRun.Phase.PREPARE, run.phase());
        assertEquals(1, run.tier());
        assertEquals(PubbZonePlan.INITIAL_SIZE_MILLI, run.ring().sizeMilli());
        assertEquals(PubbZoneRun.PREPARE_TICKS, run.ticksLeft());
        assertFalse(run.finished());
    }

    @Test
    void thePreparePhaseEndsIntoTheShrink() {
        PubbZoneRun run = run();
        for (int tick = 0; tick < PubbZoneRun.PREPARE_TICKS; tick++) {
            run.tick();
        }
        assertEquals(PubbZoneRun.Phase.SHRINK, run.phase());
        assertEquals(PubbZonePlan.INITIAL_SIZE_MILLI, run.ring().sizeMilli(), "the shrink starts at the old ring");
        assertEquals(PubbZonePlan.shrinkTicks(1), run.ticksLeft());
    }

    @Test
    void theShrinkReachesTheTierTargetAndMovesOn() {
        PubbZoneRun run = run();
        for (int tick = 0; tick < PubbZoneRun.PREPARE_TICKS + PubbZonePlan.shrinkTicks(1); tick++) {
            run.tick();
        }

        assertEquals(203_000, run.ring().sizeMilli(), "tier 1 ends on 203 blocks");
        assertEquals(2, run.tier());
        assertEquals(PubbZoneRun.Phase.PREPARE, run.phase());
    }

    @Test
    void theRunEndsAfterTheDeathmatch() {
        PubbZoneRun run = run();
        int guard = 0;
        int previous = Integer.MAX_VALUE;
        while (!run.finished() && guard++ < 40_000) {
            assertTrue(run.ring().sizeMilli() <= previous, "the ring never grows");
            previous = run.ring().sizeMilli();
            run.tick();
        }

        assertTrue(run.finished());
        assertEquals(0, run.ring().sizeMilli(), "the deathmatch closes to zero");
        assertEquals(PubbZonePlan.DEATHMATCH_TIER, run.tier());
        int ticks = run.ticksLeft();
        run.tick();
        assertEquals(ticks, run.ticksLeft(), "a finished run ignores ticks");
    }

    @Test
    void theSameSeedYieldsTheSameSequence() {
        PubbZoneRun first = PubbZoneRun.start(10, -10, 7L);
        PubbZoneRun second = PubbZoneRun.start(10, -10, 7L);

        for (int tick = 0; tick < 3000; tick++) {
            first.tick();
            second.tick();
            assertEquals(first.ring(), second.ring());
            assertEquals(first.tier(), second.tier());
            assertEquals(first.phase(), second.phase());
        }
    }
}
