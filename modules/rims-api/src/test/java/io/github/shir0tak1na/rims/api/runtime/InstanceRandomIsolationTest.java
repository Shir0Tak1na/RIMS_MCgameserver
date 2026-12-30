package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class InstanceRandomIsolationTest {
    private static long[] longSequence(long seed, int count) {
        InstanceRandom random = new InstanceRandom(seed);
        long[] values = new long[count];
        for (int i = 0; i < count; i++) {
            values[i] = random.nextLong();
        }
        return values;
    }

    @Test
    void sameExplicitSeedAlwaysProducesSameSequence() {
        assertArrayEquals(longSequence(42L, 32), longSequence(42L, 32));
        assertArrayEquals(longSequence(Long.MIN_VALUE, 32), longSequence(Long.MIN_VALUE, 32));
        assertArrayEquals(longSequence(Long.MAX_VALUE, 32), longSequence(Long.MAX_VALUE, 32));
        assertArrayEquals(longSequence(-1L, 32), longSequence(-1L, 32));
        assertArrayEquals(longSequence(0L, 32), longSequence(0L, 32));
        assertFalse(Arrays.equals(longSequence(42L, 32), longSequence(43L, 32)));
        assertFalse(Arrays.equals(longSequence(Long.MIN_VALUE, 32), longSequence(Long.MAX_VALUE, 32)));

        InstanceRandom a = new InstanceRandom(987654321L);
        InstanceRandom b = new InstanceRandom(987654321L);
        for (int i = 0; i < 100; i++) {
            int bound = 1 + i;
            assertEquals(a.nextInt(bound), b.nextInt(bound));
            assertEquals(a.nextLong(), b.nextLong());
        }
    }

    @Test
    void advancingOneInstanceDoesNotMoveAnotherInstancesSequence() {
        long seedA = 112233445566778899L;
        long seedB = -987654321012345678L;
        long[] expectedB = longSequence(seedB, 60);
        assertFalse(Arrays.equals(longSequence(seedA, 60), expectedB));

        InstanceRandom a = new InstanceRandom(seedA);
        InstanceRandom referenceA = new InstanceRandom(seedA);
        InstanceRandom b = new InstanceRandom(seedB);
        for (int i = 0; i < 40; i++) {
            // Draw from B between every A draw, including extra bounded A draws.
            assertEquals(expectedB[i], b.nextLong());
            assertEquals(referenceA.nextLong(), a.nextLong());
            assertEquals(referenceA.nextInt(1000), a.nextInt(1000));
        }
        for (int i = 0; i < 1000; i++) {
            a.nextInt(1000);
            a.nextLong();
        }
        // B's remaining standalone sequence is unaffected by all additional A work.
        for (int i = 40; i < 60; i++) {
            assertEquals(expectedB[i], b.nextLong());
        }
        assertEquals(longSequence(seedA, 1)[0], new InstanceRandom(seedA).nextLong());
    }

    @Test
    void nextIntIsBoundedAndRejectsNonPositiveBounds() {
        InstanceRandom random = new InstanceRandom(77L);
        for (int i = 0; i < 200; i++) {
            assertEquals(0, random.nextInt(1));
            for (int bound : new int[] {2, 3, 7, 1000, 65536, Integer.MAX_VALUE}) {
                int draw = random.nextInt(bound);
                assertTrue(draw >= 0 && draw < bound, "draw " + draw + " outside [0, " + bound + ")");
            }
        }
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(-1));
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(Integer.MIN_VALUE));
    }
}
