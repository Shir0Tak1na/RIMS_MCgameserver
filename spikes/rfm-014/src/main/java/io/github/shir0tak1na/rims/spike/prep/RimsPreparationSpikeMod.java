package io.github.shir0tak1na.rims.spike.prep;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Isolated RFM-014 experiment: worker I/O + server-thread callbacks, budgeted world writes, cancellation and cleanup. */
public final class RimsPreparationSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm014-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final String TEMPLATE_FILE = "rims-rfm014-template.txt";
    private static final int WIDTH = 16;
    private static final int Y = 100;
    private final Object lock = new Object();
    private volatile MinecraftServer server;
    private volatile ThreadAffinityGuard guard;
    private volatile ExecutorService ioExecutor;
    private volatile Run active;
    private long nextRunId;

    private static final class Run {
        final long id; final TickBudgetPreparation prep; final int delayMs; final AtomicBoolean cancelled = new AtomicBoolean();
        volatile Future<?> workerFuture; volatile List<String> plan; volatile int changedCalls; volatile String checksum = "pending";
        Run(long id, TickBudgetPreparation prep, int delayMs) { this.id = id; this.prep = prep; this.delayMs = delayMs; }
    }

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(this::onEndServerTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rims014")
                .executes(context -> help(context.getSource()))
                .then(literal("status").executes(context -> status(context.getSource())))
                .then(literal("cancel").executes(context -> cancel(context.getSource())))
                .then(literal("start").then(argument("units", IntegerArgument.integer(1, 256)).then(argument("budget", IntegerArgument.integer(1, 64)).executes(context -> request(context.getSource(), IntegerArgument.getInteger(context, "units"), IntegerArgument.getInteger(context, "budget"), 0, -1)))))
                .then(literal("slow").then(argument("units", IntegerArgument.integer(1, 256)).then(argument("budget", IntegerArgument.integer(1, 64)).then(argument("delayMs", IntegerArgument.integer(1, 60000)).executes(context -> request(context.getSource(), IntegerArgument.getInteger(context, "units"), IntegerArgument.getInteger(context, "budget"), IntegerArgument.getInteger(context, "delayMs"), -1))))))
                .then(literal("fail").then(argument("units", IntegerArgument.integer(1, 256)).then(argument("budget", IntegerArgument.integer(1, 64)).then(argument("failAt", IntegerArgument.integer(0, 255)).executes(context -> request(context.getSource(), IntegerArgument.getInteger(context, "units"), IntegerArgument.getInteger(context, "budget"), 0, IntegerArgument.getInteger(context, "failAt")))))))));
    }

    private void onServerStarted(MinecraftServer started) {
        this.server = started;
        this.guard = ThreadAffinityGuard.captureCurrent();
        this.ioExecutor = Executors.newSingleThreadExecutor(task -> { Thread t = new Thread(task, "RIMS014-Worker-1"); t.setDaemon(true); return t; });
        LOGGER.info("RIMS014 runtime_started thread={} java={} mappingNamespace=official mcClass={} stoneId={} executorThread=RIMS014-Worker-1", Thread.currentThread().getName(), Runtime.version(), Identifier.class.getName(), BuiltInRegistries.BLOCK.getKey(Blocks.STONE));
    }

    private int help(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        LOGGER.info("RIMS014 commands: /rims014 start <units> <budget> | slow <units> <budget> <delayMs> | fail <units> <budget> <failAt> | cancel | status");
        source.sendSuccess(() -> Component.literal("[RIMS014] start | slow | fail | cancel | status"), false); return 1;
    }

    private int request(CommandSourceStack source, int units, int budget, int delayMs, int failAt) {
        if (!permitted(source)) return 0;
        try {
            MinecraftServer s = source.getServer();
            if (guard == null || s != server) throw new IllegalStateException("RUNTIME_NOT_READY");
            guard.requireOwner("command_request");
            requireTargetChunksLoaded(s, units);
            Run run;
            synchronized (lock) {
                if (active != null) { LOGGER.warn("RIMS014 run_rejected reason=active_exists activeRun={} state={}", active.id, active.prep.state()); source.sendFailure(Component.literal("[RIMS014] active run exists")); return 0; }
                ExecutorService executor = ioExecutor;
                if (executor == null || executor.isShutdown()) throw new IllegalStateException("EXECUTOR_NOT_RUNNING");
                long id = ++nextRunId;
                run = new Run(id, new TickBudgetPreparation("rfm014-" + id, units, budget, failAt), delayMs);
                active = run;
                Path template = s.getWorldPath(LevelResource.ROOT).resolve(TEMPLATE_FILE);
                try { run.workerFuture = executor.submit(() -> ioWorker(run, template, s, units, delayMs)); }
                catch (RejectedExecutionException e) { active = null; throw new IllegalStateException("EXECUTOR_REJECTED"); }
            }
            LOGGER.info("RIMS014 run_queued run={} units={} budget={} delayMs={} failAt={} thread={} plan=immutable-block-id-strings", run.id, units, budget, delayMs, failAt, Thread.currentThread().getName());
            source.sendSuccess(() -> Component.literal("[RIMS014] queued run=" + run.id + " units=" + units + " budget=" + budget), false);
            return 1;
        } catch (RuntimeException e) { return failCommand(source, "request", e); }
    }

    private void ioWorker(Run run, Path template, MinecraftServer s, int units, int delayMs) {
        String thread = Thread.currentThread().getName();
        try {
            if (delayMs > 0) Thread.sleep(delayMs);
            byte[] raw = Files.readAllBytes(template);
            String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw));
            List<String> all = new String(raw, StandardCharsets.UTF_8).lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
            if (all.size() < units) throw new IOException("TEMPLATE_TOO_SHORT expected=" + units + " actual=" + all.size());
            List<String> selected = all.subList(0, units);
            for (String id : selected) if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new IOException("TEMPLATE_BLOCK_ID_INVALID " + id);
            List<String> immutablePlan = List.copyOf(selected);
            LOGGER.info("RIMS014 io_complete run={} thread={} serverThread=false bytes={} lines={} checksum={}", run.id, thread, raw.length, immutablePlan.size(), checksum);
            if (run.cancelled.get() || active != run) { LOGGER.info("RIMS014 worker_result_discarded run={} cancelled={}", run.id, run.cancelled.get()); return; }
            try {
                s.execute(() -> onWorkerComplete(run, s, immutablePlan, checksum));
                LOGGER.info("RIMS014 callback_posted run={} fromThread={} target=server_thread", run.id, thread);
            } catch (RejectedExecutionException e) { LOGGER.warn("RIMS014 callback_rejected run={} reason=executor_stopping", run.id); }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.info("RIMS014 worker_interrupted run={} thread={} cancelled={}", run.id, thread, run.cancelled.get());
        } catch (Throwable e) {
            LOGGER.warn("RIMS014 io_failed run={} thread={} error={}", run.id, thread, e.toString());
            if (!run.cancelled.get()) {
                try { s.execute(() -> onWorkerFailed(run, e.toString())); } catch (RejectedExecutionException ignored) { }
            }
        }
    }

    private void onWorkerComplete(Run run, MinecraftServer s, List<String> plan, String checksum) {
        if (active != run || run.cancelled.get() || run.prep.isTerminal()) { LOGGER.info("RIMS014 stale_callback_ignored run={} activeMatch={} cancelled={} state={}", run.id, active == run, run.cancelled.get(), run.prep.state()); return; }
        try { guard.requireOwner("async_callback"); } catch (RuntimeException e) { LOGGER.error("RIMS014 affinity_failure run={} error={}", run.id, e.getMessage()); run.prep.fail("CALLBACK_THREAD_VIOLATION"); finishRun(run, "affinity_failure"); return; }
        run.plan = plan; run.checksum = checksum;
        LOGGER.info("RIMS014 callback_on_server run={} thread={} serverThread=true guardChecks={} checksum={} queuedUnits={}", run.id, Thread.currentThread().getName(), guard.checks(), checksum, plan.size());
    }

    private void onWorkerFailed(Run run, String error) {
        if (active != run || run.cancelled.get()) { LOGGER.info("RIMS014 stale_failure_ignored run={}", run.id); return; }
        try { guard.requireOwner("io_failure_callback"); } catch (RuntimeException e) { LOGGER.error("RIMS014 affinity_failure run={} error={}", run.id, e.getMessage()); }
        run.prep.fail("IO_FAILED");
        LOGGER.error("RIMS014 run_failed run={} state={} applied={}/{} code={} detail={}", run.id, run.prep.state(), run.prep.completed(), run.prep.totalUnits(), run.prep.failureCode(), error);
        finishRun(run, "io_failure");
    }

    private void onEndServerTick(MinecraftServer s) {
        if (s != server || guard == null) return;
        Run run = active;
        if (run == null || run.plan == null) return;
        try { guard.requireOwner("end_server_tick"); } catch (RuntimeException e) { LOGGER.error("RIMS014 affinity_failure run={} error={}", run.id, e.getMessage()); run.prep.fail("TICK_THREAD_VIOLATION"); finishRun(run, "affinity_failure"); return; }
        TickBudgetPreparation.Progress progress = run.prep.advanceOneTick();
        int start = progress.completed() - progress.appliedThisTick();
        int changed = 0;
        try {
            for (int i = 0; i < progress.appliedThisTick(); i++) changed += applyUnit(s.overworld(), start + i, run.plan.get(start + i));
        } catch (RuntimeException e) {
            LOGGER.error("RIMS014 apply_failed run={} atUnit={} error={}", run.id, start + changed, e.toString());
            run.prep.fail("APPLY_FAILED");
            finishRun(run, "apply_failure"); return;
        }
        run.changedCalls += changed;
        LOGGER.info("RIMS014 tick_progress run={} tick={} appliedThisTick={} total={}/{} maxAppliedPerTick={} setBlockReturnedTrue={} thread={}", run.id, run.prep.ticks(), progress.appliedThisTick(), progress.completed(), progress.total(), run.prep.maxAppliedInTick(), changed, Thread.currentThread().getName());
        if (progress.terminal()) {
            if (progress.state() == TickBudgetPreparation.State.COMPLETED) LOGGER.info("RIMS014 run_completed run={} state={} applied={}/{} ticks={} maxAppliedPerTick={} changedCalls={} checksum={} guardChecks={} guardViolations={}", run.id, progress.state(), progress.completed(), progress.total(), run.prep.ticks(), run.prep.maxAppliedInTick(), run.changedCalls, run.checksum, guard.checks(), guard.violations());
            else LOGGER.warn("RIMS014 run_failed run={} state={} applied={}/{} ticks={} code={} changedCalls={}", run.id, progress.state(), progress.completed(), progress.total(), run.prep.ticks(), run.prep.failureCode(), run.changedCalls);
            finishRun(run, progress.state() == TickBudgetPreparation.State.COMPLETED ? "completed" : "injected_failure");
        }
    }

    private int applyUnit(ServerLevel level, int index, String blockId) {
        guard.requireOwner("world_set_block");
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockId));
        if (block == null) throw new IllegalArgumentException("BLOCK_ID_UNKNOWN " + blockId);
        int x = index % WIDTH, z = index / WIDTH;
        if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) throw new IllegalStateException("TARGET_CHUNK_NOT_LOADED unit=" + index);
        BlockPos pos = new BlockPos(x, Y, z);
        return level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS) ? 1 : 0;
    }

    private static void requireTargetChunksLoaded(MinecraftServer s, int units) {
        ServerLevel level = s.overworld();
        for (int i = 0; i < units; i++) {
            int x = i % WIDTH, z = i / WIDTH;
            if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) throw new IllegalStateException("TARGET_CHUNK_NOT_LOADED chunk=" + (x >> 4) + "," + (z >> 4) + " unit=" + i);
        }
    }

    private int cancel(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            guard.requireOwner("cancel_command");
            Run run = active;
            if (run == null) { LOGGER.info("RIMS014 cancel_noop active=none thread={}", Thread.currentThread().getName()); return 1; }
            boolean accepted = run.prep.cancel(); run.cancelled.set(true); Future<?> future = run.workerFuture; if (future != null) future.cancel(true);
            LOGGER.info("RIMS014 cancel_requested run={} accepted={} state={} applied={}/{} planReady={} workerDone={} thread={}", run.id, accepted, run.prep.state(), run.prep.completed(), run.prep.totalUnits(), run.plan != null, future == null || future.isDone(), Thread.currentThread().getName());
            finishRun(run, "cancelled");
            source.sendSuccess(() -> Component.literal("[RIMS014] cancelled run=" + run.id + " applied=" + run.prep.completed()), false); return 1;
        } catch (RuntimeException e) { return failCommand(source, "cancel", e); }
    }

    private void finishRun(Run run, String reason) {
        if (active != run) return;
        active = null; run.plan = null; Future<?> f = run.workerFuture; run.workerFuture = null;
        LOGGER.info("RIMS014 cleanup run={} reason={} state={} applied={}/{} ticks={} maxAppliedPerTick={} changedCalls={} futureDone={} pendingRefs=0 released=activeReference,plan,futureHandle", run.id, reason, run.prep.state(), run.prep.completed(), run.prep.totalUnits(), run.prep.ticks(), run.prep.maxAppliedInTick(), run.changedCalls, f == null || f.isDone());
    }

    private void onServerStopping(MinecraftServer s) {
        if (guard != null && Thread.currentThread().threadId() == guard.ownerThreadId()) guard.requireOwner("server_stopping");
        Run run = active;
        if (run != null) {
            run.prep.cancel(); run.cancelled.set(true); Future<?> f = run.workerFuture; if (f != null) f.cancel(true);
            LOGGER.info("RIMS014 server_stopping run={} state={} applied={}/{} planReady={}", run.id, run.prep.state(), run.prep.completed(), run.prep.totalUnits(), run.plan != null);
            finishRun(run, "server_stopping");
        } else LOGGER.info("RIMS014 server_stopping active=none");
        ExecutorService executor = ioExecutor; boolean terminated = false;
        if (executor != null) { executor.shutdownNow(); try { terminated = executor.awaitTermination(3, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
        LOGGER.info("RIMS014 executor_stopped terminated={} active={} thread={} guardChecks={} guardViolations={}", terminated, active != null, Thread.currentThread().getName(), guard == null ? -1 : guard.checks(), guard == null ? -1 : guard.violations());
    }

    private int status(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            guard.requireOwner("status_command"); Run run = active; ExecutorService executor = ioExecutor;
            String summary = run == null ? "active=none" : "active=run-" + run.id + " state=" + run.prep.state() + " applied=" + run.prep.completed() + "/" + run.prep.totalUnits() + " ticks=" + run.prep.ticks() + " maxAppliedPerTick=" + run.prep.maxAppliedInTick() + " planReady=" + (run.plan != null) + " checksum=" + run.checksum;
            LOGGER.info("RIMS014 status {} guardChecks={} guardViolations={} executorShutdown={} thread={}", summary, guard.checks(), guard.violations(), executor == null || executor.isShutdown(), Thread.currentThread().getName());
            source.sendSuccess(() -> Component.literal("[RIMS014] " + summary), false); return 1;
        } catch (RuntimeException e) { return failCommand(source, "status", e); }
    }

    private static boolean permitted(CommandSourceStack source) {
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
        LOGGER.warn("RIMS014 denied reason=permission"); source.sendFailure(Component.literal("[RIMS014] Requires gamemaster command permission (op level 2).")); return false;
    }

    private static int failCommand(CommandSourceStack source, String operation, RuntimeException e) {
        LOGGER.error("RIMS014 error op={} type={} message={}", operation, e.getClass().getSimpleName(), String.valueOf(e.getMessage()));
        source.sendFailure(Component.literal("[RIMS014] " + operation + " failed: " + e.getMessage())); return 0;
    }
}