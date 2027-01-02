package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.zone.PubbZoneDamage;
import io.github.shir0tak1na.rims.games.pubb.zone.PubbZonePlan;
import io.github.shir0tak1na.rims.games.pubb.zone.PubbZoneRun;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the zone of one server run: the timeline, the out-of-zone damage and the particle ring.
 *
 * <p>The timeline ({@link PubbZoneRun}) and the damage model ({@link PubbZoneDamage}) are pure; this
 * host is the only place that touches players - it asks each one's position, applies the damage the
 * model returned, and redraws the ring every {@link #REDRAW_INTERVAL_TICKS} ticks.</p>
 *
 * <p>Lifecycle mirrors the map build: started by {@code /pubbgame zone}, advanced by the server tick,
 * dropped on {@code /pubbgame zonestop}, when the run finishes, or when the server stops.</p>
 */
final class RimsZoneHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Ticks between two particle redraws; the legacy player display ran every ten ticks. */
    static final int REDRAW_INTERVAL_TICKS = 10;

    private static PubbZoneRun run;
    private static final PubbZoneDamage DAMAGE = new PubbZoneDamage();
    private static int ticksSinceRedraw;

    private RimsZoneHost() {
    }

    /**
     * Starts a zone run on the current arena.
     *
     * @param server the running server
     * @param seed the planning seed; also picks the anchor
     * @return the run that started, empty when the arena is not loaded
     * @throws NullPointerException when {@code server} is {@code null}
     */
    static Optional<PubbZoneRun> start(MinecraftServer server, long seed) {
        Objects.requireNonNull(server, "server");
        if (RimsArenaService.arena(server).isEmpty()) {
            return Optional.empty();
        }
        Random random = new Random(seed);
        int anchorX = PubbZonePlan.MAP_MIN + random.nextInt(PubbZonePlan.MAP_SIZE);
        int anchorZ = PubbZonePlan.MAP_MIN + random.nextInt(PubbZonePlan.MAP_SIZE);
        DAMAGE.clear();
        ticksSinceRedraw = 0;
        run = PubbZoneRun.start(anchorX, anchorZ, seed);
        LOGGER.info("[RIMS] zone started: anchor={},{} seed={}", anchorX, anchorZ, seed);
        return Optional.of(run);
    }

    /** Whether a zone is running right now. */
    static boolean active() {
        return run != null && !run.finished();
    }

    /** The current run, empty when none. */
    static Optional<PubbZoneRun> current() {
        return Optional.ofNullable(run);
    }

    /**
     * Advances the zone one tick and applies the out-of-zone damage.
     *
     * @param server the running server
     * @throws NullPointerException when {@code server} is {@code null}
     */
    static void tick(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        if (!active()) {
            return;
        }
        PubbZoneRun current = run;
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return;
        }
        current.tick();
        ServerLevel level = arena.get();
        PubbZonePlan.Ring ring = current.ring();
        for (ServerPlayer player : level.players()) {
            int blockX = (int) Math.floor(player.getX());
            int blockZ = (int) Math.floor(player.getZ());
            boolean outside = !ring.containsBlock(blockX, blockZ);
            double damage = DAMAGE.observe(player.getUUID(), outside,
                    ring.distanceBeyond(player.getX(), player.getZ()), current.tier());
            if (damage > 0.0D) {
                player.hurtServer(level, level.damageSources().magic(), (float) damage);
            }
        }
        if (++ticksSinceRedraw >= REDRAW_INTERVAL_TICKS) {
            ticksSinceRedraw = 0;
            PubbZoneVisual.draw(level, ring, PubbZoneVisual.Style.CURRENT);
            if (current.phase() == PubbZoneRun.Phase.SHRINK) {
                PubbZoneVisual.draw(level, current.target(), PubbZoneVisual.Style.TARGET);
            }
        }
        if (current.finished()) {
            LOGGER.info("[RIMS] zone finished: the deathmatch ring closed");
            run = null;
            DAMAGE.clear();
        }
    }

    /**
     * Drops the current zone.
     *
     * @return {@code true} when a zone was running
     */
    static boolean stop() {
        boolean had = run != null;
        run = null;
        DAMAGE.clear();
        return had;
    }

    /** {@code tier=.. phase=.. left=.. size=..} for the status line. */
    static String status() {
        if (run == null) {
            return "zone: none";
        }
        return "zone: tier=" + run.tier() + " phase=" + run.phase() + " left=" + run.ticksLeft()
                + " size=" + run.ring().sizeBlocks();
    }
}
