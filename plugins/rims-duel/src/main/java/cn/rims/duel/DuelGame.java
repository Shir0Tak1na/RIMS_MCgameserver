package cn.rims.duel;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanRequest;
import cn.rims.trace.PlayerTraceStats;
import cn.rims.trace.RimsTracePlugin;
import cn.rims.trace.TraceSessionConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.potion.PotionEffect;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 1v1 Duel 完整状态机与 RimsGame 接入实现（5 模式 + 观战 + 满 2 人提前发车 + 3 秒冻结倒计时 + 战报结算）。
 */
public final class DuelGame implements RimsGame, Listener {
    public enum State {
        IDLE("空闲"),
        SIGNUP("报名中"),
        FREEZE("开战倒计时"),
        FIGHTING("激战中");

        final String label;

        State(String label) {
            this.label = label;
        }
    }

    private final DuelPlugin plugin;
    private final RimsCorePlugin core;
    private final DuelArena arena = new DuelArena();

    private State state = State.IDLE;
    private DuelMode mode = DuelMode.CLASSIC;
    private UUID fighterA;
    private UUID fighterB;
    private final Set<UUID> spectators = new HashSet<>();
    private int freezeTicks = 0;
    private int fightTicks = 0;

    public DuelGame(DuelPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
    }

    @Override
    public GameId id() {
        return GameId.DUEL;
    }

    @Override
    public boolean isRunning() {
        return state != State.IDLE;
    }

    @Override
    public int minPlayers() {
        return 2;
    }

    @Override
    public int maxPlayers() {
        return 2;
    }

    @Override
    public String checkJoinBlockedReason(Player player) {
        if (state == State.FREEZE || state == State.FIGHTING) {
            return "1v1 单挑正在进行中，可使用 /duel spec 观战。";
        }
        return null;
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(DuelArena.WORLD_NAME, ArenaWorldType.VOID);
    }

    public boolean startSignup(DuelMode selectedMode) {
        this.mode = selectedMode;
        int ticks = Math.max(1, plugin.getConfig().getInt("signup-time-seconds", 60)) * 20;
        return core.plan().open(PlanRequest.signup(GameId.DUEL, true, ticks, 0));
    }

