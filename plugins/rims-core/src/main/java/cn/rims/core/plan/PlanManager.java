package cn.rims.core.plan;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;

import java.util.Optional;

/**
 * 统一开场计划管理器，完整复刻 rims:plan 流水线：
 * 受理 (ADMIT) -> 备场 (BUILD) -> 倒计时 (COUNTDOWN) -> [等场地 (HOLD)] -> 入场 (ENTER) -> 空闲 (IDLE)
 */
public final class PlanManager {
    private final RimsCorePlugin core;
    private PlanContext current;
    private GameId lastGame;
    private String lastResult = "无";

    public PlanManager(RimsCorePlugin core) {
        this.core = core;
    }

    public Optional<PlanContext> current() {
        return Optional.ofNullable(current);
    }

    public PlanPhase currentPhase() {
        return current == null ? PlanPhase.IDLE : current.phase();
    }

    public boolean isBusy() {
        return current != null && current.phase().isActive();
    }

    public boolean isActiveFor(GameId gameId) {
        return current != null && current.gameId() == gameId && current.phase().isActive();
    }

    /**
     * 申请开启一场开场计划。
     * @return true 表示受理通过并进入备场/倒计时，false 表示被互斥或钩子拒绝
     */
    public boolean open(PlanRequest request) {
        Optional<RimsGame> gameOpt = core.games().get(request.gameId());
        if (gameOpt.isEmpty()) {
            broadcastError("玩法 " + request.gameId().displayName() + " 尚未安装或启用。");
            return false;
        }
        RimsGame game = gameOpt.get();

        // 1. 互斥检查：计划槽位是否被占用
        if (isBusy()) {
            broadcastError("已有一场开场计划在进行中（" + current.gameId().displayName() + " · " + current.phase().label() + "）。");
            return false;
        }

        // 2. 互斥检查：是否有玩法正在运行
        GameId ignoreGame = request.force() ? request.gameId() : null;
        Optional<RimsGame> running = core.games().findRunningGame(ignoreGame);
        if (running.isPresent()) {
            broadcastError("当前正在运行 " + running.get().id().displayName() + "，请先停止后再开启新玩法。");
            return false;
        }

        // 3. 占位并进入受理阶段
        PlanContext ctx = new PlanContext(request);
        this.current = ctx;
        this.lastGame = request.gameId();

        game.onPlanAdmit(ctx);
        if (ctx.isRejected() || this.current != ctx) {
            finishCancel(ctx, game, "受理拒绝");
            return false;
        }

        // 4. 进入备场阶段
        ctx.setPhase(PlanPhase.BUILD);
        game.onPlanBuild(ctx);
        if (ctx.isRejected() || this.current != ctx) {
            finishCancel(ctx, game, "备场拒绝");
            return false;
        }

        // 5. 若并行倒计时，或备场钩子已同步 ready，立即开启倒计时
        if (ctx.parallel() || ctx.isReady()) {
            beginCountdown(ctx, game);
        }
        return true;
    }

    /**
     * 玩法在场地真正可用时调用（幂等）。
     */
    public void markReady(GameId gameId) {
        if (current == null || current.gameId() != gameId) {
            return;
        }
        current.markReady();
    }

    /**
     * 取消当前在途计划（仅当归属 gameId 匹配，或 gameId 为 null 时强制取消）。
     */
    public boolean cancel(GameId gameId) {
        if (current == null) {
            return false;
        }
        if (gameId != null && current.gameId() != gameId) {
            return false;
        }
        PlanContext ctx = current;
        RimsGame game = core.games().get(ctx.gameId()).orElse(null);
        finishCancel(ctx, game, "已取消");
        return true;
    }

    /**
     * 静默释放计划槽（供玩法 stop 兜底，但严格校验 gameId 防止误伤其他玩法）。
     */
    public void release(GameId gameId) {
        if (current == null || current.gameId() != gameId) {
            return;
        }
        core.music().stopAll();
        core.lobbyBar().stop();
        this.current = null;
        this.lastResult = "已释放";
    }

