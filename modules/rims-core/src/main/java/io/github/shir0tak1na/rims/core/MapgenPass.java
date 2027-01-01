package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The {@code mapgen v0} state machine: one pass over the layout slots against a {@link TemplateSource}.
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>previous report is {@link MapgenState#BUILT} and this is not a rebuild: return that same
 *       report without touching the world - the one honest idempotency case;</li>
 *   <li>previous report is {@link MapgenState#DEGRADED}: retry only the slots that failed, record
 *       every slot that was already placed as {@link SlotOutcome.Status#SKIPPED_ALREADY_PLACED} and
 *       leave it untouched;</li>
 *   <li>previous report is {@link MapgenState#REBUILD_REQUIRED}: return it without touching the
 *       world - a slot that failed while writing may have left part of its template behind, so a
 *       plain retry cannot make the arena truthful. Only a rebuild replays every slot;</li>
 *   <li>rebuild: ignore the previous report and replay every slot, overwriting whatever is already
 *       in the world;</li>
 *   <li>a pass whose slots all settled (placed or skipped) is {@link MapgenState#BUILT}, anything
 *       else is {@link MapgenState#DEGRADED}.</li>
 * </ul>
 *
 * <h2>Failure isolation</h2>
 * <p>Resolve, load, size and place all run inside the same per-slot {@code try}. A
 * {@link RuntimeException} from any of them becomes one failed {@link SlotOutcome} carrying the
 * stage it failed at, and the loop continues with the remaining slots, so one broken template never
 * takes the other three down with it. Only {@code RuntimeException} is caught: an {@link Error} is
 * not a template problem and must still propagate.</p>
 *
 * <p>Pure Java and stateless: the service owns the remembered report. That split is what lets a
 * unit test drive the whole retry/skip/rebuild matrix with fake templates and no Minecraft server.</p>
 */
final class MapgenPass {
    private MapgenPass() {
    }

    /**
     * Runs one pass over {@code slots} and returns its report.
     *
     * @param tick server tick the pass started at, {@code 0} when no server was attached
     * @param slots the layout slots, in placement order
     * @param source the resolved templates, production or fake
     * @param previous the report of the last pass of this server run, {@code null} before the first
     * @param rebuild whether to replay every slot regardless of {@code previous}
     * @return the report of this pass, or {@code previous} itself when it is already
     *         {@link MapgenState#BUILT} and no rebuild was requested
     */
    static BuildReport run(long tick, List<RimsMapgenLayout.Slot> slots, TemplateSource source,
            BuildReport previous, boolean rebuild) {
        if (previous != null && !rebuild && previous.state() == MapgenState.BUILT) {
            return previous;
        }
        if (previous != null && !rebuild && previous.state() == MapgenState.REBUILD_REQUIRED) {
            // A slot failed while writing, so the arena may hold part of that template. Retrying it
            // would place the template into its own leftovers, and skipping it would report a map
            // that is not the one in the world: only a rebuild can make the state truthful (A-04).
            return previous;
        }
        List<SlotOutcome> outcomes = new ArrayList<>(slots.size());
        for (RimsMapgenLayout.Slot slot : slots) {
            SlotOutcome settled = rebuild || previous == null
                    ? null
                    : settledBefore(previous, slot.templateId());
            outcomes.add(settled == null
                    ? attempt(slot, source)
                    : SlotOutcome.skipped(slot.templateId(), settled.size()));
        }
        return new BuildReport(tick, outcomes);
    }

    /**
     * The earlier outcome of a slot that is already in the world, or {@code null} when this pass
     * must attempt it.
     *
     * <p>A template id that the layout no longer contains is ignored: the layout is fixed in
     * practice, and a stale id must not make the pass skip a slot it should place.</p>
     */
    private static SlotOutcome settledBefore(BuildReport previous, String templateId) {
        for (SlotOutcome outcome : previous.slots()) {
            if (outcome.templateId().equals(templateId) && outcome.settled()) {
                return outcome;
            }
        }
        return null;
    }

    /**
     * Attempts one slot, turning every non-fatal problem into a failed outcome with its stage.
     *
     * <p>The mutable {@code stage} local is the point of the whole method: it is advanced just before
     * each Minecraft-facing call, so the {@code catch} can report where the slot actually stopped.</p>
     */
    private static SlotOutcome attempt(RimsMapgenLayout.Slot slot, TemplateSource source) {
        String templateId = slot.templateId();
        SlotOutcome.Stage stage = SlotOutcome.Stage.RESOLVE;
        TemplateSize size = TemplateSize.ZERO;
        try {
            Optional<LoadedTemplate> found = source.load(templateId);
            if (found.isEmpty()) {
                return SlotOutcome.failed(templateId, SlotOutcome.Stage.LOAD,
                        "template not found", size);
            }
            LoadedTemplate template = found.get();
            stage = SlotOutcome.Stage.SIZE;
            size = template.size();
            stage = SlotOutcome.Stage.PLACE;
            if (!template.place(slot.x(), slot.y(), slot.z())) {
                return SlotOutcome.failed(templateId, SlotOutcome.Stage.PLACE,
                        "placement refused", size);
            }
            return SlotOutcome.placed(templateId, size);
        } catch (RuntimeException failure) {
            // One broken template must not take the other three down with it.
            return SlotOutcome.failed(templateId, stage, failure.toString(), size);
        }
    }
}
