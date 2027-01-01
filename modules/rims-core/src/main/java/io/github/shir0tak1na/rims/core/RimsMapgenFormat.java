package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure formatting of the {@code mapgen v0} feedback and log lines, split out so the operator-visible
 * wording is locked by a plain unit test instead of a command invocation.
 *
 * <p>Every method returns one complete chat line including the {@code [RIMS] } prefix; the command
 * and the logger send them verbatim.</p>
 */
final class RimsMapgenFormat {
    private static final String PREFIX = "[RIMS] ";

    private RimsMapgenFormat() {
    }

    /**
     * {@code /pubbgame build} (and {@code rebuild}) feedback: state, counters and the volume this
     * pass wrote.
     *
     * <p>Shape: {@code [RIMS] mapgen: state=built placed=4 skipped=0 failed=0 blocks=300}.
     * {@code placed} counts the slots this pass wrote, {@code skipped} the slots an earlier pass
     * wrote and this pass left alone, and {@code blocks} the volume of the {@code placed} slots
     * only. A retry after a partial pass therefore reads
     * {@code state=built placed=1 skipped=3 failed=0 blocks=75}: the operator sees at a glance that
     * one template was placed and three were already there.</p>
     *
     * @param report the finished pass, never {@code null}
     */
    static String builtLine(BuildReport report) {
        return PREFIX + "mapgen: state=" + report.state().label()
                + " placed=" + report.placedCount()
                + " skipped=" + report.skippedCount()
                + " failed=" + report.failedCount()
                + " blocks=" + report.blocksTotal();
    }

    /**
     * One line per failed slot naming the id, the stage and the reason, in placement order; empty
     * when every slot settled.
     *
     * <p>Shape: {@code [RIMS] mapgen: failed rims:green stage=load message=template not found}. The
     * stage is what tells the operator whether the slot could have touched the world:
     * {@code resolve}, {@code load} and {@code size} never do, while {@code place} may have written
     * part of the template and is the case {@code /pubbgame rebuild} exists for.</p>
     *
     * @param report the finished pass, never {@code null}
     */
    static List<String> failureLines(BuildReport report) {
        List<String> lines = new ArrayList<>();
        for (SlotOutcome outcome : report.failedOutcomes()) {
            lines.add(PREFIX + "mapgen: failed " + outcome.templateId()
                    + " stage=" + outcome.stage().label()
                    + " message=" + outcome.message());
        }
        return List.copyOf(lines);
    }

    /**
     * The {@code mapgen} half of {@code /pubbgame status}: the state and how much of the map is in
     * the arena.
     *
     * <p>Shape: {@code [RIMS] pubbgame mapgen=idle (0/4)}, {@code ... mapgen=built (4/4)} or
     * {@code ... mapgen=degraded (3/4)}. The numerator counts the slots that are in the world -
     * placed by the last pass or skipped because an earlier pass placed them - so a completed map
     * always reads {@code (4/4)} regardless of how many slots the last retry had to redo. The
     * denominator is the layout size, not a literal four.</p>
     *
     * @param report the last pass of this server run, {@code null} while the state is
     *        {@link MapgenState#IDLE}
     */
    static String statusLine(BuildReport report) {
        String label = report == null ? MapgenState.IDLE.label() : report.state().label();
        String counters = report == null
                ? "0/" + RimsMapgenLayout.slots().size()
                : report.settledCount() + "/" + report.requested();
        return PREFIX + "pubbgame mapgen=" + label + " (" + counters + ")";
    }

    /** Feedback of {@code /pubbgame build} when {@code rims:arena} is not loaded. */
    static String arenaMissing() {
        return PREFIX + "mapgen v0: " + RimsArenaPlacement.ARENA_DIMENSION_ID
                + " 未加载，未摆放任何模板。";
    }
}
