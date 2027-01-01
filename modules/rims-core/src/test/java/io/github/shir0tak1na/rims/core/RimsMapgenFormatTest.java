package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the operator-visible {@code mapgen v0} wording without invoking a Minecraft command or
 * placing a block.
 */
class RimsMapgenFormatTest {
    /** Size of the legacy colour pad, {@code 5x3x5 = 75} blocks of volume. */
    private static final TemplateSize PAD = new TemplateSize(5, 3, 5);

    private static SlotOutcome placed(String templateId) {
        return SlotOutcome.placed(templateId, PAD);
    }

    private static SlotOutcome skipped(String templateId) {
        return SlotOutcome.skipped(templateId, PAD);
    }

    /** Three pads landed and one failed while writing: the arena may hold part of it (A-04). */
    private static BuildReport dirtyArena() {
        return new BuildReport(1L, List.of(placed("rims:blue"), placed("rims:green"), placed("rims:red"),
                SlotOutcome.failed("rims:yellow", SlotOutcome.Stage.PLACE, "placement refused", PAD)));
    }

    /** The first build of a fresh server run: all four pads land. */
    private static BuildReport complete() {
        return new BuildReport(4200L, List.of(placed("rims:blue"), placed("rims:green"),
                placed("rims:red"), placed("rims:yellow")));
    }

    /** The three-of-four pass of the P0 defect: one pad never reaches the arena. */
    private static BuildReport oneMissing() {
        return new BuildReport(77L, List.of(placed("rims:blue"),
                SlotOutcome.failed("rims:green", SlotOutcome.Stage.LOAD, "template not found",
                        TemplateSize.ZERO),
                placed("rims:red"), placed("rims:yellow")));
    }

    /** The retry that follows: one pad placed, three already there. */
    private static BuildReport retried() {
        return new BuildReport(99L, List.of(skipped("rims:blue"), placed("rims:green"),
                skipped("rims:red"), skipped("rims:yellow")));
    }

    @Test
    void buildFeedbackPinsStateCountersAndVolume() {
        assertEquals("[RIMS] mapgen: state=built placed=4 skipped=0 failed=0 blocks=300",
                RimsMapgenFormat.builtLine(complete()));
        assertEquals("[RIMS] mapgen: state=degraded placed=3 skipped=0 failed=1 blocks=225",
                RimsMapgenFormat.builtLine(oneMissing()));
        assertEquals("[RIMS] mapgen: state=built placed=1 skipped=3 failed=0 blocks=75",
                RimsMapgenFormat.builtLine(retried()));
        assertEquals("[RIMS] mapgen: state=rebuild_required placed=3 skipped=0 failed=1 blocks=225",
                RimsMapgenFormat.builtLine(dirtyArena()));
        assertEquals("[RIMS] mapgen: state=built placed=0 skipped=0 failed=0 blocks=0",
                RimsMapgenFormat.builtLine(new BuildReport(0L, List.of())));
    }

    /** A dirty arena is told to rebuild, because a plain build will refuse that slot (A-04). */
    @Test
    void aDirtyArenaIsToldToRebuild() {
        assertEquals("[RIMS] mapgen: [rims:yellow] 可能已写入部分结构，普通 build 不会重试；请执行 /pubbgame rebuild",
                RimsMapgenFormat.rebuildRequiredLine(dirtyArena()));
        assertEquals("[RIMS] pubbgame mapgen=rebuild_required (3/4)",
                RimsMapgenFormat.statusLine(dirtyArena()));
    }

    @Test
    void oneFailureLinePerFailedSlotNamesTheStageAndTheReason() {
        assertEquals(List.of("[RIMS] mapgen: failed rims:green stage=load message=template not found"),
                RimsMapgenFormat.failureLines(oneMissing()));
        assertEquals(List.of(), RimsMapgenFormat.failureLines(complete()));
        assertEquals(List.of(), RimsMapgenFormat.failureLines(retried()));
    }

    @Test
    void everyFailedSlotIsListedInPlacementOrder() {
        BuildReport twoMissing = new BuildReport(9L, List.of(placed("rims:blue"),
                SlotOutcome.failed("rims:green", SlotOutcome.Stage.PLACE, "placement refused", PAD),
                placed("rims:red"),
                SlotOutcome.failed("rims:yellow", SlotOutcome.Stage.RESOLVE, "boom", TemplateSize.ZERO)));

        assertEquals(List.of(
                "[RIMS] mapgen: failed rims:green stage=place message=placement refused",
                "[RIMS] mapgen: failed rims:yellow stage=resolve message=boom"),
                RimsMapgenFormat.failureLines(twoMissing));
        // One of the two failures happened while writing, so the arena is dirty even though the other
        // one never reached the world (A-04).
        assertEquals("[RIMS] mapgen: state=rebuild_required placed=2 skipped=0 failed=2 blocks=150",
                RimsMapgenFormat.builtLine(twoMissing));
    }

    @Test
    void theStatusLinePinsTheStateAndTheInWorldCount() {
        assertEquals("[RIMS] pubbgame mapgen=idle (0/4)", RimsMapgenFormat.statusLine(null));
        assertEquals("[RIMS] pubbgame mapgen=built (4/4)", RimsMapgenFormat.statusLine(complete()));
        assertEquals("[RIMS] pubbgame mapgen=degraded (3/4)",
                RimsMapgenFormat.statusLine(oneMissing()));
        assertEquals("[RIMS] pubbgame mapgen=built (4/4)", RimsMapgenFormat.statusLine(retried()),
                "a retried map is in the world even though only one slot was placed by that pass");
    }

    @Test
    void aMissingArenaRefusesTheBuildWithTheDimensionId() {
        assertEquals("[RIMS] mapgen v0: rims:arena 未加载，未摆放任何模板。",
                RimsMapgenFormat.arenaMissing());
    }
}
