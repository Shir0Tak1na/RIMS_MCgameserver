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
 * 统一大厅 BossBar（仅在文本/进度变化时刷新，玩家加入/退出走事件回调）。
 */
public final class LobbyBarService {
    private final RimsCorePlugin core;
    private BossBar activeBar;
    private String lastRenderedText = "";
    private float lastProgress = -1.0f;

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
        lastRenderedText = "";
        lastProgress = -1.0f;
        update(ctx);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(activeBar);
        }
    }

    public void applyTo(Player player) {
        if (activeBar != null && player != null) {
            player.showBossBar(activeBar);
        }
    }

    public void removeFrom(Player player) {
        if (activeBar != null && player != null) {
            player.hideBossBar(activeBar);
        }
    }

    public void update(PlanContext ctx) {
        if (activeBar == null) {
            return;
        }
        String text;
        NamedTextColor textColor;
        BossBar.Color barColor;
        float progress;

        if (ctx.phase() == PlanPhase.HOLD) {
            text = ctx.gameId().displayName() + " · 场地准备中 · 请稍候…";
            textColor = NamedTextColor.YELLOW;
            barColor = BossBar.Color.YELLOW;
            progress = 0.0f;
        } else {
            int sec = Math.ceilDiv(Math.max(0, ctx.remainingTicks()), 20);
            int total = Math.max(1, ctx.totalTicks());
            progress = Math.clamp((float) ctx.remainingTicks() / (float) total, 0.0f, 1.0f);
            if (ctx.isSignupMode()) {
                int count = core.signup().countOnlinePending(ctx.gameId());
                text = ctx.gameId().displayName() + " · 报名中 · 剩余 " + sec + " 秒 · 已报名 " + count + " 人";
                textColor = NamedTextColor.AQUA;
                barColor = sec <= 5 ? BossBar.Color.RED : BossBar.Color.BLUE;
            } else {
                text = ctx.gameId().displayName() + " · 大厅等待 · 剩余 " + sec + " 秒";
                textColor = NamedTextColor.GOLD;
                barColor = BossBar.Color.YELLOW;
            }
        }

        if (!text.equals(lastRenderedText)) {
            activeBar.name(Component.text(text, textColor));
            activeBar.color(barColor);
            lastRenderedText = text;
        }
        if (Math.abs(progress - lastProgress) >= 0.005f) {
            activeBar.progress(progress);
            lastProgress = progress;
        }
    }

    public void stop() {
        if (activeBar == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(activeBar);
        }
        activeBar = null;
        lastRenderedText = "";
        lastProgress = -1.0f;
    }
}
