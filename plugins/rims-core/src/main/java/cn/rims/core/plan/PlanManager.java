package cn.rims.core.plan;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;

import java.util.Optional;

/**
 * 统一开场计划管理器（已修复重入双 abort、holdStop 死锁、beginCountdown 忽略拒绝与 open 假返回值）。
 */
public final class PlanManager {
    private final RimsCorePlugin core;
    private PlanContext current;
    private GameId lastGame;
    private String lastResult = "无";
    private int prepareTimeoutTicks = 2400;

    public PlanManager(RimsCorePlugin core) {
        this.core = core;
        reloadConfig();
    }

    public void reloadConfig() {
        this.prepareTimeoutTicks = Math.max(20, core.getConfig().getInt("plan.prepare-timeout-ticks", 2400));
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

    public boolean open(PlanRequest request) {
        Optional<RimsGame> gameOpt = core.games().get(request.gameId());
        if (gameOpt.isEmpty()) {
            broadcastError("玩法 " + request.gameId().displayName() + " 尚未安装或启用。");
            return false;
        }
        RimsGame game = gameOpt.get();

        if (isBusy()) {
            broadcastError("已有一场开场计划在进行中（" + current.gameId().displayName() + " · " + current.phase().label() + "）。");
            return false;
        }

        GameId ignoreGame = request.force() ? request.gameId() : null;
        Optional<RimsGame> running = core.games().findRunningGame(ignoreGame);
        if (running.isPresent()) {
            broadcastError("当前正在运行 " + running.get().id().displayName() + "，请先停止后再开启新玩法。");
            return false;
        }

        PlanContext ctx = new PlanContext(request);
        this.current = ctx;
        this.lastGame = request.gameId();

        game.onPlanAdmit(ctx);
        if (this.current != ctx) return false;
        if (ctx.isRejected()) {
            finishCancel(ctx, game, "受理拒绝", ctx.isAbortSilent());
            return false;
        }

        ctx.setPhase(PlanPhase.BUILD);
        game.onPlanBuild(ctx);
        if (this.current != ctx) return false;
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
        if (current == null || current.gameId() != gameId) {
            return;
        }
        current.markReady();
    }

    public boolean cancel(GameId gameId) {
        return cancel(gameId, false);
    }

    public boolean cancel(GameId gameId, boolean forceSilent) {
        if (current == null) {
            return false;
        }
        if (gameId != null && current.gameId() != gameId) {
            return false;
        }
        PlanContext ctx = current;
        RimsGame game = core.games().get(ctx.gameId()).orElse(null);
        finishCancel(ctx, game, "已取消", forceSilent || ctx.isAbortSilent());
        return true;
    }

    public void release(GameId gameId) {
        if (current == null || current.gameId() != gameId) {
            return;
        }
        core.music().stopAll();
        core.lobbyBar().stop();
        this.current = null;
        this.lastResult = "已释放";
    }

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

        PlanPhase phase = ctx.phase();
        ctx.incrementPhaseAge();
        int hardTimeout = prepareTimeoutTicks * 3;

        switch (phase) {
            case BUILD -> {
                if (ctx.isReady()) {
                    beginCountdown(ctx, game);
                } else if ((!ctx.isHoldStop() && ctx.phaseAgeTicks() >= prepareTimeoutTicks)
                    || ctx.phaseAgeTicks() >= hardTimeout) {
                    broadcastWarn("备场超时（" + (ctx.phaseAgeTicks() / 20) + " 秒）仍未就绪，已自动取消本次开场。");
                    finishCancel(ctx, game, "备场超时", false);
                }
            }
            case COUNTDOWN -> {
                ctx.decrementRemainingTicks();
                if (ctx.isSignupMode()) {
                    core.signup().pruneIneligible(ctx.gameId());
                    core.signup().announceTick(ctx);
                }
                game.onPlanCountdownTick(ctx);
                if (this.current != ctx) return;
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
                if (this.current != ctx) return;
                if (ctx.isRejected()) {
                    finishCancel(ctx, game, "等场地取消", ctx.isAbortSilent());
                    return;
                }
                core.lobbyBar().update(ctx);

                if (!ctx.isHoldStop()) {
                    if (ctx.holdMax() > 0 && ctx.holdTicks() >= ctx.holdMax()) {
                        broadcastWarn("备场超时，强制入场。");
                        performEnter(ctx, game);
                    } else if (ctx.phaseAgeTicks() >= prepareTimeoutTicks) {
                        broadcastWarn("备场超时（" + (prepareTimeoutTicks / 20) + " 秒）仍未就绪，已取消本次开场。");
                        finishCancel(ctx, game, "备场超时", false);
                    }
                } else if (ctx.phaseAgeTicks() >= hardTimeout) {
                    broadcastWarn("备场失败停留过久（" + (hardTimeout / 20) + " 秒），已强制释放计划槽位。");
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
        if (this.current != ctx) return;
        if (ctx.isRejected()) {
            finishCancel(ctx, game, "倒计时启动拒绝", ctx.isAbortSilent());
            return;
        }

        core.lobbyBar().start(ctx);
        if (ctx.isSignupMode()) {
            core.signup().announceStart(ctx);
        }
        core.music().playLobby();
    }

    private void performEnter(PlanContext ctx, RimsGame game) {
        ctx.setPhase(PlanPhase.ENTER);
        core.music().stopAll();
        core.lobbyBar().stop();

        if (ctx.isSignupMode()) {
            core.signup().pruneIneligible(ctx.gameId());
            if (!core.signup().admitCheck(ctx)) {
                finishCancel(ctx, game, "人数不达标", true);
                return;
            }
        }

        this.current = null;
        this.lastResult = "已入场";

        try {
            game.onPlanEnter(ctx);
        } catch (Throwable t) {
            core.getLogger().severe("Error during onPlanEnter for " + game.id() + ": " + t.getMessage());
            t.printStackTrace();
            ctx.reject(false);
        }

        if (ctx.isRejected()) {
            if (this.current == null) {
                this.lastResult = "入场取消";
            }
            game.onPlanAbort(ctx, ctx.isAbortSilent());
        }
    }

    private void finishCancel(PlanContext ctx, RimsGame game, String reason, boolean silent) {
        if (this.current == ctx) {
            this.current = null;
            core.music().stopAll();
            core.lobbyBar().stop();
            this.lastResult = reason;
        }
        if (game != null) {
            try {
                game.onPlanAbort(ctx, silent);
            } catch (Throwable t) {
                core.getLogger().severe("Error during onPlanAbort for " + game.id() + ": " + t.getMessage());
            }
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
            Math.ceilDiv(Math.max(0, current.remainingTicks()), 20),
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
