package io.github.shir0tak1na.rims.core;

import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@code mapgen v0}: place the four legacy colour templates into {@code rims:arena} in one pass.
 *
 * <h2>What this slice does</h2>
 * <p>The legacy datapack spread its map over 25 asynchronous steps and carved and filled the terrain
 * between them. This slice is the first cut of neither: it asks the server's structure template
 * manager for {@code rims:blue}, {@code rims:green}, {@code rims:red} and {@code rims:yellow} - the
 * frozen {@code _legacy/world_pubb_structure/*.nbt} files, byte-identical, shipped under
 * {@code data/rims/structure/} - and drops each of them at the fixed {@link RimsMapgenLayout} slot.
 * No tick chain, no carve/fill module: one synchronous pass, one {@link BuildReport}.</p>
 *
 * <h2>State machine</h2>
 * <p>The service remembers the last report of the run, and {@link MapgenState} decides what the next
 * call does:</p>
 * <ul>
 *   <li>no report yet ({@link MapgenState#IDLE}): place every slot;</li>
 *   <li>{@link MapgenState#BUILT} and a plain {@link #build(ServerLevel)}: return that same report
 *       and touch nothing - a complete map is the one honest idempotency case;</li>
 *   <li>{@link MapgenState#DEGRADED} and a plain {@link #build(ServerLevel)}: <strong>retry</strong>.
 *       Only the slots that failed are attempted again; every slot that already landed is recorded
 *       as {@link SlotOutcome.Status#SKIPPED_ALREADY_PLACED} and is not placed twice. This is the
 *       fix for the first cut, where any remembered report - including a three-of-four failure -
 *       was returned forever and a restored template could never be picked up;</li>
 *   <li>{@link #rebuild(ServerLevel)}: replay every slot, ignoring the previous outcomes. This
 *       <strong>overwrites structures that are already in the world</strong> and is the recovery
 *       path for a slot that failed at {@link SlotOutcome.Stage#PLACE}, where a partial structure
 *       may have been left behind;</li>
 *   <li>{@code SERVER_STARTED} calls {@link #forgetLastBuild()} so a new run starts at
 *       {@link MapgenState#IDLE}.</li>
 * </ul>
 *
 * <h2>Failure policy</h2>
 * <p>Neither a missing template nor a failed placement throws: each slot becomes one failed
 * {@link SlotOutcome} naming the stage it failed at, the remaining slots are still attempted, and
 * the command reports the ids that did not land. The pass itself lives in {@link MapgenPass}, which
 * is pure Java and runs against a {@link TemplateSource}, so the whole retry/skip/rebuild matrix is
 * covered by unit tests with fake templates.</p>
 *
 * <h2>Threading</h2>
 * <p>Every method runs on the server thread: {@link #build(ServerLevel)} and
 * {@link #rebuild(ServerLevel)} are called from the {@code /pubbgame build} /
 * {@code /pubbgame rebuild} handlers.</p>
 */
final class RimsMapgenService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Report of the most recent pass; {@code null} means {@link MapgenState#IDLE}. */
    private static BuildReport lastBuild;

    private RimsMapgenService() {
    }

    /**
     * Places whatever the remembered report says is still missing, or returns the report of a
     * complete map.
     *
     * <p>After {@link MapgenState#DEGRADED} this retries exactly the failed slots: the slots that
     * already landed are skipped, never placed again. After {@link MapgenState#BUILT} it returns the
     * same report without writing a block.</p>
     *
     * @param arena the loaded arena level
     * @return the report of the pass that produced the current world state, never {@code null}
     */
    static BuildReport build(ServerLevel arena) {
        return run(arena, false);
    }

    /**
     * Places every slot again, replacing the remembered report.
     *
     * <p>The forced counterpart of {@link #build(ServerLevel)}: same work, no idempotency check and
     * no skip of already placed slots. <strong>It overwrites structures that are already in the
     * arena</strong>, so it is the explicit recovery path rather than something a repeated build
     * does implicitly.</p>
     *
     * @param arena the loaded arena level
     * @return the report of this pass, never {@code null}
     */
    static BuildReport rebuild(ServerLevel arena) {
        return run(arena, true);
    }

    /** The most recent pass of this server run, empty while the state is {@link MapgenState#IDLE}. */
    static Optional<BuildReport> lastBuild() {
        return Optional.ofNullable(lastBuild);
    }

    /** Forgets the previous server run's pass; called from {@code SERVER_STARTED}. */
    static void forgetLastBuild() {
        lastBuild = null;
    }

    /**
     * Runs one pass through {@link MapgenPass} and remembers its report.
     *
     * @param arena the loaded arena level
     * @param rebuild whether to replay every slot regardless of the previous report
     * @return the report of this pass, or the previous one when it is already complete
     */
    private static BuildReport run(ServerLevel arena, boolean rebuild) {
        MinecraftServer server = arena.getServer();
        long tick = server == null ? 0L : server.getTickCount();
        BuildReport previous = lastBuild;
        BuildReport report = MapgenPass.run(tick, RimsMapgenLayout.slots(),
                StructurePlacer.forArena(arena), previous, rebuild);
        if (report == previous) {
            if (report.state() == MapgenState.REBUILD_REQUIRED) {
                // A slot failed while writing: the arena may hold part of that template.
                LOGGER.warn("[RIMS] mapgen v0: the arena may hold part of {} (a slot failed while"
                        + " writing); a plain build refuses to retry it - run /pubbgame rebuild",
                        report.dirtyTemplateIds());
                return report;
            }
            // A complete map: no slot was attempted and the arena was not touched.
            LOGGER.info("[RIMS] mapgen v0: already built at tick {}; returning that report "
                    + "without touching the arena (use rebuild to place again)", report.tick());
            return report;
        }
        lastBuild = report;
        LOGGER.info("[RIMS] mapgen v0 at tick {}: state={} placed={}/{} skipped={} "
                + "failed={} blocks={} at y={}",
                tick, report.state().label(), report.placedCount(), report.requested(),
                report.skippedCount(), report.failedCount(), report.blocksTotal(),
                RimsMapgenLayout.PLACEMENT_Y);
        for (SlotOutcome outcome : report.slots()) {
            LOGGER.info("[RIMS] mapgen v0 slot: {}", outcome.describe());
        }
        if (!report.built()) {
            LOGGER.warn("[RIMS] mapgen v0 incomplete: {} template(s) did not settle: {}; {}",
                    report.failedCount(), report.failedTemplateIds(),
                    report.rebuildRequired()
                            ? "a slot failed while writing, so run /pubbgame rebuild"
                            : "a plain build retries only these slots");
        }
        return report;
    }
}
