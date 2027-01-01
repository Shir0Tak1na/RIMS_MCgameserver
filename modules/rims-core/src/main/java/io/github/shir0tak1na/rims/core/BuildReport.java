package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Outcome of one {@code mapgen v0} pass: one {@link SlotOutcome} per layout slot plus the counters
 * and the state derived from them.
 *
 * <p>{@link RimsMapgenService#build(net.minecraft.server.level.ServerLevel)} returns one and
 * remembers it for {@code /pubbgame status}, for the retry decision of the next call and for the
 * idempotent answer of a second call after a complete pass. An operator therefore sees the same
 * counters in chat that the log recorded.</p>
 *
 * <h2>What the counters mean</h2>
 * <ul>
 *   <li>{@link #placedCount()} - slots this pass wrote;</li>
 *   <li>{@link #skippedCount()} - slots an earlier pass wrote and this pass left untouched;</li>
 *   <li>{@link #failedCount()} - slots this pass could not write;</li>
 *   <li>{@link #blocksTotal()} - volume of the slots this pass actually placed, so a retry that
 *       places one template reports that one template's volume, not the whole arena;</li>
 *   <li>{@link #state()} - {@link MapgenState#BUILT} when every slot settled, otherwise
 *       {@link MapgenState#DEGRADED}.</li>
 * </ul>
 *
 * <p>Immutable: the outcomes are copied and a report is never updated after the pass ended. Pure
 * Java: no Minecraft type is imported, so a unit test can build any report it needs.</p>
 *
 * @param tick server tick the pass ran at, {@code 0} when no server was attached
 * @param slots one outcome per requested slot, in placement order
 */
record BuildReport(long tick, List<SlotOutcome> slots) {
    BuildReport {
        if (tick < 0L) {
            throw new IllegalArgumentException("tick must not be negative, got " + tick);
        }
        if (slots == null) {
            throw new IllegalArgumentException("slots must not be null");
        }
        slots = List.copyOf(slots);
    }

    /** How many slots were requested, i.e. the denominator of {@code placed=<n>/<requested>}. */
    int requested() {
        return slots.size();
    }

    /** How many slots this pass wrote into the world. */
    int placedCount() {
        int placed = 0;
        for (SlotOutcome outcome : slots) {
            if (outcome.placed()) {
                placed++;
            }
        }
        return placed;
    }

    /** How many slots an earlier pass wrote and this pass left untouched. */
    int skippedCount() {
        int skipped = 0;
        for (SlotOutcome outcome : slots) {
            if (outcome.skipped()) {
                skipped++;
            }
        }
        return skipped;
    }

    /** How many slots this pass could not write, at whatever stage they failed. */
    int failedCount() {
        return requested() - placedCount() - skippedCount();
    }

    /** How many slots are in the world now: placed by this pass plus already placed earlier. */
    int settledCount() {
        return placedCount() + skippedCount();
    }

    /**
     * Summed volume of the templates this pass placed, {@code 0} when none landed.
     *
     * <p>Skipped slots are excluded on purpose: their blocks were counted by the pass that placed
     * them, and counting them again would make a one-slot retry look like a four-slot pass.</p>
     */
    int blocksTotal() {
        int blocks = 0;
        for (SlotOutcome outcome : slots) {
            if (outcome.placed()) {
                blocks += outcome.size().volume();
            }
        }
        return blocks;
    }

    /** {@link MapgenState#BUILT} when every slot settled, else {@link MapgenState#DEGRADED}. */
    MapgenState state() {
        return failedCount() == 0 ? MapgenState.BUILT : MapgenState.DEGRADED;
    }

    /** Whether the arena now holds every requested template. */
    boolean built() {
        return state() == MapgenState.BUILT;
    }

    /** The failed slots, in placement order; empty when all of them settled. */
    List<SlotOutcome> failedOutcomes() {
        List<SlotOutcome> failed = new ArrayList<>();
        for (SlotOutcome outcome : slots) {
            if (outcome.failed()) {
                failed.add(outcome);
            }
        }
        return List.copyOf(failed);
    }

    /** Registry ids of the slots that did not settle, in placement order. */
    List<String> failedTemplateIds() {
        List<String> ids = new ArrayList<>();
        for (SlotOutcome outcome : failedOutcomes()) {
            ids.add(outcome.templateId());
        }
        return List.copyOf(ids);
    }
}
