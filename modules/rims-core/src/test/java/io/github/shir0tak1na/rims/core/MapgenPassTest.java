package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Drives the {@code mapgen v0} state machine through fake templates: no server, no level, no world.
 *
 * <p>The two P0 defects are pinned here. A degraded pass must be retryable without re-placing the
 * slots that already landed, and a throw from any of the four stages must fail only the slot it
 * belongs to.</p>
 */
class MapgenPassTest {
    /** Size of the legacy colour pad, {@code 5x3x5 = 75} blocks of volume. */
    private static final TemplateSize PAD = new TemplateSize(5, 3, 5);

    /** One fake template: records every placement and can throw while its size is read. */
    private static final class FakeTemplate implements LoadedTemplate {
        private final TemplateSize size;
        private final boolean placeResult;
        private final RuntimeException sizeFailure;
        private final List<String> placements = new ArrayList<>();

        FakeTemplate(boolean placeResult) {
            this(PAD, placeResult, null);
        }

        FakeTemplate(TemplateSize size, boolean placeResult, RuntimeException sizeFailure) {
            this.size = size;
            this.placeResult = placeResult;
            this.sizeFailure = sizeFailure;
        }

        @Override
        public TemplateSize size() {
            if (sizeFailure != null) {
                throw sizeFailure;
            }
            return size;
        }

        @Override
        public boolean place(int x, int y, int z) {
            placements.add(x + "," + y + "," + z);
            return placeResult;
        }

        int placementCount() {
            return placements.size();
        }
    }

    /** One fake source: an id map plus per-id resolve failures. */
    private static final class FakeSource implements TemplateSource {
        private final Map<String, FakeTemplate> templates = new LinkedHashMap<>();
        private final Map<String, RuntimeException> resolveFailures = new LinkedHashMap<>();
        private int loads;

        @Override
        public Optional<LoadedTemplate> load(String templateId) {
            loads++;
            RuntimeException failure = resolveFailures.get(templateId);
            if (failure != null) {
                throw failure;
            }
            return Optional.ofNullable(templates.get(templateId));
        }

        FakeSource put(String templateId, FakeTemplate template) {
            templates.put(templateId, template);
            return this;
        }

        FakeSource remove(String templateId) {
            templates.remove(templateId);
            return this;
        }

        FakeSource failResolve(String templateId, RuntimeException failure) {
            resolveFailures.put(templateId, failure);
            return this;
        }

        FakeTemplate template(String templateId) {
            return templates.get(templateId);
        }

        int loads() {
            return loads;
        }

        int placementCount() {
            int placements = 0;
            for (FakeTemplate template : templates.values()) {
                placements += template.placementCount();
            }
            return placements;
        }
    }

