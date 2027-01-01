package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Locks the immutable value the arena reset returns, without a server. */
class ResetReportTest {
    @Test
    void aReportCarriesBothCountersAndTheTickItRanAt() {
        ResetReport report = new ResetReport(3, 12, 4200L);
        assertEquals(3, report.entitiesRemoved());
        assertEquals(12, report.blocksRestored());
        assertEquals(4200L, report.tick());
        assertFalse(report.nothingChanged());
    }

    @Test
    void aCleanResetHasTwoZeroCountersAndNothingToReport() {
        ResetReport clean = new ResetReport(0, 0, 7L);
        assertTrue(clean.nothingChanged());
        assertFalse(new ResetReport(1, 0, 7L).nothingChanged());
        assertFalse(new ResetReport(0, 1, 7L).nothingChanged());
    }

    @Test
    void aReportIsAnImmutableRecordValue() {
        assertTrue(ResetReport.class.isRecord());
        assertEquals(new ResetReport(2, 4, 100L), new ResetReport(2, 4, 100L));
        assertEquals(new ResetReport(2, 4, 100L).hashCode(),
                new ResetReport(2, 4, 100L).hashCode());
        assertNotEquals(new ResetReport(2, 4, 100L), new ResetReport(3, 4, 100L));
        assertNotEquals(new ResetReport(2, 4, 100L), new ResetReport(2, 4, 101L));
    }

    @Test
    void negativeCountersAndTicksAreRejectedSoTheLogNeverUnderflows() {
        assertThrows(IllegalArgumentException.class, () -> new ResetReport(-1, 0, 0L));
        assertThrows(IllegalArgumentException.class, () -> new ResetReport(0, -1, 0L));
        assertThrows(IllegalArgumentException.class, () -> new ResetReport(0, 0, -1L));
    }
}
