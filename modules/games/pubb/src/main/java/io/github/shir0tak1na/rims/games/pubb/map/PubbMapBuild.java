package io.github.shir0tak1na.rims.games.pubb.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The tick-budgeted execution of one {@link PubbMapPlan}: clear, place, fill, carve, done.
 *
 * <h2>Why a state machine and not a loop</h2>
 * <p>The legacy generator spread the work over ticks on purpose - one 16x16 chunk column per tick for
 * the clear (225 ticks, about eleven seconds) and twelve ticks between module placements - because a
 * single-tick whole-map write stalls the server. This class keeps that budget and pushes every world
 * operation through {@link Sink}, so the orchestration is testable without a server and the
 * Minecraft-facing half stays in one adapter.</p>
 *
 * <h2>Legacy order, reproduced</h2>
 * <ol>
 *   <li>{@code CLEAR}: 15x15 columns of 16x16 blocks, {@code y 65..319}, one column per tick;</li>
 *   <li>{@code PLACE}: 25 slots in plan order, one every twelve ticks; a successful place is immediately followed by the module fill and its indoor points (legacy {@code after_place});</li>
 *   <li>retries: after the pass, each failed slot is attempted once more, one per tick;</li>
 *   <li>{@code CARVE}: the pit modules (today only endfield) are carved, one per tick;</li>
 *   <li>{@code DONE}, or {@code FAILED} when any slot failed twice or a clear column did.</li>
 * </ol>
 *
 * <p>Nothing here touches a world: the sink does. The sink is called on the server thread, once per
 * tick, by the composition root's tick chain.</p>
 */
public final class PubbMapBuild {
    /** Chunk columns cleared by the wipe, {@code 15 x 15}. */
    public static final int CLEAR_COLUMNS = 225;

    /** Columns per side of the wipe grid. */
    public static final int CLEAR_GRID = 15;

    /** Edge of one cleared column in blocks. */
    public static final int COLUMN_EDGE = 16;

    /** Lowest block the wipe touches; the water surface at 64 stays. */
    public static final int CLEAR_Y_MIN = 65;

    /** Highest block the wipe touches. */
    public static final int CLEAR_Y_MAX = 319;

    /** Ticks between two module placements, the legacy 12t schedule. */
    public static final int PLACE_INTERVAL_TICKS = 12;

    /** Lowest block the module fill starts at. */
    public static final int FILL_FROM_Y = 65;

    /** Depth of the dirt cap at the top of the fill, the legacy four-layer dirt. */
    public static final int FILL_TOP_LAYERS = 4;

    /** Lowest block the endfield carve removes. */
    public static final int CARVE_Y_MIN = 65;

    /** Highest block the endfield carve removes; the module bottom face at 98 stays. */
    public static final int CARVE_Y_MAX = 97;

    /** Where the build is. */
    enum Phase {
        /** The wipe is running. */
        CLEAR,
        /** Modules are being placed, then retried. */
        PLACE,
        /** The pit modules are being carved. */
        CARVE,
        /** Everything landed. */
        DONE,
        /** At least one slot or column failed for good. */
        FAILED
    }

    /** The world half, called once per tick at most. */
    public interface Sink {
        /**
         * Clears one 16x16 column from {@link #CLEAR_Y_MIN} to {@link #CLEAR_Y_MAX}.
         *
         * @param column column index 0..224, in wipe order
         * @param x1 west edge, inclusive
         * @param z1 north edge, inclusive
         * @param x2 east edge, inclusive
         * @param z2 south edge, inclusive
         * @return {@code false} when the clear could not be performed
         */
        boolean clearColumn(int column, int x1, int z1, int x2, int z2);

        /** Places one module template at the slot position and rotation. */
        boolean placeSlot(PubbMapPlan.Slot slot);

        /** Fills the ground under the module: deepslate from 65 to the module bottom minus one, dirt on the top four. */
        boolean fillModule(PubbMapPlan.Slot slot);

        /** Carves the endfield-style pit under a module, from 65 to 97. */
        boolean carve(PubbMapPlan.Slot slot);

        /** Summons the indoor loot markers of a module, one per point. */
        void spawnIndoorPoints(PubbMapPlan.Slot slot, List<PubbIndoorPoints.Point> points);
    }

    private final PubbMapPlan plan;
    private final List<PubbMapPlan.Slot> retry = new ArrayList<>();
    private Phase phase = Phase.CLEAR;
    private int ticks;
    private int clearIndex;
    private int slotIndex;
    private int cooldown;
    private int carveIndex;
    private int placed;
    private int retried;
    private int failed;

    private PubbMapBuild(PubbMapPlan plan) {
        this.plan = plan;
    }

