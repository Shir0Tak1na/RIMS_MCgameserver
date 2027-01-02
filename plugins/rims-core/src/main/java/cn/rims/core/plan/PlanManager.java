package cn.rims.core.plan;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 并行多玩法开场计划管理器：
 * 每个小游戏拥有独立的计划槽位（可同时开启/运行多个不同玩法房间），互不阻塞。
 */
public final class PlanManager {
    private final RimsCorePlugin core;
    private final Map<GameId, PlanContext> activePlans = new EnumMap<>(GameId.class);
    private final Map<GameId, String> nextInitiators = new EnumMap<>(GameId.class);
    private final Map<GameId, String> activeInitiators = new EnumMap<>(GameId.class);
    private GameId lastGame;
    private String lastResult = "无";
    private int prepareTimeoutTicks = 2400;

    public PlanManager(RimsCorePlugin core) {
        this.core = core;
        reloadConfig();
    }

    public void setNextInitiator(GameId gameId, String playerName) {
        if (gameId != null && playerName != null && !playerName.isBlank()) {
            nextInitiators.put(gameId, playerName);
        }
    }

    public String initiatorFor(GameId gameId) {
        return activeInitiators.getOrDefault(gameId, "管理员");
    }

    public void reloadConfig() {
        this.prepareTimeoutTicks = Math.max(20, core.getConfig().getInt("plan.prepare-timeout-ticks", 2400));
    }

    public int defaultLobbySeconds() {
        return Math.max(1, core.getConfig().getInt("plan.default-lobby-seconds", 60));
    }

    /**
     * 若玩法自身配置 <= 0，则自动跟随 RIMSCore 的 plan.default-lobby-seconds。
     */
    public int resolveLobbySeconds(int overrideSeconds) {
        return overrideSeconds > 0 ? overrideSeconds : defaultLobbySeconds();
    }

    public Optional<PlanContext> current() {
        return activePlans.values().stream().findFirst();
    }

    public Optional<PlanContext> planFor(GameId gameId) {
        return Optional.ofNullable(activePlans.get(gameId));
    }

    public Collection<PlanContext> activePlans() {
        return Collections.unmodifiableCollection(activePlans.values());
    }

    public PlanPhase currentPhase() {
        return current().map(PlanContext::phase).orElse(PlanPhase.IDLE);
    }

    public boolean isBusy() {
        return !activePlans.isEmpty();
    }

    public boolean isActiveFor(GameId gameId) {
        PlanContext ctx = activePlans.get(gameId);
        return ctx != null && ctx.phase().isActive();
    }

    public boolean open(PlanRequest request) {
        GameId gameId = request.gameId();
        Optional<RimsGame> gameOpt = core.games().get(gameId);
        if (gameOpt.isEmpty()) {
            broadcastError("玩法 " + gameId.displayName() + " 尚未安装或启用。");
            return false;
        }
        RimsGame game = gameOpt.get();

        // 仅拦截同一玩法自身的重复开场，允许不同玩法并行开房
        if (isActiveFor(gameId)) {
            PlanContext existing = activePlans.get(gameId);
            broadcastError(gameId.displayName() + " 正在进行开场计划（" + existing.phase().label() + "），无需重复开启。");
            return false;
        }
        if (game.isRunning() && !request.force()) {
            broadcastError(gameId.displayName() + " 当前房间正在运行中，请等待本局结束或先停止。");
            return false;
        }

        PlanContext ctx = new PlanContext(request);
        activePlans.put(gameId, ctx);
        String init = nextInitiators.remove(gameId);
        if (init != null) {
            activeInitiators.put(gameId, init);
        } else {
            activeInitiators.remove(gameId);
        }
        this.lastGame = gameId;

        game.onPlanAdmit(ctx);
        if (activePlans.get(gameId) != ctx) return false;
        if (ctx.isRejected()) {
            finishCancel(ctx, game, "受理拒绝", ctx.isAbortSilent());
            return false;
        }

        ctx.setPhase(PlanPhase.BUILD);
        game.onPlanBuild(ctx);
        if (activePlans.get(gameId) != ctx) return false;
        if (ctx.isRejected()) {
            finishCancel(ctx, game, "备场拒绝", ctx.isAbortSilent());
            return false;
        }

        if (ctx.parallel() || ctx.isReady()) {
            beginCountdown(ctx, game);
            return !ctx.isRejected();
        }
        return true;
    }

