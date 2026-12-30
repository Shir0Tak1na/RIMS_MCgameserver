package cn.rims.core.lobby;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanPhase;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * 统一大厅 BossBar（对应 rims:lobby）。
 */
public final class LobbyBarService {
    private final RimsCorePlugin core;
    private BossBar activeBar;

    public LobbyBarService(RimsCorePlugin core) {
        this.core = core;
    }

    public void start(PlanContext ctx) {
        stop();
        activeBar = BossBar.bossBar(
            Component.text(ctx.gameId().displayName() + " · 准备中…", NamedTextColor.AQUA),
            1.0f,
            BossBar.Color.BLUE,
            BossBar.Overlay.PROGRESS
        );
        update(ctx);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(activeBar);
        }
    }

    public void update(PlanContext ctx) {
        if (activeBar == null) {
            return;
        }
        // 确保新上线玩家也能看到大厅条
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(activeBar);
        }

        if (ctx.phase() == PlanPhase.HOLD) {
            activeBar.name(Component.text(ctx.gameId().displayName() + " · 场地准备中 · 请稍候…", NamedTextColor.YELLOW));
            activeBar.color(BossBar.Color.YELLOW);
            activeBar.progress(0.0f);
            return;
        }

        int sec = (ctx.remainingTicks() + 19) / 20;
        int total = Math.max(1, ctx.totalTicks());
        float progress = Math.clamp((float) ctx.remainingTicks() / (float) total, 0.0f, 1.0f);

        if (ctx.isSignupMode()) {
            int count = core.signup().countOnlinePending(ctx.gameId());
            activeBar.name(Component.text(
                ctx.gameId().displayName() + " · 报名中 · 剩余 " + sec + " 秒 · 已报名 " + count + " 人",
                NamedTextColor.AQUA
            ));
            activeBar.color(sec <= 5 ? BossBar.Color.RED : BossBar.Color.BLUE);
        } else {
            activeBar.name(Component.text(
                ctx.gameId().displayName() + " · 大厅等待 · 剩余 " + sec + " 秒",
                NamedTextColor.GOLD
            ));
            activeBar.color(BossBar.Color.YELLOW);
        }
        activeBar.progress(progress);
    }

    public void stop() {
        if (activeBar == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(activeBar);
        }
        activeBar = null;
    }
}
