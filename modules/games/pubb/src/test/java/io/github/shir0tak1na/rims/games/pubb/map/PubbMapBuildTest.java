package io.github.shir0tak1na.rims.games.pubb.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Drives the tick-budgeted build with a fake world: the legacy order, the retry, and the failure paths.
 */
class PubbMapBuildTest {
    /** Records every call and can refuse specific slots or columns. */
    private static final class FakeSink implements PubbMapBuild.Sink {
        private final List<String> ops = new ArrayList<>();
        private final List<Integer> placeTicks = new ArrayList<>();
        private PubbMapBuild build;
        private final List<PubbMapPlan.Slot> refusedOnce = new ArrayList<>();
        private final List<PubbMapPlan.Slot> refusedAlways = new ArrayList<>();
        private int refusedColumn = -1;
        private int indoorMarkers;

        @Override
        public boolean clearColumn(int column, int x1, int z1, int x2, int z2) {
            ops.add("clear:" + column + "@" + x1 + "," + z1 + ".." + x2 + "," + z2);
            return column != refusedColumn;
        }

        @Override
        public boolean placeSlot(PubbMapPlan.Slot slot) {
            if (refusedAlways.contains(slot)) {
                return false;
            }
            if (refusedOnce.remove(slot)) {
                return false;
            }
            ops.add("place:" + slot.moduleId());
            placeTicks.add(build.ticks());
            return true;
        }

        @Override
        public boolean fillModule(PubbMapPlan.Slot slot) {
            ops.add("fill:" + slot.moduleId());
            return true;
        }

        @Override
        public boolean carve(PubbMapPlan.Slot slot) {
            ops.add("carve:" + slot.moduleId());
            return true;
        }

        @Override
        public void spawnIndoorPoints(PubbMapPlan.Slot slot, List<PubbIndoorPoints.Point> points) {
            ops.add("indoor:" + slot.moduleId() + ":" + points.size());
            indoorMarkers += points.size();
        }
    }

    private static PubbMapPlan plan() {
        return PubbMapPlan.generate(4242L, PubbMapModules.legacy(), false);
    }

    private static PubbMapBuild runToEnd(PubbMapBuild build, FakeSink sink) {
        sink.build = build;
        int guard = 0;
        while (!build.done() && !build.failed() && guard++ < 20000) {
            build.tick(sink);
        }
        assertTrue(guard < 20000, "the build did not terminate");
        return build;
    }

    /** Clear everything first, then one placement every twelve ticks, then the carve. */
    @Test
    void theBuildFollowsTheLegacyOrder() {
        FakeSink sink = new FakeSink();
        PubbMapBuild build = PubbMapBuild.start(plan());

        runToEnd(build, sink);

        assertTrue(build.done());
        assertFalse(build.failed());
        assertEquals(25, build.placedSlots());
        assertEquals(0, build.failedSlots());
        assertEquals(225, sink.ops.stream().filter(op -> op.startsWith("clear:")).count());
        assertEquals(25, sink.ops.stream().filter(op -> op.startsWith("place:")).count());
        assertEquals(25, sink.ops.stream().filter(op -> op.startsWith("fill:")).count());
        long carves = sink.ops.stream().filter(op -> op.startsWith("carve:")).count();
        assertEquals(build.plan().slots().stream().filter(PubbMapPlan.Slot::pit).count(), carves);

        // Every clear comes before every placement, and every placement before every carve.
        int lastClear = -1;
        int firstPlace = Integer.MAX_VALUE;
        int lastPlace = -1;
        int firstCarve = Integer.MAX_VALUE;
        for (int index = 0; index < sink.ops.size(); index++) {
            String op = sink.ops.get(index);
            if (op.startsWith("clear:")) {
                lastClear = index;
            } else if (op.startsWith("place:")) {
                firstPlace = Math.min(firstPlace, index);
                lastPlace = index;
            } else if (op.startsWith("carve:")) {
                firstCarve = Math.min(firstCarve, index);
            }
        }
        assertTrue(lastClear < firstPlace, "the wipe must finish before the first placement");
        assertTrue(lastPlace < firstCarve, "the carve must wait for every placement");

        // A fill always follows its placement immediately.
        for (int index = 0; index < sink.ops.size(); index++) {
            if (sink.ops.get(index).startsWith("place:")) {
                assertTrue(sink.ops.get(index + 1).startsWith("fill:"), sink.ops.toString());
            }
        }
        // The wipe runs one column per tick, the first slot lands on the tick after it, and every next",
        // slot waits exactly PLACE_INTERVAL_TICKS of cooldown, so consecutive placements are 13 ticks",
        // apart. The build then carves in the same rhythm and finishes within a couple of ticks.",
        assertEquals(PubbMapBuild.CLEAR_COLUMNS + 1, sink.placeTicks.get(0).intValue());
        for (int index = 1; index < sink.placeTicks.size(); index++) {
            assertEquals(PubbMapBuild.PLACE_INTERVAL_TICKS + 1,
                    sink.placeTicks.get(index) - sink.placeTicks.get(index - 1),
                    "placements " + (index - 1) + " and " + index);
        }
        assertTrue(build.ticks() > sink.placeTicks.get(sink.placeTicks.size() - 1));
        assertTrue(build.ticks() <= sink.placeTicks.get(sink.placeTicks.size() - 1) + 4);
    }