    public void markReady(GameId gameId) {
        PlanContext ctx = activePlans.get(gameId);
        if (ctx != null) {
            ctx.markReady();
        }
    }

    public boolean cancel(GameId gameId) {
        return cancel(gameId, false);
    }

    public boolean cancel(GameId gameId, boolean forceSilent) {
        if (gameId == null) {
            if (activePlans.isEmpty()) return false;
            for (PlanContext ctx : new ArrayList<>(activePlans.values())) {
                RimsGame game = core.games().get(ctx.gameId()).orElse(null);
                finishCancel(ctx, game, "已取消", forceSilent || ctx.isAbortSilent());
            }
            return true;
        }
        PlanContext ctx = activePlans.get(gameId);
        if (ctx == null) return false;
        RimsGame game = core.games().get(gameId).orElse(null);
        finishCancel(ctx, game, "已取消", forceSilent || ctx.isAbortSilent());
        return true;
    }

    public void release(GameId gameId) {
        PlanContext removed = activePlans.remove(gameId);
        activeInitiators.remove(gameId);
        if (removed == null) return;
        core.lobbyBar().stop(gameId);
        if (activePlans.isEmpty()) {
            core.music().stopAll();
        }
        this.lastResult = "已释放";
    }

    public void tick() {
        if (activePlans.isEmpty()) return;
        for (PlanContext ctx : new ArrayList<>(activePlans.values())) {
            tickOne(ctx);
        }
    }

    private void tickOne(PlanContext ctx) {
        GameId gameId = ctx.gameId();
        if (activePlans.get(gameId) != ctx) return;

        RimsGame game = core.games().get(gameId).orElse(null);
        if (game == null) {
            release(gameId);
            return;
        }

        PlanPhase phase = ctx.phase();
        ctx.incrementPhaseAge();
        int hardTimeout = prepareTimeoutTicks * 3;

        switch (phase) {
            case BUILD -> {
                if (ctx.isReady()) {
                    beginCountdown(ctx, game);
                } else if ((!ctx.isHoldStop() && ctx.phaseAgeTicks() >= prepareTimeoutTicks)
                    || ctx.phaseAgeTicks() >= hardTimeout) {
                    broadcastWarn(gameId.displayName() + " 备场超时（" + (ctx.phaseAgeTicks() / 20) + " 秒）仍未就绪，已自动取消。");
                    finishCancel(ctx, game, "备场超时", false);
                }
            }
            case COUNTDOWN -> {
                ctx.decrementRemainingTicks();
                if (ctx.isSignupMode()) {
                    core.signup().pruneIneligible(gameId);
                    int pendingNow = core.signup().countOnlinePending(gameId);
                    if (pendingNow > 0) {
                        ctx.markHadSignup();
                    } else if (ctx.everHadSignup()) {
                        broadcastWarn(gameId.displayName() + " 候场房间已无报名玩家，自动取消本次开场。");
                        finishCancel(ctx, game, "无人报名自动取消", true);
                        return;
                    }
                    core.signup().announceTick(ctx);
                }
                game.onPlanCountdownTick(ctx);
                if (activePlans.get(gameId) != ctx) return;
                if (ctx.isRejected()) {
                    finishCancel(ctx, game, "倒计时取消", ctx.isAbortSilent());
                    return;
                }
                core.lobbyBar().update(ctx);

                if (ctx.remainingTicks() <= 0) {
                    if (ctx.isReady()) {
                        performEnter(ctx, game);
                    } else {
                        ctx.setPhase(PlanPhase.HOLD);
                        core.lobbyBar().update(ctx);
                    }
                }
            }
            case HOLD -> {
                ctx.incrementHoldTicks();
                if (ctx.isReady()) {
                    performEnter(ctx, game);
                    return;
                }
                game.onPlanHold(ctx);
                if (activePlans.get(gameId) != ctx) return;
                if (ctx.isRejected()) {
                    finishCancel(ctx, game, "等场地取消", ctx.isAbortSilent());
                    return;
                }
                core.lobbyBar().update(ctx);

                if (!ctx.isHoldStop()) {
                    if (ctx.holdMax() > 0 && ctx.holdTicks() >= ctx.holdMax()) {
                        broadcastWarn(gameId.displayName() + " 备场超时，强制入场。");
                        performEnter(ctx, game);
                    } else if (ctx.phaseAgeTicks() >= prepareTimeoutTicks) {
                        broadcastWarn(gameId.displayName() + " 备场超时（" + (prepareTimeoutTicks / 20) + " 秒）仍未就绪，已取消。");
                        finishCancel(ctx, game, "备场超时", false);
                    }
                } else if (ctx.phaseAgeTicks() >= hardTimeout) {
                    broadcastWarn(gameId.displayName() + " 备场停留过久（" + (hardTimeout / 20) + " 秒），已强制释放槽位。");
                    finishCancel(ctx, game, "硬超时释放", false);
                }
            }
            default -> {}
        }
    }

