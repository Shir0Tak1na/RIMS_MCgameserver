package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchAlert;
import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.schedule.TickReport;
import io.github.shir0tak1na.rims.api.schedule.TickScheduler;
import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod-side replacement for the legacy {@code #minecraft:tick} datapack chain.
 *
 * <p>The frozen datapack called thirteen {@code function} chains from the tick function tag. The
 * Mod now owns that loop: {@link #withLegacyChains()} mounts the same ids, in the same order, on a
 * {@link TickScheduler} at interval {@code 1} and phase {@code 0}, and the composition root drives
 * {@link #advance()} from {@code ServerTickEvents.END_SERVER_TICK}.</p>
 *
 * <p>Every chain counts its invocations and logs at {@code DEBUG} level. The {@code pubb:game/flow}
 * chain is no longer just a counter: its task body calls {@link MatchFlow#tick()}, the pure-Java port
 * of the legacy watchdog, and every alert it returns is logged at {@code WARN} and remembered for
 * {@code /pubbflow}. The remaining chains keep counting until their gameplay is migrated into the
 * owning game module; the ids stay stable so the migration is a mechanical replacement of the task
 * bodies.</p>
 *
 * <p>All methods must be called from the server thread.</p>
 */
public final class RimsTickHost {
    /** Legacy {@code data/rims/function/tick.mcfunction} order, preserved verbatim. */
    public static final List<String> CHAIN_IDS = List.of(
            "rims:signup/heartbeat",
            "trace:tick",
            "rims:layout/tick",
            "pubb:tick",
            "pubb:zone/tick",
            "pubb:drop/tick",
            "pubb:death/tick",
            "pubb:game/flow",
            "pubb:hud/tick",
            "pubb:item/paving_egg/tick",
            "pubb:bomb/tick",
            "bridge:tick",
            "colorparty:tick",
            "swon:tick",
            "duel:tick",
            "rims:plan/tick");

    /** The one chain whose body is already migrated: it drives the PUBB match flow state machine. */
    public static final String MATCH_FLOW_CHAIN_ID = "pubb:game/flow";

    /** A heartbeat is logged every this many server ticks, so the chain is visible on a live server. */
    static final int HEARTBEAT_INTERVAL_TICKS = 200;

    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    private final TickScheduler scheduler = new TickScheduler();
    private final Map<String, long[]> chainRuns = new LinkedHashMap<>();
    private final MatchFlow matchFlow = new MatchFlow();
    private MatchAlert lastMatchAlert;

    private RimsTickHost() {
    }

    /** Builds a host that mounts every legacy tick chain exactly once per tick. */
    public static RimsTickHost withLegacyChains() {
        RimsTickHost host = new RimsTickHost();
        for (String chainId : CHAIN_IDS) {
            host.mount(chainId);
        }
        return host;
    }

    private void mount(String chainId) {
        long[] runs = new long[1];
        chainRuns.put(chainId, runs);
        boolean matchFlowChain = MATCH_FLOW_CHAIN_ID.equals(chainId);
        scheduler.register(chainId, 1, 0, context -> {
            runs[0]++;
            if (matchFlowChain) {
                advanceMatchFlow();
            }
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[RIMS] tick chain {} ran at tick {} (runs={})",
                        context.taskId(), context.tick(), runs[0]);
            }
        });
    }

    /**
     * One tick of the legacy {@code pubb:game/flow} body: advance the state machine and surface
     * every alert it raises. Always called from the server thread, inside the tick chain.
     */
    private void advanceMatchFlow() {
        for (MatchAlert alert : matchFlow.tick()) {
            lastMatchAlert = alert;
            LOGGER.warn(RimsFlowFormat.alertLogLine(alert));
        }
    }

    /**
     * Runs one server tick of the chain and logs the periodic heartbeat.
     *
     * @return the scheduler report of the executed tick
     */
    public TickReport advance() {
        TickReport report = scheduler.advance();
        if (report.tick() % HEARTBEAT_INTERVAL_TICKS == 0) {
            if (report.failed()) {
                LOGGER.warn("[RIMS] tick heartbeat: tick={} chains={} executed={} failures={} failed={}",
                        report.tick(), CHAIN_IDS.size(), report.executed(), report.failures(),
                        report.failedTaskIds());
            } else {
                LOGGER.info("[RIMS] tick heartbeat: tick={} chains={} executed={} failures={}",
                        report.tick(), CHAIN_IDS.size(), report.executed(), report.failures());
            }
        }
        return report;
    }

    /** Scheduler that owns the tick chain. */
    public TickScheduler scheduler() {
        return scheduler;
    }

    /** Snapshot of the mounted periodic tasks in registration order, for {@code /rimsticks list}. */
    public List<TickTaskStatus> statuses() {
        return scheduler.statuses();
    }

    /** Number of one-shot tasks that are still pending. */
    public int pendingOnceTasks() {
        return scheduler.pendingOnceTaskCount();
    }

    /** Current scheduler tick counter. */
    public long tick() {
        return scheduler.tick();
    }

    /** Report of the most recent {@link #advance()}. */
    public TickReport lastReport() {
        return scheduler.lastReport();
    }

    /** The PUBB match flow driven by the {@code pubb:game/flow} chain; server thread only. */
    public MatchFlow matchFlow() {
        return matchFlow;
    }

    /** Most recent watchdog alert, for {@code /pubbflow}; empty until the first threshold is hit. */
    public Optional<MatchAlert> lastMatchAlert() {
        return Optional.ofNullable(lastMatchAlert);
    }

    /** Invocations of one mounted chain since the host was created. */
    public long chainRuns(String chainId) {
        long[] runs = chainRuns.get(chainId);
        if (runs == null) {
            throw new IllegalArgumentException("unknown tick chain: " + chainId);
        }
        return runs[0];
    }
}
