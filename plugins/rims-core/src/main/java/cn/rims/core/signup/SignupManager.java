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
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 通用报名与候场管理器（支持多玩法并行开房）：
 * - 每名玩家同一时间只能报名一个玩法；正在场地内对局中的玩家不可报名其他玩法
 * - 报名成功后自动将物品栏替换为第 9 格「退出报名」红床（右键 3 秒倒计时退出，3 秒内再次右键取消退出）
 * - 退出报名或取消发车时自动恢复原大厅物品栏
 */
public final class SignupManager implements Listener {
    private final RimsCorePlugin core;
    private final NamespacedKey leaveBedKey;
    private final Map<UUID, GameId> pending = new HashMap<>();
    private final Map<GameId, Integer> lastAnnouncedSeconds = new EnumMap<>(GameId.class);
    private final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();
    private final Map<UUID, BukkitTask> leaveCountdowns = new HashMap<>();

    public SignupManager(RimsCorePlugin core) {
        this.core = core;
        this.leaveBedKey = new NamespacedKey(core, "signup_leave_bed");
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

    public boolean joinCurrentPlan(Player player) {
        Optional<PlanContext> current = core.plan().current();
        if (current.isEmpty()) {
            player.sendMessage(Component.text("[RIMS] 当前没有正在报名的玩法，请使用对应玩法的报名命令（如 /colorparty join）进行预报名。", NamedTextColor.YELLOW));
            return false;
        }
        return join(player, current.get().gameId());
    }

    public boolean join(Player player, GameId gameId) {
        Optional<RimsGame> gameOpt = core.games().get(gameId);
        if (gameOpt.isEmpty()) {
            player.sendMessage(Component.text("[RIMS] 该玩法未安装或未启用。", NamedTextColor.RED));
            return false;
        }
        RimsGame game = gameOpt.get();

        String curWorld = player.getWorld().getName();
        if (core.dimensions().managedArenas().containsKey(curWorld) && !curWorld.equals("pit_arena")) {
            player.sendMessage(Component.text("[RIMS] 你当前正在其他玩法场地中，请先结束或返回大厅后再报名。", NamedTextColor.RED));
            return false;
        }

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

        String blocked = game.checkJoinBlockedReason(player);
        if (blocked != null) {
            player.sendMessage(Component.text("[RIMS] " + blocked, NamedTextColor.RED));
            return false;
        }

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
        equipWaitingBed(player);
        int after = currentCount + 1;
        player.sendMessage(Component.text("[RIMS] 已加入 " + gameId.displayName() + " 候场名单（" + after + "/" + game.maxPlayers() + "），右键第 9 格红床可退出报名。", NamedTextColor.GREEN));
        if (core.plan().isActiveFor(gameId)) {
            core.music().playLobbyFor(List.of(player));
        }
        return true;
    }

    public boolean leave(Player player) {
        UUID id = player.getUniqueId();
        cancelLeaveCountdown(id);
        GameId removed = pending.remove(id);
        if (removed == null) {
            player.sendMessage(Component.text("[RIMS] 你当前没有报名任何玩法。", NamedTextColor.YELLOW));
            return false;
        }
        core.music().stopFor(player);
        restoreLobbyInventory(player);
        player.sendMessage(Component.text("[RIMS] 已退出 " + removed.displayName() + " 候场名单。", NamedTextColor.GRAY));
        return true;
    }

    public boolean leaveGame(Player player, GameId gameId) {
        UUID id = player.getUniqueId();
        GameId current = pending.get(id);
        if (current != gameId) {
            player.sendMessage(Component.text("[RIMS] 你当前未报名 " + gameId.displayName() + "。", NamedTextColor.YELLOW));
            return false;
        }
        cancelLeaveCountdown(id);
        pending.remove(id);
        core.music().stopFor(player);
        restoreLobbyInventory(player);
        player.sendMessage(Component.text("[RIMS] 已退出 " + gameId.displayName() + " 候场名单。", NamedTextColor.GRAY));
        return true;
    }

    /**
     * 入场时消费报名身份（不恢复大厅物品栏，由玩法接管发装）。
     */
    public void consume(Player player) {
        UUID id = player.getUniqueId();
        cancelLeaveCountdown(id);
        pending.remove(id);
        savedInventories.remove(id);
    }

    public void removePlayer(UUID playerId) {
        cancelLeaveCountdown(playerId);
        pending.remove(playerId);
        Player p = Bukkit.getPlayer(playerId);
        if (p != null && p.isOnline()) {
            restoreLobbyInventory(p);
        } else {
            savedInventories.remove(playerId);
        }
    }

    public void removeAllForGame(GameId gameId) {
        List<UUID> targets = new ArrayList<>();
        for (var e : pending.entrySet()) {
            if (e.getValue() == gameId) {
                targets.add(e.getKey());
            }
        }
        for (UUID id : targets) {
            cancelLeaveCountdown(id);
            pending.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) {
                restoreLobbyInventory(p);
            } else {
                savedInventories.remove(id);
            }
        }
    }

    public void pruneIneligible(GameId gameId) {
        Optional<RimsGame> gameOpt = core.games().get(gameId);
        if (gameOpt.isEmpty() || !gameOpt.get().requiresSurvivalOrAdventure()) {
            return;
        }
        for (Player player : getOnlinePending(gameId)) {
            if (!isSurvivalOrAdventure(player)) {
                UUID id = player.getUniqueId();
                cancelLeaveCountdown(id);
                pending.remove(id);
                restoreLobbyInventory(player);
                player.sendMessage(Component.text("[RIMS] 你已切换为创造/旁观模式，自动移出 " + gameId.displayName() + " 候场名单。", NamedTextColor.YELLOW));
            }
        }
    }

