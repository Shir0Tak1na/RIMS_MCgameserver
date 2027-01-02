package cn.rims.core.signup;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanMode;
import cn.rims.core.plan.PlanPhase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 通用报名与候场管理器（支持多玩法并行开房）：
 * 每名玩家同一时间只能报名一个玩法；正在场地内对局中的玩家不可报名其他玩法。
 */
public final class SignupManager {
    private final RimsCorePlugin core;
    private final Map<UUID, GameId> pending = new HashMap<>();
    private final Map<GameId, Integer> lastAnnouncedSeconds = new EnumMap<>(GameId.class);

    public SignupManager(RimsCorePlugin core) {
        this.core = core;
    }

    public Optional<GameId> getPendingGame(UUID uuid) {
        return Optional.ofNullable(pending.get(uuid));
    }

    public boolean isPending(UUID uuid, GameId gameId) {
        return pending.get(uuid) == gameId;
    }

    public List<Player> getOnlinePending(GameId gameId) {
        List<Player> list = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (pending.get(player.getUniqueId()) == gameId) {
                list.add(player);
            }
        }
        return list;
    }

    public int countOnlinePending(GameId gameId) {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (pending.get(player.getUniqueId()) == gameId) {
                count++;
            }
        }
        return count;
    }

    /**
     * 通用聊天按钮入口：按当前进行中的计划自动路由。
     */
    public boolean joinCurrentPlan(Player player) {
        Optional<PlanContext> current = core.plan().current();
        if (current.isEmpty()) {
            player.sendMessage(Component.text("[RIMS] 当前没有正在报名的玩法，请使用对应玩法的报名命令（如 /colorparty join）进行预报名。", NamedTextColor.YELLOW));
            return false;
        }
        return join(player, current.get().gameId());
    }

    /**
     * 玩家报名指定玩法（空闲时允许预报名；计划进行中时仅允许报名当前计划玩法）。
     */
    public boolean join(Player player, GameId gameId) {
        Optional<RimsGame> gameOpt = core.games().get(gameId);
        if (gameOpt.isEmpty()) {
            player.sendMessage(Component.text("[RIMS] 该玩法未安装或未启用。", NamedTextColor.RED));
            return false;
        }
        RimsGame game = gameOpt.get();

        // 若玩家正在某个游戏场地世界内（已参战），禁止同时报名其他玩法
        String curWorld = player.getWorld().getName();
        if (core.dimensions().managedArenas().containsKey(curWorld) && !curWorld.equals("pit_arena")) {
            player.sendMessage(Component.text("[RIMS] 你当前正在其他玩法场地中，请先结束或返回大厅后再报名。", NamedTextColor.RED));
            return false;
        }

        // 仅校验该玩法自身的计划状态（允许其他玩法并行开房）
        Optional<PlanContext> planOpt = core.plan().planFor(gameId);
        if (planOpt.isPresent()) {
            PlanContext plan = planOpt.get();
            if (plan.mode() == PlanMode.DIRECT) {
                player.sendMessage(Component.text("[RIMS] 当前为调试直开模式，无需报名。", NamedTextColor.YELLOW));
                return false;
            }
            if (plan.phase() == PlanPhase.HOLD || plan.phase() == PlanPhase.ENTER) {
                player.sendMessage(Component.text("[RIMS] 报名倒计时已结束，即将发车，暂不可加入。", NamedTextColor.YELLOW));
                return false;
            }
        } else if (game.isRunning()) {
            player.sendMessage(Component.text("[RIMS] " + gameId.displayName() + " 正在运行中，请等待本局结束。", NamedTextColor.RED));
            return false;
        }

        // 玩法自定义拦截（如对局中/清场中）
        String blocked = game.checkJoinBlockedReason(player);
        if (blocked != null) {
            player.sendMessage(Component.text("[RIMS] " + blocked, NamedTextColor.RED));
            return false;
        }

        // 生存/冒险模式门槛（战桥、色盲派对）
        if (game.requiresSurvivalOrAdventure() && !isSurvivalOrAdventure(player)) {
            player.sendMessage(Component.text("[RIMS] " + gameId.displayName() + " 仅限生存或冒险模式玩家报名。", NamedTextColor.RED));
            return false;
        }

        GameId existing = pending.get(player.getUniqueId());
        if (existing == gameId) {
            player.sendMessage(Component.text("[RIMS] 你已经在 " + gameId.displayName() + " 的报名名单中（当前 " + countOnlinePending(gameId) + "/" + game.maxPlayers() + " 人）。", NamedTextColor.YELLOW));
            return false;
        }
        if (existing != null) {
            player.sendMessage(Component.text("[RIMS] 你已报名 " + existing.displayName() + "，请先退出后再报名其他玩法。", NamedTextColor.RED));
            return false;
        }

        int currentCount = countOnlinePending(gameId);
        if (currentCount >= game.maxPlayers()) {
            player.sendMessage(Component.text("[RIMS] " + gameId.displayName() + " 报名人数已满（" + currentCount + "/" + game.maxPlayers() + "）。", NamedTextColor.RED));
            return false;
        }

        pending.put(player.getUniqueId(), gameId);
        int after = currentCount + 1;
        player.sendMessage(Component.text("[RIMS] 已加入 " + gameId.displayName() + " 候场名单（" + after + "/" + game.maxPlayers() + "）。", NamedTextColor.GREEN));
        if (core.plan().isActiveFor(gameId)) {
            core.music().playLobbyFor(List.of(player));
        }
        return true;
    }

    public boolean leave(Player player) {
        GameId removed = pending.remove(player.getUniqueId());
        if (removed == null) {
            player.sendMessage(Component.text("[RIMS] 你当前没有报名任何玩法。", NamedTextColor.YELLOW));
            return false;
        }
        core.music().stopFor(player);
        player.sendMessage(Component.text("[RIMS] 已退出 " + removed.displayName() + " 候场名单。", NamedTextColor.GRAY));
        return true;
    }

    public boolean leaveGame(Player player, GameId gameId) {
        GameId current = pending.get(player.getUniqueId());
        if (current != gameId) {
            player.sendMessage(Component.text("[RIMS] 你当前未报名 " + gameId.displayName() + "。", NamedTextColor.YELLOW));
            return false;
        }
        pending.remove(player.getUniqueId());
        core.music().stopFor(player);
        player.sendMessage(Component.text("[RIMS] 已退出 " + gameId.displayName() + " 候场名单。", NamedTextColor.GRAY));
        return true;
    }

    /**
     * 入场时消费报名身份（不碰玩法自身参赛身份）。
     */
    public void consume(Player player) {
        pending.remove(player.getUniqueId());
    }

    public void removePlayer(UUID playerId) {
        pending.remove(playerId);
    }

    public void removeAllForGame(GameId gameId) {
        pending.entrySet().removeIf(e -> e.getValue() == gameId);
    }

    /**
     * 剔除报名后切为创造/旁观者等不符合资格的玩家。
     */
    public void pruneIneligible(GameId gameId) {
        Optional<RimsGame> gameOpt = core.games().get(gameId);
        if (gameOpt.isEmpty() || !gameOpt.get().requiresSurvivalOrAdventure()) {
            return;
        }
        for (Player player : getOnlinePending(gameId)) {
            if (!isSurvivalOrAdventure(player)) {
                pending.remove(player.getUniqueId());
                player.sendMessage(Component.text("[RIMS] 你已切换为创造/旁观模式，自动移出 " + gameId.displayName() + " 候场名单。", NamedTextColor.YELLOW));
            }
        }
    }

    public void announceStart(PlanContext ctx) {
        GameId gameId = ctx.gameId();
        lastAnnouncedSeconds.put(gameId, -1);
        RimsGame game = core.games().get(gameId).orElse(null);
        int min = game == null ? 1 : game.minPlayers();
        int max = game == null ? 100 : game.maxPlayers();
        int count = countOnlinePending(gameId);
        int sec = (ctx.remainingTicks() + 19) / 20;

        Component joinBtn = Component.text("[点击报名]", NamedTextColor.GREEN, TextDecoration.BOLD)
            .clickEvent(ClickEvent.runCommand("/" + gameId.key() + " join"))
            .hoverEvent(HoverEvent.showText(Component.text("点击加入 " + gameId.displayName() + " 报名队列", NamedTextColor.GREEN)));
        Component leaveBtn = Component.text("[退出报名]", NamedTextColor.RED)
            .clickEvent(ClickEvent.runCommand("/" + gameId.key() + " leave"))
            .hoverEvent(HoverEvent.showText(Component.text("点击退出当前报名队列", NamedTextColor.RED)));

        Component msg = Component.text("[RIMS] ", NamedTextColor.AQUA)
            .append(Component.text(gameId.displayName() + " 报名开始！", NamedTextColor.GOLD, TextDecoration.BOLD))
            .append(Component.text(" 倒计时 " + sec + " 秒（人数 " + count + "，要求 " + min + "~" + max + "） ", NamedTextColor.WHITE))
            .append(joinBtn)
            .append(Component.space())
            .append(leaveBtn);

        Bukkit.broadcast(msg);
    }

    public void announceTick(PlanContext ctx) {
        int ticks = ctx.remainingTicks();
        if (ticks <= 0 || ticks % 20 != 0) {
            return;
        }
        int sec = ticks / 20;
        GameId gameId = ctx.gameId();
        if (sec == lastAnnouncedSeconds.getOrDefault(gameId, -1)) {
            return;
        }
        if (sec == 30 || sec == 15 || sec == 10 || (sec >= 1 && sec <= 5)) {
            lastAnnouncedSeconds.put(gameId, sec);
            int count = countOnlinePending(gameId);
            Bukkit.broadcast(Component.text(
                "[RIMS] " + gameId.displayName() + " 还有 " + sec + " 秒发车（当前已报名 " + count + " 人）",
                sec <= 5 ? NamedTextColor.GOLD : NamedTextColor.AQUA
            ));
        }
    }

    /**
     * 入场前统一校验人数。不合格则置 plan_reject + abortSilent，保留报名名单。
     */
    public boolean admitCheck(PlanContext ctx) {
        GameId gameId = ctx.gameId();
        RimsGame game = core.games().get(gameId).orElse(null);
        if (game == null) {
            ctx.reject(true);
            return false;
        }
        int count = countOnlinePending(gameId);
        int min = game.minPlayers();
        int max = game.maxPlayers();
        if (count < min) {
            removeAllForGame(gameId);
            Bukkit.broadcast(Component.text(
                "[RIMS] " + gameId.displayName() + " 报名人数不足（当前 " + count + " 人，最少需要 " + min + " 人），取消本次发车，已释放报名名单。",
                NamedTextColor.YELLOW
            ));
            ctx.reject(true);
            return false;
        }
        if (count > max) {
            removeAllForGame(gameId);
            Bukkit.broadcast(Component.text(
                "[RIMS] " + gameId.displayName() + " 报名人数超过上限（当前 " + count + " 人，最多 " + max + " 人），取消本次发车，已释放报名名单。",
                NamedTextColor.YELLOW
            ));
            ctx.reject(true);
            return false;
        }
        return true;
    }

    private static boolean isSurvivalOrAdventure(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }
}
