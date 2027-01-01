package io.github.shir0tak1na.rims.core;

import java.util.Optional;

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
     * {@code /pubbgame build} feedback: how many of the four templates landed, the volume they cover
     * and the height they were placed at.
     *
     * <p>Shape: {@code [RIMS] mapgen v0: placed=4/4 blocks=300 at y=64}. The denominator is the
     * number of requested slots, not the literal {@code 4}, so the line stays truthful if the layout
     * ever grows a slot.</p>
     *
     * @param report the finished pass, never {@code null}
     */
    static String builtLine(BuildReport report) {
        return PREFIX + "mapgen v0: placed=" + report.placedCount() + "/" + report.requested()
                + " blocks=" + report.blocksTotal() + " at y=" + RimsMapgenLayout.PLACEMENT_Y;
    }

    /**
     * The follow-up line that names the templates which did not land, or empty when all of them did.
     *
     * <p>A missing template is a warning, not a failed command, so this second line only appears when
     * something is actually wrong. The ids keep their namespace ({@code rims:blue}) because that is
     * the id the operator would look for in {@code data/rims/structure/}.</p>
     *
     * @param report the finished pass, never {@code null}
     */
    static Optional<String> failureLine(BuildReport report) {
        if (report.failedCount() == 0) {
            return Optional.empty();
        }
        return Optional.of(PREFIX + "mapgen v0: failed=" + report.failedCount()
                + " missing=" + String.join(",", report.failedTemplateIds()));
    }

    /**
     * The {@code mapgen} half of {@code /pubbgame status}: whether this server run has built the map,
     * and at which tick.
     *
     * <p>{@code mapgen=idle} before the first build; {@code mapgen=built @tick=<n>} after it. The
     * tick comes from the remembered report, so the value never changes between two status calls of
     * the same run unless the map is rebuilt.</p>
     *
     * @param report the last pass of this server run, {@code null} before the first one
     */
    static String statusLine(BuildReport report) {
        if (report == null) {
            return PREFIX + "pubbgame mapgen=idle";
        }
        return PREFIX + "pubbgame mapgen=built @tick=" + report.tick();
    }

    /** Feedback of {@code /pubbgame build} when {@code rims:arena} is not loaded. */
    static String arenaMissing() {
        return PREFIX + "mapgen v0: " + RimsArenaPlacement.ARENA_DIMENSION_ID
                + " 未加载，未摆放任何模板。";
    }
}
