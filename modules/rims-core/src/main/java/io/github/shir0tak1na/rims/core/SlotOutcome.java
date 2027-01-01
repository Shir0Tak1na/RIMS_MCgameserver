package io.github.shir0tak1na.rims.core;

import java.util.Locale;

/**
 * Outcome of one layout slot in one {@code mapgen v0} pass.
 *
 * <h2>Status and stage are different questions</h2>
 * <p>{@link Status} answers "is this slot in the world now?" and {@link Stage} answers "where did a
 * failed slot give up?". Keeping both is what makes a retry safe: only a {@link Status#FAILED} slot
 * is attempted again, and the stage tells the operator whether a failed slot could have left a
 * partial side effect behind. A failure at {@link Stage#RESOLVE}, {@link Stage#LOAD} or
 * {@link Stage#SIZE} never reached the world; a failure at {@link Stage#PLACE} may have written part
 * of the template before throwing, which is why {@link #rebuild()} of the service exists.</p>
 *
 * <p>{@link Status#SKIPPED_ALREADY_PLACED} is the retry bookkeeping: the slot already landed in an
 * earlier pass, so this pass must not place it a second time. It is still in the world, so it counts
 * towards a {@link MapgenState#BUILT} report.</p>
 *
 * <p>Immutable. Pure Java: no Minecraft type is imported.</p>
 *
 * @param templateId registry id of the slot, for example {@code rims:blue}
 * @param status what this pass did with the slot
 * @param stage stage the slot failed at, {@link Stage#NONE} when it did not fail
 * @param size template size read for the slot, {@link TemplateSize#ZERO} while unknown
 * @param message why the slot failed, {@code null} unless the status is {@link Status#FAILED}
 */
record SlotOutcome(String templateId, Status status, Stage stage, TemplateSize size, String message) {
    /** What one pass did with one slot. */
    enum Status {
        /** This pass wrote the template into the world. */
        PLACED,

        /** This pass could not write the template; the next plain build retries this slot only. */
        FAILED,

        /** An earlier pass placed the template and it is still there; this pass left it untouched. */
        SKIPPED_ALREADY_PLACED
    }

    /** How far a slot got before it failed; {@link #NONE} for a slot that did not fail. */
    enum Stage {
        /** Parsing the id or asking the structure manager for the template. */
        RESOLVE,

        /** The id resolved, but no such template is registered. */
        LOAD,

        /** The template was found, but its size could not be read. */
        SIZE,

        /** The template was read, but writing it into the world refused or threw. */
        PLACE,

        /** The slot did not fail; no stage applies. */
        NONE;

        /** Lower-case label of the command feedback, for example {@code resolve}. */
        String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    SlotOutcome {
        if (templateId == null || templateId.isBlank()) {
            throw new IllegalArgumentException("templateId must not be blank");
        }
        if (status == null) {
            throw new IllegalArgumentException("status must not be null");
        }
        if (stage == null) {
            throw new IllegalArgumentException("stage must not be null");
        }
        if (size == null) {
            throw new IllegalArgumentException("size must not be null");
        }
        if (status == Status.FAILED) {
            if (stage == Stage.NONE) {
                throw new IllegalArgumentException("a failed slot must name the stage it failed at");
            }
            if (message == null || message.isBlank()) {
                throw new IllegalArgumentException("a failed slot must say why it failed");
            }
        } else {
            if (stage != Stage.NONE) {
                throw new IllegalArgumentException("only a failed slot has a stage, got " + stage);
            }
            if (message != null) {
                throw new IllegalArgumentException("only a failed slot has a message, got " + message);
            }
        }
    }

    /** A slot this pass placed. */
    static SlotOutcome placed(String templateId, TemplateSize size) {
        return new SlotOutcome(templateId, Status.PLACED, Stage.NONE, size, null);
    }

    /** A slot an earlier pass placed and this pass left untouched. */
    static SlotOutcome skipped(String templateId, TemplateSize size) {
        return new SlotOutcome(templateId, Status.SKIPPED_ALREADY_PLACED, Stage.NONE, size, null);
    }

    /** A slot this pass could not place, at the stage it gave up. */
    static SlotOutcome failed(String templateId, Stage stage, String message, TemplateSize size) {
        return new SlotOutcome(templateId, Status.FAILED, stage, size, message);
    }

    /** Whether this pass wrote the template. */
    boolean placed() {
        return status == Status.PLACED;
    }

    /** Whether an earlier pass placed the template and this pass left it alone. */
    boolean skipped() {
        return status == Status.SKIPPED_ALREADY_PLACED;
    }

    /** Whether this pass could not place the template. */
    boolean failed() {
        return status == Status.FAILED;
    }

    /** Whether the template is in the world: placed now or already placed earlier. */
    boolean settled() {
        return status != Status.FAILED;
    }

    /**
     * Whether this failure could have left part of the template in the world.
     *
     * <p>A {@link Stage#PLACE} failure is the ambiguous one: the placer was already writing when it
     * refused or threw, so blocks may be there while the slot still counts as failed. The arena is
     * then dirty for that slot and only {@code /pubbgame rebuild} - which replays every slot and
     * overwrites - makes the state trustworthy again. A failure at {@link Stage#RESOLVE},
     * {@link Stage#LOAD} or {@link Stage#SIZE} never reached the world, so a plain retry of those is
     * safe and stays allowed.</p>
     *
     * @return {@code true} only for a failed slot that failed while placing
     */
    boolean dirty() {
        return failed() && stage == Stage.PLACE;
    }

    /** {@code rims:blue status=placed size=5x3x5} or {@code ... status=failed stage=load ...}. */
    String describe() {
        String shape = templateId + " status=" + status.name().toLowerCase(Locale.ROOT)
                + " size=" + size.describe();
        return status == Status.FAILED
                ? shape + " stage=" + stage.label() + " message=" + message
                : shape;
    }
}
