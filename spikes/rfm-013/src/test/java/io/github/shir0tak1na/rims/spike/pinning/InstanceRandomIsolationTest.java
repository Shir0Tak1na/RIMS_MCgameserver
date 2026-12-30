package io.github.shir0tak1na.rims.spike.pinning;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class InstanceRandomIsolationTest {
    private static long[] longs(InstanceRandom random, int count) {
        long[] result = new long[count];
        for (int i = 0; i < count; i++) {
            result[i] = random.nextLong();
        }
        return result;
    }

    private static int[] ints(InstanceRandom random, int bound, int count) {
        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = random.nextInt(bound);
        }
        return result;
    }

    @Test
    void sameSeedIsReproducibleForAnInstance() {
        assertArrayEquals(longs(new InstanceRandom(42L), 16), longs(new InstanceRandom(42L), 16));
        assertArrayEquals(ints(new InstanceRandom(7L), 100, 32), ints(new InstanceRandom(7L), 100, 32));
    }

    @Test
    void interleavedInstancesDoNotShareOrAdvanceEachOthersStream() {
        long[] expectedA = longs(new InstanceRandom(42L), 12);
        long[] expectedB = longs(new InstanceRandom(99L), 12);
        InstanceRandom a = new InstanceRandom(42L);
        InstanceRandom b = new InstanceRandom(99L);
        for (int i = 0; i < 12; i++) {
            assertEquals(expectedA[i], a.nextLong(), "instance A draw " + i);
            assertEquals(expectedB[i], b.nextLong(), "instance B draw " + i);
        }
        assertNotEquals(expectedA[0], expectedB[0]);
        assertNotEquals(new InstanceRandom(1L).nextLong(), new InstanceRandom(2L).nextLong());
    }

    @Test
    void boundMustBePositiveAndDrawsStayInRange() {
        InstanceRandom random = new InstanceRandom(2641L);
        for (int i = 0; i < 500; i++) {
            int value = random.nextInt(7);
            assertEquals(true, value >= 0 && value < 7);
        }
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(-5));
    }
}
