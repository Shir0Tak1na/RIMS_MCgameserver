package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the operator-visible {@code mapgen v0} wording and the {@link BuildReport} counters without
 * invoking a Minecraft command or placing a block.
 */
class RimsMapgenFormatTest {
    /** Four placed templates, each the legacy {@code 5x3x5} colour pad: 75 blocks of volume each. */
    private static BuildReport allPlaced() {
        return new BuildReport(4200L, List.of(
                new BuildReport.Placement("rims:blue", 5, 3, 5, -16, 64, -16, null),
                new BuildReport.Placement("rims:green", 5, 3, 5, 16, 64, -16, null),
                new BuildReport.Placement("rims:red", 5, 3, 5, -16, 64, 16, null),
                new BuildReport.Placement("rims:yellow", 5, 3, 5, 16, 64, 16, null)));
    }

    @Test
    void buildFeedbackPinsThePlacedCountTheVolumeAndTheHeight() {
        assertEquals("[RIMS] mapgen v0: placed=4/4 blocks=300 at y=64",
                RimsMapgenFormat.builtLine(allPlaced()));
        assertEquals("[RIMS] mapgen v0: placed=0/0 blocks=0 at y=64",
                RimsMapgenFormat.builtLine(new BuildReport(0L, List.of())));
    }

    @Test
    void aFailedSlotIsNamedOnAnExtraLineAndCountedOut() {
        BuildReport oneMissing = new BuildReport(77L, List.of(
                new BuildReport.Placement("rims:blue", 0, 0, 0, -16, 64, -16, "template missing"),
                new BuildReport.Placement("rims:green", 5, 3, 5, 16, 64, -16, null),
                new BuildReport.Placement("rims:red", 5, 3, 5, -16, 64, 16, null),
                new BuildReport.Placement("rims:yellow", 5, 3, 5, 16, 64, 16, null)));
        assertEquals("[RIMS] mapgen v0: placed=3/4 blocks=225 at y=64",
                RimsMapgenFormat.builtLine(oneMissing));
        assertEquals(Optional.of("[RIMS] mapgen v0: failed=1 missing=rims:blue"),
                RimsMapgenFormat.failureLine(oneMissing));
        assertEquals(List.of("rims:blue"), oneMissing.failedTemplateIds());
        assertFalse(oneMissing.allPlaced());
    }

    @Test
    void aFullyPlacedReportHasNoFailureLine() {
        assertEquals(Optional.empty(), RimsMapgenFormat.failureLine(allPlaced()));
        assertEquals(List.of(), allPlaced().failedTemplateIds());
        assertTrue(allPlaced().allPlaced());
    }

    @Test
    void everyFailedSlotIsListedInPlacementOrder() {
        BuildReport twoMissing = new BuildReport(9L, List.of(
                new BuildReport.Placement("rims:blue", 5, 3, 5, -16, 64, -16, null),
                new BuildReport.Placement("rims:green", 5, 3, 5, 16, 64, -16, "placement refused"),
                new BuildReport.Placement("rims:red", 5, 3, 5, -16, 64, 16, null),
                new BuildReport.Placement("rims:yellow", 5, 3, 5, 16, 64, 16, "placement threw: boom")));
        assertEquals(Optional.of("[RIMS] mapgen v0: failed=2 missing=rims:green,rims:yellow"),
                RimsMapgenFormat.failureLine(twoMissing));
        assertEquals(2, twoMissing.failedCount());
        assertEquals(150, twoMissing.blocksTotal());
    }

    @Test
    void theStatusLinePinsIdleAndTheTickOfTheBuiltMap() {
        assertEquals("[RIMS] pubbgame mapgen=idle", RimsMapgenFormat.statusLine(null));
        assertEquals("[RIMS] pubbgame mapgen=built @tick=4200",
                RimsMapgenFormat.statusLine(allPlaced()));
        assertEquals("[RIMS] pubbgame mapgen=built @tick=0",
                RimsMapgenFormat.statusLine(new BuildReport(0L, List.of())));
    }

    @Test
    void aMissingArenaRefusesTheBuildWithTheDimensionId() {
        assertEquals("[RIMS] mapgen v0: rims:arena 未加载，未摆放任何模板。",
                RimsMapgenFormat.arenaMissing());
    }

    @Test
    void onePlacementDescribesItsSizeAndOrigin() {
        assertEquals("rims:blue size=5x3x5 at -16, 64, -16",
                new BuildReport.Placement("rims:blue", 5, 3, 5, -16, 64, -16, null).describe());
        assertEquals("rims:blue size=0x0x0 at -16, 64, -16 (template missing)",
                new BuildReport.Placement("rims:blue", 0, 0, 0, -16, 64, -16, "template missing")
                        .describe());
        assertEquals(75, new BuildReport.Placement("rims:blue", 5, 3, 5, 0, 64, 0, null).volume());
        assertEquals(75, new BuildReport.Placement("rims:blue", 5, 3, 5, 0, 64, 0, "x").volume(),
                "a failed slot still reports the template size it read");
    }

    @Test
    void theReportCountersAreDerivedFromThePlacementsOnly() {
        BuildReport report = allPlaced();
        assertEquals(4, report.requested());
        assertEquals(4, report.placedCount());
        assertEquals(0, report.failedCount());
        assertEquals(300, report.blocksTotal());
    }

    @Test
    void aReportRejectsNegativeInputAndCopiesItsPlacements() {
        List<BuildReport.Placement> mutable = new ArrayList<>();
        mutable.add(new BuildReport.Placement("rims:blue", 5, 3, 5, -16, 64, -16, null));
        BuildReport report = new BuildReport(1L, mutable);
        mutable.add(new BuildReport.Placement("rims:red", 5, 3, 5, -16, 64, 16, null));
        assertEquals(1, report.requested());
        assertThrows(UnsupportedOperationException.class, () -> report.placements().clear());
        assertThrows(IllegalArgumentException.class, () -> new BuildReport(-1L, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new BuildReport(0L, null));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildReport.Placement("rims:blue", -5, 3, 5, 0, 64, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildReport.Placement("", 5, 3, 5, 0, 64, 0, null));
    }
}
