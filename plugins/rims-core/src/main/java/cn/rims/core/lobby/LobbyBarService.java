package cn.rims.core.lobby;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanPhase;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * 并行大厅 BossBar 服务：每个正在报名/备场的玩法独立拥有一条 BossBar，互不覆盖。
 */
public final class LobbyBarService {
    private static final class BarState {
        final BossBar bar;
        String lastText = "";
        float lastProgress = -1.0f;

        BarState(BossBar bar) {
            this.bar = bar;
        }
    }

    private final RimsCorePlugin core;
    private final Map<GameId, BarState> activeBars = new EnumMap<>(GameId.class);

    public LobbyBarService(RimsCorePlugin core) {
        this.core = core;
    }

    public void start(PlanContext ctx) {
        GameId id = ctx.gameId();
        stop(id);
        BossBar bar = BossBar.bossBar(
            Component.text(id.displayName() + " · 准备中…", NamedTextColor.AQUA),
            1.0f,
            BossBar.Color.BLUE,
            BossBar.Overlay.PROGRESS
        );
        activeBars.put(id, new BarState(bar));
        update(ctx);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(bar);
        }
    }

    public void applyTo(Player player) {
        if (player == null) return;
        for (BarState state : activeBars.values()) {
            player.showBossBar(state.bar);
        }
    }

    public void removeFrom(Player player) {
        if (player == null) return;
        for (BarState state : activeBars.values()) {
            player.hideBossBar(state.bar);
        }
    }

    public void update(PlanContext ctx) {
        BarState state = activeBars.get(ctx.gameId());
        if (state == null) return;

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

        if (!text.equals(state.lastText)) {
            state.bar.name(Component.text(text, textColor));
            state.bar.color(barColor);
            state.lastText = text;
        }
        if (Math.abs(progress - state.lastProgress) >= 0.005f) {
            state.bar.progress(progress);
            state.lastProgress = progress;
        }
    }

    public void stop(GameId gameId) {
        BarState state = activeBars.remove(gameId);
        if (state == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(state.bar);
        }
    }

    public void stop() {
        for (BarState state : activeBars.values()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hideBossBar(state.bar);
            }
        }
        activeBars.clear();
    }
}
