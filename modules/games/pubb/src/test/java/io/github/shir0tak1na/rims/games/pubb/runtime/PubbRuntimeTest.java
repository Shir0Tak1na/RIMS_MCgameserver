package io.github.shir0tak1na.rims.games.pubb.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Locks the S2-B lifecycle: one runtime per server run, a closed runtime is inert, and two runs never
 * see each other's projectile records.
 */
class PubbRuntimeTest {
    private static final UUID ARROW = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    @Test
    void startCreatesAnOpenEmptyRuntime() {
        PubbRuntime runtime = PubbRuntime.start();

        assertFalse(runtime.closed());
        assertEquals(0, runtime.projectiles().size());
        assertTrue(runtime.toString().contains("closed=false"), runtime.toString());

        runtime.close();
    }

    /** The tracker is cleared before the flag, so nothing survives a stopped server. */
    @Test
    void closeDropsTheShotsAndIsIdempotent() {
        PubbRuntime runtime = PubbRuntime.start();
        runtime.projectiles().fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 0L);
        assertEquals(1, runtime.projectiles().size());

        runtime.close();

        assertTrue(runtime.closed());
        assertTrue(runtime.toString().contains("shots=0"), runtime.toString());
        runtime.close();
        assertTrue(runtime.closed(), "a second close is a no-op, not an error");
    }

    /** Using a closed runtime is a programming error, not an empty answer. */
    @Test
    void aClosedRuntimeRefusesToHandOutState() {
        PubbRuntime runtime = PubbRuntime.start();
        runtime.close();

        assertThrows(IllegalStateException.class, runtime::projectiles);
    }

    /** A reloaded server gets a new runtime: the previous run's shots cannot bleed into it. */
    @Test
    void twoRunsDoNotShareShots() {
        PubbRuntime first = PubbRuntime.start();
        first.projectiles().fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 10L);
        first.close();

        PubbRuntime second = PubbRuntime.start();

        assertNotSame(first, second);
        assertEquals(0, second.projectiles().size());
        assertTrue(second.projectiles().toolOf(ARROW, 10L).isEmpty());

        second.close();
    }
}