    /**
     * 公屏播报：xxx 发起了 xxx 倒计时 xx 秒 (x/x) [点击加入]
     */
    public void announceStart(PlanContext ctx) {
        GameId gameId = ctx.gameId();
        lastAnnouncedSeconds.put(gameId, -1);
        RimsGame game = core.games().get(gameId).orElse(null);
        int max = game == null ? 100 : game.maxPlayers();
        int count = countOnlinePending(gameId);
        int sec = (ctx.remainingTicks() + 19) / 20;
        String initiator = core.plan().initiatorFor(gameId);

        Component joinBtn = Component.text("[点击加入]", NamedTextColor.GREEN, TextDecoration.BOLD)
            .clickEvent(ClickEvent.runCommand("/" + gameId.key() + " join"))
            .hoverEvent(HoverEvent.showText(Component.text("点击加入 " + gameId.displayName() + " 报名队列", NamedTextColor.GREEN)));

        Component msg = Component.text("[RIMS] ", NamedTextColor.AQUA)
            .append(Component.text(initiator, NamedTextColor.YELLOW, TextDecoration.BOLD))
            .append(Component.text(" 发起了 ", NamedTextColor.WHITE))
            .append(Component.text(gameId.displayName(), NamedTextColor.GOLD, TextDecoration.BOLD))
            .append(Component.text(" 倒计时 " + sec + " 秒 (" + count + "/" + max + ") ", NamedTextColor.WHITE))
            .append(joinBtn);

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
            RimsGame game = core.games().get(gameId).orElse(null);
            int max = game == null ? 100 : game.maxPlayers();
            Bukkit.broadcast(Component.text(
                "[RIMS] " + gameId.displayName() + " 还有 " + sec + " 秒发车 (" + count + "/" + max + ")",
                sec <= 5 ? NamedTextColor.GOLD : NamedTextColor.AQUA
            ));
        }
    }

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

    // ------------------------------------------------------------------
    // 候场第 9 格「退出报名」红床（右键 3 秒倒计时退出，再次右键取消）
    // ------------------------------------------------------------------

    private void equipWaitingBed(Player player) {
        if (player.getGameMode() == GameMode.CREATIVE) return;
        String curWorld = player.getWorld().getName();
        if (core.dimensions().managedArenas().containsKey(curWorld)) return;

        UUID id = player.getUniqueId();
        if (!savedInventories.containsKey(id)) {
            ItemStack[] raw = player.getInventory().getContents();
            ItemStack[] copy = new ItemStack[raw.length];
            for (int i = 0; i < raw.length; i++) {
                copy[i] = raw[i] == null ? null : raw[i].clone();
            }
            savedInventories.put(id, copy);
        }
        player.getInventory().clear();
        player.getInventory().setItem(8, createLeaveBed());
        player.updateInventory();
    }

    private void restoreLobbyInventory(Player player) {
        ItemStack[] saved = savedInventories.remove(player.getUniqueId());
        if (saved != null) {
            player.getInventory().setContents(saved);
            player.updateInventory();
            return;
        }
        // 兜底：若未记录快照但身上有红床，仅清除红床
        ItemStack slot8 = player.getInventory().getItem(8);
        if (isLeaveBed(slot8)) {
            player.getInventory().setItem(8, null);
            player.updateInventory();
        }
    }

    private ItemStack createLeaveBed() {
        ItemStack bed = new ItemStack(Material.RED_BED, 1);
        ItemMeta meta = bed.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("退出报名", NamedTextColor.RED, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("右键：3 秒后退出当前报名", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("3 秒内再次右键：取消退出", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(leaveBedKey, PersistentDataType.BYTE, (byte) 1);
            bed.setItemMeta(meta);
        }
        return bed;
    }

    private boolean isLeaveBed(ItemStack item) {
        if (item == null || item.getType() != Material.RED_BED || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(leaveBedKey, PersistentDataType.BYTE);
    }

    private void cancelLeaveCountdown(UUID id) {
        BukkitTask task = leaveCountdowns.remove(id);
        if (task != null) {
            task.cancel();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRightClickLeaveBed(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        if (!isLeaveBed(item)) return;
        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (!pending.containsKey(id)) {
            restoreLobbyInventory(player);
            return;
        }

        // 3 秒内再次右键 -> 取消退出
        BukkitTask existing = leaveCountdowns.remove(id);
        if (existing != null) {
            existing.cancel();
            player.sendActionBar(Component.text("已取消退出报名", NamedTextColor.GREEN, TextDecoration.BOLD));
            player.sendMessage(Component.text("[RIMS] 已取消退出报名。", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
            return;
        }

        // 开始 3 秒退出倒计时
        final int[] left = {3};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(core, () -> {
            if (!player.isOnline() || !pending.containsKey(id)) {
                cancelLeaveCountdown(id);
                return;
            }
            if (left[0] > 0) {
                player.sendActionBar(Component.text(
                    "将在 " + left[0] + " 秒后退出报名（再次右键红床取消）",
                    NamedTextColor.YELLOW, TextDecoration.BOLD
                ));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 0.8f + (3 - left[0]) * 0.2f);
                left[0]--;
                return;
            }
            cancelLeaveCountdown(id);
            leave(player);
            player.sendActionBar(Component.text("已退出报名", NamedTextColor.GRAY));
        }, 0L, 20L);
        leaveCountdowns.put(id, task);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDropLeaveBed(PlayerDropItemEvent event) {
        if (isLeaveBed(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClickLeaveBed(InventoryClickEvent event) {
        if (isLeaveBed(event.getCurrentItem()) || isLeaveBed(event.getCursor())) {
            event.setCancelled(true);
        }
    }

    private static boolean isSurvivalOrAdventure(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }
}