    private void beginCountdown(PlanContext ctx, RimsGame game) {
        if (ctx.totalTicks() <= 0) {
            if (ctx.isReady()) {
                performEnter(ctx, game);
            } else {
                ctx.setPhase(PlanPhase.HOLD);
                core.lobbyBar().start(ctx);
            }
            return;
        }
        ctx.setPhase(PlanPhase.COUNTDOWN);
        game.onPlanCountdownStart(ctx);
        if (activePlans.get(ctx.gameId()) != ctx) return;
        if (ctx.isRejected()) {
            finishCancel(ctx, game, "倒计时启动拒绝", ctx.isAbortSilent());
            return;
        }

        core.lobbyBar().start(ctx);
        if (ctx.isSignupMode()) {
            core.signup().announceStart(ctx);
            core.music().playLobbyFor(core.signup().getOnlinePending(ctx.gameId()));
        }
    }

    private void performEnter(PlanContext ctx, RimsGame game) {
        GameId gameId = ctx.gameId();
        ctx.setPhase(PlanPhase.ENTER);
        core.lobbyBar().stop(gameId);

        if (ctx.isSignupMode()) {
            core.music().stopFor(core.signup().getOnlinePending(gameId));
            core.signup().pruneIneligible(gameId);
            if (!core.signup().admitCheck(ctx)) {
                finishCancel(ctx, game, "人数不达标", true);
                return;
            }
        }

        activePlans.remove(gameId);
        activeInitiators.remove(gameId);
        this.lastResult = "已入场";

        try {
            game.onPlanEnter(ctx);
        } catch (Throwable t) {
            core.getLogger().severe("Error during onPlanEnter for " + gameId + ": " + t.getMessage());
            t.printStackTrace();
            ctx.reject(false);
        }

        if (ctx.isRejected()) {
            this.lastResult = "入场取消";
            game.onPlanAbort(ctx, ctx.isAbortSilent());
        }
    }

    private void finishCancel(PlanContext ctx, RimsGame game, String reason, boolean silent) {
        GameId gameId = ctx.gameId();
        if (activePlans.get(gameId) == ctx) {
            activePlans.remove(gameId);
            activeInitiators.remove(gameId);
            core.lobbyBar().stop(gameId);
            core.music().stopFor(core.signup().getOnlinePending(gameId));
            core.signup().removeAllForGame(gameId);
            this.lastResult = reason;
        }
        if (game != null) {
            try {
                game.onPlanAbort(ctx, silent);
            } catch (Throwable t) {
                core.getLogger().severe("Error during onPlanAbort for " + gameId + ": " + t.getMessage());
            }
        }
    }

    public String statusSummary() {
        if (activePlans.isEmpty()) {
            String last = lastGame == null ? "无" : lastGame.displayName() + " (" + lastResult + ")";
            return "并行计划槽：空闲 ｜ 上次记录：" + last;
        }
        List<String> parts = new ArrayList<>();
        for (PlanContext ctx : activePlans.values()) {
            parts.add(String.format(
                "%s(%s,%ds)",
                ctx.gameId().displayName(),
                ctx.phase().label(),
                Math.ceilDiv(Math.max(0, ctx.remainingTicks()), 20)
            ));
        }
        return "并行计划槽 (" + activePlans.size() + ")：" + String.join(" | ", parts);
    }

    private void broadcastError(String msg) {
        Bukkit.broadcast(Component.text("[RIMS] " + msg, NamedTextColor.RED));
    }

    private void broadcastWarn(String msg) {
        Bukkit.broadcast(Component.text("[RIMS] " + msg, NamedTextColor.YELLOW));
    }
}
