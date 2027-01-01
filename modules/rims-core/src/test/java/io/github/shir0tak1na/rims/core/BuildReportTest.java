package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks {@link BuildReport} and {@link SlotOutcome}: the counters and the state are derived from the
 * slot outcomes only, and neither type can be mutated after a pass ended.
 */
class BuildReportTest {
    /** Size of the legacy colour pad, {@code 5x3x5 = 75} blocks of volume. */
    private static final TemplateSize PAD = new TemplateSize(5, 3, 5);

    private static SlotOutcome placed(String templateId) {
        return SlotOutcome.placed(templateId, PAD);
    }

    private static SlotOutcome skipped(String templateId) {
        return SlotOutcome.skipped(templateId, PAD);
    }

    private static SlotOutcome failed(String templateId, SlotOutcome.Stage stage, String message) {
        return SlotOutcome.failed(templateId, stage, message, TemplateSize.ZERO);
    }

    @Test
    void aCompletePassIsBuiltAndCountsOnlyWhatItPlaced() {
        BuildReport report = new BuildReport(7L, List.of(placed("rims:blue"), skipped("rims:green"),
                placed("rims:red"), placed("rims:yellow")));

        assertEquals(4, report.requested());
        assertEquals(3, report.placedCount());
        assertEquals(1, report.skippedCount());
        assertEquals(0, report.failedCount());
        assertEquals(4, report.settledCount());
        assertEquals(225, report.blocksTotal(),
                "a skipped slot was already counted by the pass that placed it");
        assertEquals(MapgenState.BUILT, report.state());
        assertTrue(report.built());
        assertEquals(List.of(), report.failedOutcomes());
        assertEquals(List.of(), report.failedTemplateIds());
    }

    @Test
    void oneFailedSlotDegradesTheReport() {
        BuildReport report = new BuildReport(7L, List.of(placed("rims:blue"),
                failed("rims:green", SlotOutcome.Stage.LOAD, "template not found"),
                placed("rims:red"), placed("rims:yellow")));

        assertEquals(MapgenState.DEGRADED, report.state());
        assertFalse(report.built());
        assertEquals(3, report.placedCount());
        assertEquals(1, report.failedCount());
        assertEquals(3, report.settledCount());
        assertEquals(225, report.blocksTotal());
        assertEquals(List.of("rims:green"), report.failedTemplateIds());
        assertEquals(1, report.failedOutcomes().size());
        assertEquals(SlotOutcome.Stage.LOAD, report.failedOutcomes().get(0).stage());
    }

    @Test
    void anEmptyPassIsBuiltWithZeroCounters() {
        BuildReport report = new BuildReport(0L, List.of());
        assertEquals(0, report.requested());
        assertEquals(0, report.blocksTotal());
        assertEquals(MapgenState.BUILT, report.state());
    }

    @Test
    void theReportAndItsOutcomesAreImmutableCopies() {
        List<SlotOutcome> mutable = new ArrayList<>();
        mutable.add(placed("rims:blue"));
        BuildReport report = new BuildReport(1L, mutable);
        mutable.add(placed("rims:red"));

        assertEquals(1, report.requested());
        assertThrows(UnsupportedOperationException.class, () -> report.slots().clear());
        assertThrows(UnsupportedOperationException.class, () -> report.failedOutcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> report.failedTemplateIds().clear());
    }

    @Test
    void aReportRejectsNegativeTicksAndMissingSlots() {
        assertThrows(IllegalArgumentException.class, () -> new BuildReport(-1L, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new BuildReport(0L, null));
    }

    @Test
    void aSlotOutcomeMustBeSelfConsistent() {
        assertThrows(IllegalArgumentException.class,
                () -> SlotOutcome.failed("rims:blue", SlotOutcome.Stage.NONE, "why", TemplateSize.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> SlotOutcome.failed("rims:blue", SlotOutcome.Stage.LOAD, "  ", TemplateSize.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> SlotOutcome.failed("rims:blue", SlotOutcome.Stage.LOAD, null, TemplateSize.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new SlotOutcome("rims:blue", SlotOutcome.Status.PLACED, SlotOutcome.Stage.PLACE,
                        PAD, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SlotOutcome("rims:blue", SlotOutcome.Status.PLACED, SlotOutcome.Stage.NONE,
                        PAD, "why"));
        assertThrows(IllegalArgumentException.class, () -> SlotOutcome.placed(" ", PAD));
        assertThrows(IllegalArgumentException.class, () -> SlotOutcome.placed("rims:blue", null));
        assertThrows(IllegalArgumentException.class, () -> new TemplateSize(-1, 0, 0));
    }

    @Test
    void oneOutcomeDescribesItselfWithItsStageAndMessage() {
        assertEquals("rims:blue status=placed size=5x3x5", placed("rims:blue").describe());
        assertEquals("rims:green status=skipped_already_placed size=5x3x5",
                skipped("rims:green").describe());
        assertEquals("rims:red status=failed size=0x0x0 stage=resolve message=boom",
                failed("rims:red", SlotOutcome.Stage.RESOLVE, "boom").describe());
        assertEquals(75, PAD.volume());
        assertEquals(0, TemplateSize.ZERO.volume());
        assertEquals("5x3x5", PAD.describe());
    }

    @Test
    void theStateLabelsAreTheOnesTheCommandsPrint() {
        assertEquals("idle", MapgenState.IDLE.label());
        assertEquals("built", MapgenState.BUILT.label());
        assertEquals("degraded", MapgenState.DEGRADED.label());
    }
}
