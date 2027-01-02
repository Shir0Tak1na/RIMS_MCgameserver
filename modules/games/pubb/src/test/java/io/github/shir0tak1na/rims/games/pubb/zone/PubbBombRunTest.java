package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the bombardment state machine: the ring-size gate, the delay, the warning and the active phase.
 */
class PubbBombRunTest {
    @Test
    void aSmallRingNeverGetsABombardment() {
        PubbBombRun bomb = PubbBombRun.start(1L);

        assertFalse(bomb.plan(PubbBombRun.MIN_RING_BLOCKS, 900, 0, 0));
        assertEquals(PubbBombRun.State.IDLE, bomb.state());
        assertTrue(bomb.pollDrop().isEmpty());
    }

    @Test
    void theDelayIsBoundedAndThenTheWarningStarts() {
        PubbBombRun bomb = PubbBombRun.start(7L);

        assertTrue(bomb.plan(203, 900, 0, 0));
        assertEquals(PubbBombRun.State.PLANNING, bomb.state());
        boolean warned = false;
        for (int tick = 0; tick < 500 && !warned; tick++) {
            warned = bomb.tick() == PubbBombRun.State.WARNING;
        }
        assertTrue(warned, "the planning phase must end in a warning");
        assertEquals(PubbBombRun.WARNING_TICKS, bomb.countdown());
    }

    @Test
    void theActivePhaseDropsAndEnds() {
        PubbBombRun bomb = PubbBombRun.start(11L);
        bomb.plan(203, 900, 5, -5);

        int guard = 0;
        while (bomb.state() != PubbBombRun.State.ACTIVE && guard++ < 4000) {
            bomb.tick();
        }
        assertEquals(PubbBombRun.State.ACTIVE, bomb.state());

        int drops = 0;
        while (bomb.state() == PubbBombRun.State.ACTIVE && guard++ < 4000) {
            bomb.tick();
            if (bomb.pollDrop().isPresent()) {
                drops++;
            }
        }
        assertEquals(PubbBombRun.State.IDLE, bomb.state(), "the active phase ends by itself");
        assertTrue(drops > 30, "more than thirty drops expected, got " + drops);
    }

    @Test
    void theDropsStayInsideTheBox() {
        PubbBombRun bomb = PubbBombRun.start(3L);
        bomb.plan(203, 900, 40, -40);
        int guard = 0;
        while (bomb.state() != PubbBombRun.State.ACTIVE && guard++ < 4000) {
            bomb.tick();
        }
        while (bomb.state() == PubbBombRun.State.ACTIVE && guard++ < 4000) {
            bomb.tick();
            bomb.pollDrop().ifPresent(drop -> {
                assertTrue(Math.abs(drop.x() - 40) <= PubbBombRun.SPREAD_BLOCKS, drop.toString());
                assertTrue(Math.abs(drop.z() + 40) <= PubbBombRun.SPREAD_BLOCKS, drop.toString());
            });
        }
    }
}