    /** Indoor markers exist only for the eight modules that declare them. */
    @Test
    void indoorMarkersOnlyAppearForTheDeclaredModules() {
        FakeSink sink = new FakeSink();
        PubbMapBuild build = runToEnd(PubbMapBuild.start(plan()), sink);

        int expected = 0;
        for (PubbMapPlan.Slot slot : build.plan().slots()) {
            expected += PubbIndoorPoints.forModule(slot.moduleId()).size();
        }
        assertEquals(expected, sink.indoorMarkers);
        for (String op : sink.ops) {
            if (op.startsWith("indoor:")) {
                String module = op.substring("indoor:".length(), op.lastIndexOf(':'));
                assertFalse(PubbIndoorPoints.forModule(module).isEmpty(), op);
            }
        }
    }

    /** A refused placement is retried once, after the pass, and the build still completes. */
    @Test
    void aRefusedPlacementIsRetriedOnceAndSucceeds() {
        PubbMapBuild build = PubbMapBuild.start(plan());
        FakeSink sink = new FakeSink();
        sink.refusedOnce.add(build.plan().slots().get(3));

        runToEnd(build, sink);

        assertTrue(build.done());
        assertEquals(1, build.retriedSlots());
        assertEquals(25, build.placedSlots());
        assertEquals(0, build.failedSlots());
        assertEquals(25, sink.ops.stream().filter(op -> op.startsWith("place:")).count());
    }

    /** A slot that fails twice fails the whole build and nothing is carved. */
    @Test
    void aSlotThatFailsTwiceFailsTheBuild() {
        PubbMapBuild build = PubbMapBuild.start(plan());
        FakeSink sink = new FakeSink();
        sink.refusedAlways.add(build.plan().slots().get(7));

        runToEnd(build, sink);

        assertTrue(build.failed());
        assertFalse(build.done());
        assertEquals(1, build.failedSlots());
        assertEquals(1, build.retriedSlots());
        assertEquals(0, sink.ops.stream().filter(op -> op.startsWith("carve:")).count());
    }

    /** A refused clear column is remembered and fails the build at the end, never silently ignored. */
    @Test
    void aRefusedClearColumnFailsTheBuild() {
        PubbMapBuild build = PubbMapBuild.start(plan());
        FakeSink sink = new FakeSink();
        sink.refusedColumn = 5;

        runToEnd(build, sink);

        assertTrue(build.failed());
        assertEquals(1, build.failedSlots());
        assertEquals(225, sink.ops.stream().filter(op -> op.startsWith("clear:")).count(),
                "a failed column does not stop the wipe");
        assertEquals(25, sink.ops.stream().filter(op -> op.startsWith("place:")).count(),
                "the map is still attempted");
    }

    @Test
    void aFinishedBuildIgnoresFurtherTicks() {
        PubbMapBuild build = runToEnd(PubbMapBuild.start(plan()), new FakeSink());
        int ticks = build.ticks();
        int ops = ((FakeSink) null) == null ? 0 : 0;

        build.tick(new FakeSink());

        assertEquals(ticks, build.ticks());
        assertTrue(build.done());
        assertNotNull(build.describe());
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class, () -> PubbMapBuild.start(null));
        assertThrows(NullPointerException.class, () -> PubbMapBuild.start(plan()).tick(null));
    }
}
