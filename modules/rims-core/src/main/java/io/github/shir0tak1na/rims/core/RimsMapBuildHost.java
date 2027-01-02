package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.map.PubbMapBuild;
import io.github.shir0tak1na.rims.games.pubb.map.PubbMapModules;
import io.github.shir0tak1na.rims.games.pubb.map.PubbMapPlan;
import io.github.shir0tak1na.rims.games.pubb.runtime.PubbMapWorldSink;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owns the map build of the current server run: one plan, one tick-budgeted build, one arena sink.
 *
 * <h2>Lifecycle</h2>
 * <p>Started by {@code /pubbgame map [seed]}, advanced by the server tick hook, dropped when it
 * finishes, fails, is cancelled or the server stops. The build writes to {@code rims:arena} only, and
 * the sink is created from the arena level of this run, so a reloaded server can never continue the
 * previous one's map.</p>
 *
 * <h2>Progress</h2>
 * <p>Every {@link #PROGRESS_LOG_INTERVAL} ticks the current counters go to the log; completion and
 * failure are logged once and announced in chat by the command layer.</p>
 */
final class RimsMapBuildHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Ticks between two progress log lines. */
    static final int PROGRESS_LOG_INTERVAL = 100;

    private static PubbMapBuild build;
    private static PubbMapWorldSink sink;
    private static long seed;

    private RimsMapBuildHost() {
    }

    /**
     * Starts a map build on the current arena.
     *
     * @param server the running server
     * @param seed the plan seed
     * @return the build that was started, or empty when the arena is not loaded
     * @throws NullPointerException when {@code server} is {@code null}
     */
    static Optional<PubbMapBuild> start(MinecraftServer server, long seed) {
        Objects.requireNonNull(server, "server");
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return Optional.empty();
        }
        PubbMapBuild started = PubbMapBuild.start(
                PubbMapPlan.generate(seed, PubbMapModules.legacy(), false));
        build = started;
        sink = new PubbMapWorldSink(arena.get());
        RimsMapBuildHost.seed = seed;
        LOGGER.info("[RIMS] map build started: seed={} {} ", seed, started.plan().describe());
        return Optional.of(started);
    }

    /** Whether a build is running right now. */
    static boolean active() {
        return build != null && !build.done() && !build.failed();
    }

    /** The current build, empty when none ever started or it was dropped. */
    static Optional<PubbMapBuild> current() {
        return Optional.ofNullable(build);
    }

    /** The seed of the current build, {@code 0} when none. */
    static long seed() {
        return seed;
    }

    /**
     * Advances the build by one tick and reports the transition it just made.
     *
     * @param server the running server
     * @return a line to log when the build just finished or failed, empty otherwise
     * @throws NullPointerException when {@code server} is {@code null}
     */
    static Optional<String> tick(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        if (!active()) {
            return Optional.empty();
        }
        build.tick(sink);
        if (build.ticks() % PROGRESS_LOG_INTERVAL == 0) {
            LOGGER.info("[RIMS] map build: {}", build.describe());
        }
        if (build.done()) {
            String line = "map build finished: seed=" + seed + " " + build.describe();
            LOGGER.info("[RIMS] {}", line);
            return Optional.of(line);
        }
        if (build.failed()) {
            String line = "map build failed: seed=" + seed + " " + build.describe();
            LOGGER.warn("[RIMS] {}", line);
            return Optional.of(line);
        }
        return Optional.empty();
    }

    /**
     * Drops the current build, running or not.
     *
     * @return {@code true} when a build was dropped
     */
    static boolean cancel() {
        boolean had = build != null;
        build = null;
        sink = null;
        return had;
    }

    /** {@code seed=.. phase=.. tick=..} for {@code /pubbgame mapstatus}, or a not-active line. */
    static String status() {
        if (build == null) {
            return "map build: none";
        }
        return "map build: seed=" + seed + " " + build.describe();
    }
}