    private static FakeSource fourPlaceableTemplates() {
        FakeSource source = new FakeSource();
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            source.put(slot.templateId(), new FakeTemplate(true));
        }
        return source;
    }

    private static BuildReport run(FakeSource source, BuildReport previous, boolean rebuild) {
        return MapgenPass.run(1L, RimsMapgenLayout.slots(), source, previous, rebuild);
    }

    private static SlotOutcome onlyFailure(BuildReport report) {
        assertEquals(1, report.failedCount(), "expected exactly one failed slot: " + report.slots());
        return report.failedOutcomes().get(0);
    }

    @Test
    void aFullPassPlacesEverySlotAndIsBuilt() {
        FakeSource source = fourPlaceableTemplates();
        BuildReport report = run(source, null, false);

        assertEquals(MapgenState.BUILT, report.state());
        assertTrue(report.built());
        assertEquals(4, report.requested());
        assertEquals(4, report.placedCount());
        assertEquals(0, report.skippedCount());
        assertEquals(0, report.failedCount());
        assertEquals(300, report.blocksTotal());
        assertEquals(4, source.loads());
        assertEquals(4, source.placementCount());
    }

    @Test
    void aMissingTemplateDegradesThePassWithTheLoadStage() {
        FakeSource source = fourPlaceableTemplates().remove("rims:green");
        BuildReport report = run(source, null, false);

        assertEquals(MapgenState.DEGRADED, report.state());
        assertFalse(report.built());
        assertEquals(3, report.placedCount());
        assertEquals(1, report.failedCount());
        assertEquals(225, report.blocksTotal());
        SlotOutcome failed = onlyFailure(report);
        assertEquals("rims:green", failed.templateId());
        assertEquals(SlotOutcome.Status.FAILED, failed.status());
        assertEquals(SlotOutcome.Stage.LOAD, failed.stage());
        assertEquals(TemplateSize.ZERO, failed.size());
        assertTrue(failed.message().contains("template not found"));
    }

    @Test
    void aDegradedPassRetriesOnlyTheFailedSlotAndSkipsThePlacedOnes() {
        FakeSource source = fourPlaceableTemplates().remove("rims:green");
        BuildReport first = run(source, null, false);
        assertEquals(MapgenState.DEGRADED, first.state());
        assertEquals(1, source.template("rims:blue").placementCount());

        // The operator restores the missing template and builds again.
        source.put("rims:green", new FakeTemplate(true));
        int loadsBefore = source.loads();
        BuildReport second = run(source, first, false);

        assertEquals(MapgenState.BUILT, second.state());
        assertEquals(4, second.requested());
        assertEquals(1, second.placedCount());
        assertEquals(3, second.skippedCount());
        assertEquals(0, second.failedCount());
        assertEquals(75, second.blocksTotal());
        assertEquals(1, source.loads() - loadsBefore, "only the failed slot is resolved again");
        assertEquals(1, source.template("rims:green").placementCount());
        assertEquals(1, source.template("rims:blue").placementCount(),
                "an already placed slot must not be placed twice");
        assertEquals(1, source.template("rims:red").placementCount());
        assertEquals(1, source.template("rims:yellow").placementCount());
        for (SlotOutcome outcome : second.slots()) {
            if (!outcome.templateId().equals("rims:green")) {
                assertEquals(SlotOutcome.Status.SKIPPED_ALREADY_PLACED, outcome.status());
                assertEquals(PAD, outcome.size(), "a skipped slot keeps the size it was placed with");
            }
        }
    }

    @Test
    void aBuiltReportIsReturnedWithoutTouchingTheWorld() {
        FakeSource source = fourPlaceableTemplates();
        BuildReport first = run(source, null, false);
        int loadsBefore = source.loads();
        int placementsBefore = source.placementCount();

        BuildReport second = run(source, first, false);

        assertSame(first, second);
        assertEquals(loadsBefore, source.loads(), "a built map resolves no template again");
        assertEquals(placementsBefore, source.placementCount());
        assertEquals(4, second.placedCount());
        assertEquals(300, second.blocksTotal());
    }

    @Test
    void aRebuildReplaysEverySlotAndOverwritesWhatIsAlreadyThere() {
        FakeSource source = fourPlaceableTemplates();
        BuildReport first = run(source, null, false);
        int placementsBefore = source.placementCount();

        BuildReport rebuilt = run(source, first, true);

        assertNotSame(first, rebuilt);
        assertEquals(MapgenState.BUILT, rebuilt.state());
        assertEquals(4, rebuilt.placedCount());
        assertEquals(0, rebuilt.skippedCount());
        assertEquals(0, rebuilt.failedCount());
        assertEquals(300, rebuilt.blocksTotal());
        assertEquals(4, source.placementCount() - placementsBefore);
        assertEquals(2, source.template("rims:blue").placementCount());
    }

    @Test
    void aThrowDuringResolveFailsOnlyThatSlot() {
        FakeSource source = fourPlaceableTemplates().failResolve("rims:red",
                new IllegalStateException("resolve boom"));
        BuildReport report = run(source, null, false);

        assertEquals(MapgenState.DEGRADED, report.state());
        assertEquals(3, report.placedCount());
        SlotOutcome failed = onlyFailure(report);
        assertEquals("rims:red", failed.templateId());
        assertEquals(SlotOutcome.Stage.RESOLVE, failed.stage());
        assertEquals(TemplateSize.ZERO, failed.size());
        assertTrue(failed.message().contains("resolve boom"));
        assertEquals(1, source.template("rims:blue").placementCount());
        assertEquals(1, source.template("rims:green").placementCount());
        assertEquals(1, source.template("rims:yellow").placementCount());
        assertEquals(0, source.template("rims:red").placementCount());
    }

    @Test
    void aThrowWhileReadingTheSizeFailsOnlyThatSlotAndNeverPlacesIt() {
        FakeSource source = fourPlaceableTemplates().put("rims:yellow",
                new FakeTemplate(PAD, true, new IllegalStateException("size boom")));
        BuildReport report = run(source, null, false);

        assertEquals(MapgenState.DEGRADED, report.state());
        assertEquals(3, report.placedCount());
        SlotOutcome failed = onlyFailure(report);
        assertEquals("rims:yellow", failed.templateId());
        assertEquals(SlotOutcome.Stage.SIZE, failed.stage());
        assertTrue(failed.message().contains("size boom"));
        assertEquals(0, source.template("rims:yellow").placementCount(),
                "a size failure must not reach the world");
        assertEquals(1, source.template("rims:blue").placementCount());
        assertEquals(1, source.template("rims:green").placementCount());
        assertEquals(1, source.template("rims:red").placementCount());
    }

    @Test
    void aRefusedPlacementFailsAtThePlaceStageWithTheSizeItRead() {
        FakeSource source = fourPlaceableTemplates().put("rims:blue", new FakeTemplate(false));
        BuildReport report = run(source, null, false);

        SlotOutcome failed = onlyFailure(report);
        assertEquals("rims:blue", failed.templateId());
        assertEquals(SlotOutcome.Stage.PLACE, failed.stage());
        assertEquals(PAD, failed.size());
        assertTrue(failed.message().contains("refused"));
        assertTrue(failed.dirty(), "a refused placement may have written part of the template");
        assertEquals(MapgenState.REBUILD_REQUIRED, report.state());
        assertEquals(List.of("rims:blue"), report.dirtyTemplateIds());
        assertTrue(report.rebuildRequired());
        assertEquals(1, source.template("rims:green").placementCount());
    }

    /**
     * The A-04 rule: a slot that failed while writing makes the arena dirty, and a plain build must not
     * guess what is there - it returns the same report and touches nothing. Only a rebuild replays.
     */
    @Test
    void aPlaceFailureRefusesRetryUntilARebuild() {
        FakeSource dirty = fourPlaceableTemplates().put("rims:blue", new FakeTemplate(false));
        BuildReport first = run(dirty, null, false);
        assertEquals(MapgenState.REBUILD_REQUIRED, first.state());
        assertEquals(List.of("rims:blue"), first.dirtyTemplateIds());
        int loadsBefore = dirty.loads();
        int placementsBefore = dirty.placementCount();

        BuildReport second = run(dirty, first, false);

        assertSame(first, second, "a plain build must not touch a world that may hold a partial template");
        assertEquals(loadsBefore, dirty.loads());
        assertEquals(placementsBefore, dirty.placementCount());
        assertEquals(MapgenState.REBUILD_REQUIRED, second.state());

        // The operator replaces the broken template and rebuilds: every slot is replayed, dirty or not.
        FakeSource fixed = fourPlaceableTemplates();
        BuildReport rebuilt = run(fixed, first, true);

        assertEquals(MapgenState.BUILT, rebuilt.state());
        assertEquals(4, rebuilt.placedCount());
        assertEquals(0, rebuilt.failedCount());
        assertFalse(rebuilt.rebuildRequired());
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            assertEquals(1, fixed.template(slot.templateId()).placementCount());
        }
    }

    @Test
    void aDegradedPassRetriesEveryFailedSlotAndOnlyThose() {
        FakeSource source = fourPlaceableTemplates()
                .failResolve("rims:blue", new IllegalStateException("first boom"))
                .remove("rims:red");
        BuildReport first = run(source, null, false);
        assertEquals(MapgenState.DEGRADED, first.state());
        assertEquals(2, first.placedCount());
        assertEquals(2, first.failedCount());
        assertEquals(List.of("rims:blue", "rims:red"), first.failedTemplateIds());

        // The operator restores the red template only; blue still cannot be resolved.
        source.put("rims:red", new FakeTemplate(true));
        BuildReport second = run(source, first, false);

        assertEquals(MapgenState.DEGRADED, second.state());
        assertEquals(1, second.placedCount());
        assertEquals(2, second.skippedCount());
        assertEquals(1, second.failedCount());
        assertEquals(List.of("rims:blue"), second.failedTemplateIds());
        assertEquals(1, source.template("rims:red").placementCount());
        assertEquals(1, source.template("rims:green").placementCount());
    }
}