    /**
     * 每 tick 驱动状态机（由 RimsCorePlugin 注册为 1t 定时任务）。
     */
    public void tick() {
        if (current == null) {
            return;
        }
        PlanContext ctx = current;
        RimsGame game = core.games().get(ctx.gameId()).orElse(null);
        if (game == null) {
            release(ctx.gameId());
            return;
        }

        // 拍下当前阶段快照，避免同一 tick 刚切进 COUNTDOWN 又多跑一次 countdown tick
        PlanPhase phase = ctx.phase();
        ctx.incrementPhaseAge();

        int prepareTimeout = core.getConfig().getInt("plan.prepare-timeout-ticks", 2400);

        switch (phase) {
            case BUILD -> {
                if (ctx.isReady()) {
                    beginCountdown(ctx, game);
                } else if (!ctx.isHoldStop() && ctx.phaseAgeTicks() >= prepareTimeout) {
                    broadcastWarn("备场超过 2 分钟仍未就绪，已取消本次开场。");
                    finishCancel(ctx, game, "备场超时");
                }
            }
            case COUNTDOWN -> {
                ctx.decrementRemainingTicks();
                if (ctx.isSignupMode()) {
                    core.signup().pruneIneligible(ctx.gameId());
                    core.signup().announceTick(ctx);
                }
                game.onPlanCountdownTick(ctx);
                if (ctx.isRejected() || this.current != ctx) {
                    finishCancel(ctx, game, "倒计时取消");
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
                if (ctx.isRejected() || this.current != ctx) {
                    finishCancel(ctx, game, "等场地取消");
                    return;
                }
                core.lobbyBar().update(ctx);

                if (!ctx.isHoldStop()) {
                    if (ctx.holdMax() > 0 && ctx.holdTicks() >= ctx.holdMax()) {
                        broadcastWarn("备场超时，强制入场。");
                        performEnter(ctx, game);
                    } else if (ctx.phaseAgeTicks() >= prepareTimeout) {
                        broadcastWarn("备场超过 2 分钟仍未就绪，已取消本次开场。");
                        finishCancel(ctx, game, "备场超时");
                    }
                }
            }
            default -> {
                // IDLE / ADMIT / ENTER 不会停留在 tick 中
            }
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
        core.lobbyBar().start(ctx);
        if (ctx.isSignupMode()) {
            core.signup().announceStart(ctx);
        }
        game.onPlanCountdownStart(ctx);
        core.music().playLobby();
        core.lobbyBar().update(ctx);
    }

    private void performEnter(PlanContext ctx, RimsGame game) {
        ctx.setPhase(PlanPhase.ENTER);
        core.music().stopAll();
        core.lobbyBar().stop();

        if (ctx.isSignupMode()) {
            core.signup().pruneIneligible(ctx.gameId());
            if (!core.signup().admitCheck(ctx)) {
                finishCancel(ctx, game, "人数不达标");
                return;
            }
        }

        // 先释放槽位再交由玩法接管，允许玩法在 enter 中设置自己的运行态
        this.current = null;
        this.lastResult = "已入场";

        game.onPlanEnter(ctx);
        if (ctx.isRejected()) {
            this.lastResult = "入场取消";
            game.onPlanAbort(ctx, ctx.isAbortSilent());
        }
    }

    private void finishCancel(PlanContext ctx, RimsGame game, String reason) {
        core.music().stopAll();
        core.lobbyBar().stop();
        if (this.current == ctx) {
            this.current = null;
        }
        this.lastResult = reason;
        if (game != null) {
            game.onPlanAbort(ctx, ctx.isAbortSilent());
        }
    }

    public String statusSummary() {
        if (current == null) {
            String last = lastGame == null ? "无" : lastGame.displayName() + " (" + lastResult + ")";
            return "计划槽：空闲 ｜ 上次记录：" + last;
        }
        return String.format(
            "计划槽：%s ｜ 阶段：%s ｜ 模式：%s ｜ 剩余：%ds ｜ 就绪：%s ｜ 等待：%dt",
            current.gameId().displayName(),
            current.phase().label(),
            current.mode().name(),
            (current.remainingTicks() + 19) / 20,
            current.isReady() ? "是" : "否",
            current.holdTicks()
        );
    }

    private void broadcastError(String msg) {
        Bukkit.broadcast(Component.text("[RIMS] " + msg, NamedTextColor.RED));
    }

    private void broadcastWarn(String msg) {
        Bukkit.broadcast(Component.text("[RIMS] " + msg, NamedTextColor.YELLOW));
    }
}