    /**
     * Starts the build of one plan.
     *
     * @param plan the plan to execute
     * @return a build in the CLEAR phase, never {@code null}
     * @throws NullPointerException when {@code plan} is {@code null}
     */
    public static PubbMapBuild start(PubbMapPlan plan) {
        return new PubbMapBuild(Objects.requireNonNull(plan, "plan"));
    }

    /**
     * Runs one server tick of the build.
     *
     * @param sink the world half
     * @throws NullPointerException when {@code sink} is {@code null}
     */
    public void tick(Sink sink) {
        Objects.requireNonNull(sink, "sink");
        if (phase == Phase.DONE || phase == Phase.FAILED) {
            return;
        }
        ticks++;
        switch (phase) {
            case CLEAR -> clearOne(sink);
            case PLACE -> placeOne(sink);
            case CARVE -> carveOne(sink);
            default -> { }
        }
    }

    private void clearOne(Sink sink) {
        if (clearIndex >= CLEAR_COLUMNS) {
            phase = Phase.PLACE;
            return;
        }
        int x1 = PubbMapPlan.MIN + (clearIndex % CLEAR_GRID) * COLUMN_EDGE;
        int z1 = PubbMapPlan.MIN + (clearIndex / CLEAR_GRID) * COLUMN_EDGE;
        if (!sink.clearColumn(clearIndex, x1, z1, x1 + COLUMN_EDGE - 1, z1 + COLUMN_EDGE - 1)) {
            // Legacy has no failure path for the wipe; a refused column is remembered and fails the
            // build at the end instead of being silently skipped.
            failed++;
        }
        clearIndex++;
        if (clearIndex >= CLEAR_COLUMNS) {
            phase = Phase.PLACE;
        }
    }

    private void placeOne(Sink sink) {
        if (slotIndex < plan.slots().size()) {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            PubbMapPlan.Slot slot = plan.slots().get(slotIndex++);
            if (attempt(sink, slot)) {
                placed++;
            } else {
                retry.add(slot);
            }
            // No trailing wait: once the pass is over the build goes straight to the carve.
            cooldown = slotIndex < plan.slots().size() || !retry.isEmpty() ? PLACE_INTERVAL_TICKS : 0;
            return;
        }
        if (!retry.isEmpty()) {
            // The legacy retry queue is drained one entry per tick and each slot is retried once.
            PubbMapPlan.Slot slot = retry.remove(0);
            retried++;
            if (attempt(sink, slot)) {
                placed++;
            } else {
                failed++;
            }
            return;
        }
        if (failed > 0) {
            phase = Phase.FAILED;
            return;
        }
        carveIndex = 0;
        phase = Phase.CARVE;
    }

    /** Places one module and, on success, its fill and indoor points; the legacy after_place. */
    private boolean attempt(Sink sink, PubbMapPlan.Slot slot) {
        if (!sink.placeSlot(slot)) {
            return false;
        }
        if (!sink.fillModule(slot)) {
            return false;
        }
        List<PubbIndoorPoints.Point> points = PubbIndoorPoints.forModule(slot.moduleId());
        if (!points.isEmpty()) {
            sink.spawnIndoorPoints(slot, points);
        }
        return true;
    }

    private void carveOne(Sink sink) {
        while (carveIndex < plan.slots().size() && !plan.slots().get(carveIndex).pit()) {
            carveIndex++;
        }
        if (carveIndex >= plan.slots().size()) {
            phase = failed > 0 ? Phase.FAILED : Phase.DONE;
            return;
        }
        PubbMapPlan.Slot slot = plan.slots().get(carveIndex++);
        if (!sink.carve(slot)) {
            failed++;
        }
    }

    /** Where the build is right now. */
    public Phase phase() {
        return phase;
    }

    /** Whether the build finished successfully. */
    public boolean done() {
        return phase == Phase.DONE;
    }

    /** Whether the build gave up. */
    public boolean failed() {
        return phase == Phase.FAILED;
    }

    /** Server ticks spent so far. */
    public int ticks() {
        return ticks;
    }

    /** Columns cleared so far. */
    public int clearedColumns() {
        return clearIndex;
    }

    /** Modules that landed, first attempt or retry. */
    public int placedSlots() {
        return placed;
    }

    /** Retries attempted so far. */
    public int retriedSlots() {
        return retried;
    }

    /** Slots or columns that failed for good. */
    public int failedSlots() {
        return failed;
    }

    /** The plan this build executes. */
    public PubbMapPlan plan() {
        return plan;
    }

    /** One log line with the phase and every counter. */
    public String describe() {
        return String.format("phase=%s tick=%d clear=%d/%d placed=%d/%d retried=%d failed=%d",
                phase, ticks, clearIndex, CLEAR_COLUMNS, placed, plan.slots().size(), retried, failed);
    }
}