    public void broadcastModeSelector() {
        Component msg = Component.text("[Duel] 请选择 1v1 模式：", NamedTextColor.GOLD, TextDecoration.BOLD);
        for (DuelMode m : DuelMode.values()) {
            msg = msg.append(Component.space())
                .append(Component.text("[" + m.key() + "]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/duel start " + m.key())));
        }
        Bukkit.broadcast(msg);
    }

    public void joinSpectate(Player player) {
        if (state != State.FREEZE && state != State.FIGHTING) {
            player.sendMessage(Component.text("[Duel] 当前没有正在进行的单挑对局。", NamedTextColor.YELLOW));
            return;
        }
        if (player.getUniqueId().equals(fighterA) || player.getUniqueId().equals(fighterB)) {
            player.sendMessage(Component.text("[Duel] 你正在参赛中，无法切换观战。", NamedTextColor.RED));
            return;
        }
        spectators.add(player.getUniqueId());
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(arena.spectatorSpawn(arenaWorld()));
        player.sendMessage(Component.text("[Duel] 已进入观战模式，输入 /duel unspec 退出。", NamedTextColor.GREEN));
    }

    public void leaveSpectate(Player player) {
        if (!spectators.remove(player.getUniqueId())) {
            player.sendMessage(Component.text("[Duel] 你当前不在观战中。", NamedTextColor.YELLOW));
            return;
        }
        player.setGameMode(GameMode.ADVENTURE);
        core.dimensions().sendToLobby(player);
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.state = State.SIGNUP;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        World world = arenaWorld();
        DuelArena.MapId map = arena.pickNextMap(mode.isSumoPool());
        arena.build(plugin, core.structures(), world, map);
        core.plan().markReady(GameId.DUEL);
    }

    @Override
    public void onPlanCountdownTick(PlanContext ctx) {
        // 满 2 人提前开打
        if (ctx.isReady() && core.signup().countOnlinePending(GameId.DUEL) >= 2 && ctx.remainingTicks() > 20) {
            ctx.setTotalTicks(20);
        }
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> players = new ArrayList<>();
        for (Player p : core.signup().getOnlinePending(GameId.DUEL)) {
            players.add(p);
            core.signup().consume(p);
            if (players.size() == 2) break;
        }
        if (players.size() < 2) {
            stopGame(true);
            return;
        }

        Player pA = players.get(0);
        Player pB = players.get(1);
        this.fighterA = pA.getUniqueId();
        this.fighterB = pB.getUniqueId();
        this.spectators.clear();
        this.state = State.FREEZE;
        this.freezeTicks = plugin.getConfig().getInt("freeze-countdown-seconds", 3) * 20;
        this.fightTicks = 0;

        World world = arenaWorld();
        if (mode.disableNaturalRegen()) {
            core.gameRules().acquire(world, GameRules.NATURAL_HEALTH_REGENERATION, "duel", false);
        }

        RimsTracePlugin tracePlugin = RimsTracePlugin.get();
        if (tracePlugin != null) {
            tracePlugin.trace().configure(new TraceSessionConfig(null, null, null, false));
            tracePlugin.trace().resetAll();
        }

        prepareFighter(pA, arena.spawnA(world, mode.isSumoPool()), true);
        prepareFighter(pB, arena.spawnB(world, mode.isSumoPool()), false);
        if (tracePlugin != null) {
            tracePlugin.trace().enablePlayer(pA);
            tracePlugin.trace().enablePlayer(pB);
        }

        Component specBtn = Component.text("[点击观战]", NamedTextColor.GREEN, TextDecoration.BOLD)
            .clickEvent(ClickEvent.runCommand("/duel spec"));
        Bukkit.broadcast(Component.text(
            "[Duel] " + pA.getName() + " VS " + pB.getName() + " ｜ 模式：" + mode.label() + " ｜ 地图：" + arena.currentMap().label + " ",
            NamedTextColor.GOLD
        ).append(specBtn));
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        if (core.plan().isActiveFor(GameId.DUEL)) {
            core.plan().cancel(GameId.DUEL);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;

        World world = Bukkit.getWorld(DuelArena.WORLD_NAME);
        if (world != null) {
            core.gameRules().release(world, GameRules.NATURAL_HEALTH_REGENERATION, "duel");
        }

        RimsTracePlugin tracePlugin = RimsTracePlugin.get();
        for (UUID id : ofNullable(fighterA, fighterB)) {
            if (tracePlugin != null) tracePlugin.trace().disablePlayer(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) resetAndReturn(p);
        }
        for (UUID id : new HashSet<>(spectators)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) resetAndReturn(p);
        }
        fighterA = null;
        fighterB = null;
        spectators.clear();
        core.dimensions().evacuateWorld(DuelArena.WORLD_NAME);

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[Duel] 本场单挑已中止。", NamedTextColor.YELLOW));
        }
    }

    public void tick() {
        if (state == State.FREEZE) {
            if (freezeTicks % 20 == 0 && freezeTicks > 0) {
                int sec = freezeTicks / 20;
                Title t = Title.title(
                    Component.text(String.valueOf(sec), NamedTextColor.GOLD, TextDecoration.BOLD),
                    Component.text("准备开战！", NamedTextColor.GRAY),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(100))
                );
                for (UUID id : ofNullable(fighterA, fighterB)) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) {
                        p.showTitle(t);
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, 1.0f);
                    }
                }
            }
            freezeTicks--;
            if (freezeTicks <= 0) {
                this.state = State.FIGHTING;
                for (UUID id : ofNullable(fighterA, fighterB)) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) {
                        p.showTitle(Title.title(Component.text("FIGHT!", NamedTextColor.RED, TextDecoration.BOLD), Component.empty()));
                        p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.4f);
                    }
                }
            }
            return;
        }

        if (state != State.FIGHTING) return;
        fightTicks++;

        // 虚空掉落判定
        for (UUID id : ofNullable(fighterA, fighterB)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.getLocation().getY() <= DuelArena.BASE_Y - 12) {
                UUID winner = id.equals(fighterA) ? fighterB : fighterA;
                finishMatch(winner, "击落虚空");
                return;
            }
        }

        // Crossbow 定时补给与升级（1/3/5/7 分钟）
        if (mode == DuelMode.CROSSBOW && (fightTicks == 1200 || fightTicks == 3600 || fightTicks == 6000 || fightTicks == 8400)) {
            for (UUID id : ofNullable(fighterA, fighterB)) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    p.getInventory().addItem(new ItemStack(Material.ARROW, 16), new ItemStack(Material.GOLDEN_APPLE, 1));
                    p.sendMessage(Component.text("[Duel] 阶段补给已发放！", NamedTextColor.AQUA));
                }
            }
        }

        int timeoutTicks = plugin.getConfig().getInt("match-timeout-seconds", 600) * 20;
        if (fightTicks >= timeoutTicks) {
            finishMatch(null, "超时平局");
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (state != State.FREEZE) return;
        UUID id = event.getPlayer().getUniqueId();
        if (!id.equals(fighterA) && !id.equals(fighterB)) return;
        if (event.hasChangedPosition()) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (from.getX() != to.getX() || from.getZ() != to.getZ()) {
                event.setTo(new Location(from.getWorld(), from.getX(), to.getY(), from.getZ(), to.getYaw(), to.getPitch()));
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (state != State.FIGHTING) return;
        UUID id = event.getPlayer().getUniqueId();
        if (!id.equals(fighterA) && !id.equals(fighterB)) return;
        event.getDrops().clear();
        UUID winner = id.equals(fighterA) ? fighterB : fighterA;
        finishMatch(winner, "击杀");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (state != State.FREEZE && state != State.FIGHTING) return;
        UUID id = event.getPlayer().getUniqueId();
        if (id.equals(fighterA) || id.equals(fighterB)) {
            UUID winner = id.equals(fighterA) ? fighterB : fighterA;
            finishMatch(winner, "对手断线");
        }
    }

    private void finishMatch(UUID winnerId, String reason) {
        Player pA = fighterA == null ? null : Bukkit.getPlayer(fighterA);
        Player pB = fighterB == null ? null : Bukkit.getPlayer(fighterB);
        String nameA = pA == null ? "A" : pA.getName();
        String nameB = pB == null ? "B" : pB.getName();

        if (winnerId == null) {
            Bukkit.broadcast(Component.text("[Duel] " + nameA + " 与 " + nameB + " 战成平局（" + reason + "）！", NamedTextColor.YELLOW, TextDecoration.BOLD));
        } else {
            Player w = Bukkit.getPlayer(winnerId);
            String wName = w == null ? "胜者" : w.getName();
            double hp = w == null ? 0.0 : w.getHealth();
            Bukkit.broadcast(Component.text(
                String.format(Locale.ROOT, "[Duel] %s 赢得 1v1 胜利（%s，剩余血量 %.1f ❤）！", wName, reason, hp / 2.0),
                NamedTextColor.GOLD, TextDecoration.BOLD
            ));
        }

        RimsTracePlugin tracePlugin = RimsTracePlugin.get();
        if (tracePlugin != null && fighterA != null && fighterB != null) {
            PlayerTraceStats sA = tracePlugin.trace().stats(fighterA).orElse(null);
            PlayerTraceStats sB = tracePlugin.trace().stats(fighterB).orElse(null);
            if (sA != null && sB != null) {
                Bukkit.broadcast(Component.text(
                    String.format(Locale.ROOT, "[Duel 战报] %s：输出 %.1f / 回复 %.1f ｜ %s：输出 %.1f / 回复 %.1f",
                        nameA, sA.totalDealt(), sA.totalHealed(), nameB, sB.totalDealt(), sB.totalHealed()),
                    NamedTextColor.AQUA
                ));
            }
        }
        stopGame(true);
    }

    private void prepareFighter(Player p, Location spawn, boolean isRed) {
        core.transfer().leavePitIfNeeded(p);
        p.getInventory().clear();
        for (PotionEffect eff : p.getActivePotionEffects()) {
            p.removePotionEffect(eff.getType());
        }
        p.setGameMode(GameMode.SURVIVAL);
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.setSaturation(20.0f);
        p.teleport(spawn);
        equipKit(p, isRed);
    }

    private void equipKit(Player p, boolean isRed) {
        switch (mode) {
            case CLASSIC -> {
                p.getInventory().setArmorContents(new ItemStack[]{
                    new ItemStack(Material.IRON_BOOTS), new ItemStack(Material.IRON_LEGGINGS),
                    new ItemStack(Material.IRON_CHESTPLATE), new ItemStack(Material.IRON_HELMET)
                });
                p.getInventory().addItem(new ItemStack(Material.IRON_SWORD), new ItemStack(Material.IRON_AXE), new ItemStack(Material.COOKED_BEEF, 16));
                p.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));
            }
            case SUMO -> {
                // 空手互推
            }
            case BUILDUHC -> {
                p.getInventory().setArmorContents(new ItemStack[]{
                    new ItemStack(Material.DIAMOND_BOOTS), new ItemStack(Material.DIAMOND_LEGGINGS),
                    new ItemStack(Material.DIAMOND_CHESTPLATE), new ItemStack(Material.DIAMOND_HELMET)
                });
                p.getInventory().addItem(
                    new ItemStack(Material.DIAMOND_SWORD), new ItemStack(Material.BOW),
                    new ItemStack(Material.DIAMOND_PICKAXE), new ItemStack(Material.COBBLESTONE, 64),
                    new ItemStack(Material.WATER_BUCKET), new ItemStack(Material.LAVA_BUCKET),
                    new ItemStack(Material.GOLDEN_APPLE, 6), new ItemStack(Material.ARROW, 32)
                );
            }
            case ARCHER -> {
                p.getInventory().setArmorContents(new ItemStack[]{
                    new ItemStack(Material.IRON_BOOTS), new ItemStack(Material.IRON_LEGGINGS),
                    new ItemStack(Material.IRON_CHESTPLATE), new ItemStack(Material.IRON_HELMET)
                });
                ItemStack bow = new ItemStack(Material.BOW);
                ItemMeta bm = bow.getItemMeta();
                if (bm != null) {
                    bm.addEnchant(Enchantment.POWER, 1, true);
                    bm.addEnchant(Enchantment.INFINITY, 1, true);
                    bm.setUnbreakable(true);
                    bow.setItemMeta(bm);
                }
                p.getInventory().addItem(bow, new ItemStack(Material.COOKED_BEEF, 16), new ItemStack(Material.ARROW, 1));
            }
            case CROSSBOW -> {
                Color color = isRed ? Color.RED : Color.AQUA;
                p.getInventory().setHelmet(dyed(Material.LEATHER_HELMET, color));
                p.getInventory().setChestplate(dyed(Material.LEATHER_CHESTPLATE, color));
                p.getInventory().setLeggings(dyed(Material.LEATHER_LEGGINGS, color));
                p.getInventory().setBoots(dyed(Material.LEATHER_BOOTS, color));
                ItemStack xbow = new ItemStack(Material.CROSSBOW);
                ItemMeta xm = xbow.getItemMeta();
                if (xm != null) {
                    xm.addEnchant(Enchantment.QUICK_CHARGE, 3, true);
                    xm.setUnbreakable(true);
                    xbow.setItemMeta(xm);
                }
                p.getInventory().addItem(
                    xbow, new ItemStack(Material.STONE_SWORD), new ItemStack(Material.STONE_PICKAXE),
                    new ItemStack(Material.BRICKS, 64), new ItemStack(Material.ENDER_PEARL, 2),
                    new ItemStack(Material.GOLDEN_APPLE, 3), new ItemStack(Material.ARROW, 64)
                );
            }
        }
    }

    private static ItemStack dyed(Material mat, Color color) {
        ItemStack stack = new ItemStack(mat);
        if (stack.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            meta.setUnbreakable(true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void resetAndReturn(Player p) {
        p.getInventory().clear();
        for (PotionEffect eff : p.getActivePotionEffects()) {
            p.removePotionEffect(eff.getType());
        }
        p.setGameMode(GameMode.ADVENTURE);
        core.dimensions().sendToLobby(p);
    }

    private static List<UUID> ofNullable(UUID a, UUID b) {
        List<UUID> list = new ArrayList<>(2);
        if (a != null) list.add(a);
        if (b != null) list.add(b);
        return list;
    }

    @Override
    public String probeSummary() {
        return String.format("Duel：状态=%s ｜ 模式=%s ｜ 地图=%s", state.label, mode.label(), arena.currentMap().label);
    }
}
