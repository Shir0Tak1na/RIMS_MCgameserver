package cn.rims.colorparty;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanMode;
import cn.rims.core.plan.PlanRequest;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 色盲派对状态机与 RimsGame 接入实现。
 */
public final class ColorPartyGame implements RimsGame, Listener {
    public enum State {
        IDLE(0, "空闲"),
        PREPARING(1, "备场"),
        COUNTDOWN(2, "倒计时"),
        ROUND_WAIT(3, "寻找颜色"),
        COLLAPSING(4, "坍塌掉落"),
        ROUND_GAP(5, "回合间隔"),
        GAME_OVER(6, "结算中");

        final int code;
        final String label;

        State(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final ColorPartyPlugin plugin;
    private final RimsCorePlugin core;
    private final ColorPartyArena arena = new ColorPartyArena();

    private State state = State.IDLE;
    private int round = 0;
    private int timerTicks = 0;
    private int maxTimerTicks = 1;
    private ColorTile targetTile;
    private boolean testMode = false;

    private final Set<UUID> joinedPlayers = new HashSet<>();
    private final Set<UUID> alivePlayers = new HashSet<>();
    private BossBar roundBar;

    public ColorPartyGame(ColorPartyPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
    }

    @Override
    public GameId id() {
        return GameId.COLORPARTY;
    }

    @Override
    public boolean isRunning() {
        return state != State.IDLE;
    }

    @Override
    public int minPlayers() {
        return Math.max(1, plugin.getConfig().getInt("min-players", 2));
    }

    @Override
    public int maxPlayers() {
        return Math.max(minPlayers(), plugin.getConfig().getInt("max-players", 100));
    }

    @Override
    public boolean requiresSurvivalOrAdventure() {
        return true;
    }

    @Override
    public String checkJoinBlockedReason(Player player) {
        if (state.code >= State.ROUND_WAIT.code) {
            return "色盲派对正在进行中，暂时无法报名。";
        }
        return null;
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(ColorPartyArena.WORLD_NAME, ArenaWorldType.OCEAN_BEDROCK);
    }

    /**
     * 正常开启报名（mode1, parallel=0：先建棋盘，就绪后开始 60 秒倒计时）。
     */
    public boolean startSignup() {
        int ticks = core.plan().resolveLobbySeconds(plugin.getConfig().getInt("lobby-time-seconds", 0)) * 20;
        this.testMode = false;
        return core.plan().open(PlanRequest.signup(GameId.COLORPARTY, false, ticks, 400));
    }

    /**
     * 调试直开（mode2，允许单人，3 秒后直接进场）。
     */
    public boolean startTest() {
        this.testMode = true;
        return core.plan().open(PlanRequest.direct(GameId.COLORPARTY, false, 60, 400, false));
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.state = State.PREPARING;
        this.testMode = ctx.mode() == PlanMode.DIRECT;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        World world = arenaWorld();
        int clumpStart = plugin.getConfig().getInt("clump-start", 4);
        arena.generate(world, clumpStart);
        core.plan().markReady(GameId.COLORPARTY);
    }

    @Override
    public void onPlanCountdownStart(PlanContext ctx) {
        this.state = State.COUNTDOWN;
        hideRoundBar();
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> participants = new ArrayList<>();
        if (ctx.isSignupMode()) {
            for (Player p : core.signup().getOnlinePending(GameId.COLORPARTY)) {
                participants.add(p);
                core.signup().consume(p);
            }
        } else {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
                    participants.add(p);
                }
            }
        }

        if (participants.isEmpty()) {
            Bukkit.broadcast(Component.text("[色盲派对] 没有符合条件的参赛玩家，取消开局。", NamedTextColor.YELLOW));
            stopGame(true);
            return;
        }

        World world = arenaWorld();
        boolean pvp = plugin.getConfig().getBoolean("pvp", false);
        core.gameRules().acquire(world, GameRules.PVP, "colorparty", pvp);

        joinedPlayers.clear();
        alivePlayers.clear();
        for (Player p : participants) {
            core.transfer().leavePitIfNeeded(p);
            joinedPlayers.add(p.getUniqueId());
            alivePlayers.add(p.getUniqueId());
            preparePlayer(p, world);
        }

        this.round = 0;
        startNextRound(false);
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        if (core.plan().isActiveFor(GameId.COLORPARTY)) {
            core.plan().cancel(GameId.COLORPARTY, silent);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;
        round = 0;
        timerTicks = 0;
        targetTile = null;
        hideRoundBar();

        World world = Bukkit.getWorld(ColorPartyArena.WORLD_NAME);
        if (world != null) {
            core.gameRules().release(world, GameRules.PVP, "colorparty");
            arena.clear(world);
        }
        for (UUID id : new HashSet<>(joinedPlayers)) {
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        core.dimensions().evacuateWorld(ColorPartyArena.WORLD_NAME);
        joinedPlayers.clear();
        alivePlayers.clear();
        core.music().stopAll();

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[色盲派对] 本局已中止，所有玩家已返回大厅。", NamedTextColor.YELLOW));
        }
    }

    public void debugBuildNow() {
        World world = arenaWorld();
        arena.generate(world, plugin.getConfig().getInt("clump-start", 4));
    }

    public boolean debugSkipRound() {
        if (state == State.ROUND_WAIT) {
            timerTicks = 1;
            return true;
        }
        return false;
    }

    public void tick() {
        if (state == State.IDLE || state == State.PREPARING || state == State.COUNTDOWN) {
            return;
        }

        // 移除离线玩家；若房间内已无任何在线玩家则先结算再结束
        alivePlayers.removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
        if (alivePlayers.isEmpty()) {
            Bukkit.broadcast(Component.text(
                "[色盲派对] 房间内已无玩家，本局结算（最终推进至第 " + round + " 轮）并自动结束。",
                NamedTextColor.YELLOW
            ));
            stopGame(true);
            return;
        }

        switch (state) {
            case ROUND_WAIT -> {
                timerTicks--;
                updateRoundBar();
                if (timerTicks <= 0) {
                    collapseFloor();
                }
            }
            case COLLAPSING -> {
                checkFallEliminations();
                timerTicks--;
                updateRoundBar();
                if (timerTicks <= 0) {
                    resolveRound();
                }
            }
            case ROUND_GAP -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    startNextRound(plugin.getConfig().getBoolean("regen-floor-each-round", true));
                }
            }
            case GAME_OVER -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    stopGame(true);
                }
            }
            default -> {}
        }
    }

    private void preparePlayer(Player player, World world) {
        core.cleanup().resetToCleanState(player, GameMode.ADVENTURE, true);
        Location spawn = arena.randomSpawnLocation(world);
        player.teleport(spawn);
        player.setRespawnLocation(new Location(world, 0.5, ColorPartyArena.FLOOR_Y + 21.0, 0.5), true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (joinedPlayers.contains(id)) {
            alivePlayers.remove(id);
            if (roundBar != null) event.getPlayer().hideBossBar(roundBar);
            core.cleanup().markPendingReset(id);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        if (!joinedPlayers.contains(p.getUniqueId())) return;
        event.getDrops().clear();
        alivePlayers.remove(p.getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        if (!isRunning() || !joinedPlayers.contains(p.getUniqueId())) return;
        Location spec = new Location(arenaWorld(), 0.5, ColorPartyArena.FLOOR_Y + 21.0, 0.5);
        event.setRespawnLocation(spec);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && isRunning()) p.setGameMode(GameMode.SPECTATOR);
        }, 1L);
    }

    private void startNextRound(boolean regenFloor) {
        World world = arenaWorld();
        round++;
        if (regenFloor) {
            int clumpStart = plugin.getConfig().getInt("clump-start", 4);
            int clump = Math.max(1, clumpStart - (round - 1));
            arena.generate(world, clump);
        }

        int waitStart = plugin.getConfig().getInt("wait-start-ticks", 200);
        int waitStep = plugin.getConfig().getInt("wait-step-ticks", 20);
        int waitMin = plugin.getConfig().getInt("wait-min-ticks", 60);
        this.maxTimerTicks = Math.max(waitMin, waitStart - (round - 1) * waitStep);
        this.timerTicks = this.maxTimerTicks;
        this.targetTile = arena.pickTarget();
        this.state = State.ROUND_WAIT;

        ItemStack indicator = new ItemStack(targetTile.material(), 1);
        ItemMeta meta = indicator.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("目标颜色：" + targetTile.displayName(), targetTile.color(), TextDecoration.BOLD));
            indicator.setItemMeta(meta);
        }

        Title title = Title.title(
            Component.text(targetTile.displayName(), targetTile.color(), TextDecoration.BOLD),
            Component.text("第 " + round + " 轮 · 快站到对应色块上！", NamedTextColor.GRAY),
            Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1200), Duration.ofMillis(300))
        );

        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.getInventory().setItem(4, indicator);
                p.showTitle(title);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
        }
        showRoundBar();
        updateRoundBar();
    }

    private void collapseFloor() {
        World world = arenaWorld();
        this.state = State.COLLAPSING;
        this.maxTimerTicks = Math.max(1, plugin.getConfig().getInt("fall-delay-ticks", 40));
        this.timerTicks = this.maxTimerTicks;

        arena.collapseExcept(world, targetTile);

        Title title = Title.title(
            Component.text("掉落！", NamedTextColor.RED, TextDecoration.BOLD),
            Component.text("没有站在目标颜色上", NamedTextColor.GRAY),
            Title.Times.times(Duration.ofMillis(50), Duration.ofMillis(800), Duration.ofMillis(200))
        );
        Location center = new Location(world, 0.0, ColorPartyArena.FLOOR_Y + 1.0, 0.0);
        world.spawnParticle(Particle.EXPLOSION, center, 1);

        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.getInventory().setItem(4, null);
                p.showTitle(title);
                p.playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 1.0f);
            }
        }
    }

    private void checkFallEliminations() {
        int fallBuffer = plugin.getConfig().getInt("fall-buffer-blocks", 3);
        double fallMinY = ColorPartyArena.FLOOR_Y - fallBuffer;
        List<UUID> eliminated = new ArrayList<>();

        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                eliminated.add(id);
                continue;
            }
            if (!p.getWorld().getName().equals(ColorPartyArena.WORLD_NAME) || p.getLocation().getY() <= fallMinY) {
                eliminated.add(id);
                p.setGameMode(GameMode.SPECTATOR);
                p.getInventory().clear();
                if (p.getWorld().getName().equals(ColorPartyArena.WORLD_NAME)) {
                    p.teleport(new Location(p.getWorld(), 0.5, ColorPartyArena.FLOOR_Y + 21.0, 0.5));
                }
                Bukkit.broadcast(Component.text("[色盲派对] " + p.getName() + " 失足掉落，已被淘汰！", NamedTextColor.RED));
            }
        }
        alivePlayers.removeAll(eliminated);
    }

    private void resolveRound() {
        int alive = alivePlayers.size();
        if (alive == 0) {
            this.state = State.GAME_OVER;
            this.timerTicks = 80;
            Bukkit.broadcast(Component.text("[色盲派对] 全员淘汰，本局平局！", NamedTextColor.YELLOW));
        } else if (alive == 1 && joinedPlayers.size() >= 2) {
            UUID winnerId = alivePlayers.iterator().next();
            Player winner = Bukkit.getPlayer(winnerId);
            String name = winner == null ? "未知玩家" : winner.getName();
            this.state = State.GAME_OVER;
            this.timerTicks = 100;
            Bukkit.broadcast(Component.text("[色盲派对] 恭喜 " + name + " 坚持到最后（第 " + round + " 轮），获得胜利！", NamedTextColor.GOLD, TextDecoration.BOLD));
        } else {
            this.state = State.ROUND_GAP;
            this.timerTicks = Math.max(1, plugin.getConfig().getInt("round-gap-ticks", 20));
        }
    }

    private void showRoundBar() {
        if (roundBar == null) {
            roundBar = BossBar.bossBar(Component.empty(), 1.0f, BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS);
        }
        for (UUID id : joinedPlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.showBossBar(roundBar);
            }
        }
    }

    private void updateRoundBar() {
        if (roundBar == null || targetTile == null) return;
        float progress = Math.clamp((float) timerTicks / (float) Math.max(1, maxTimerTicks), 0.0f, 1.0f);
        double sec = timerTicks / 20.0;
        String phase = state == State.COLLAPSING ? "掉落判定" : "目标：" + targetTile.displayName();
        roundBar.name(Component.text(
            String.format("色盲派对 第 %d 轮 ｜ %s ｜ %.1fs ｜ 存活 %d 人", round, phase, sec, alivePlayers.size()),
            state == State.COLLAPSING ? NamedTextColor.RED : targetTile.color()
        ));
        roundBar.color(state == State.COLLAPSING ? BossBar.Color.RED : BossBar.Color.PURPLE);
        roundBar.progress(progress);
    }

    private void hideRoundBar() {
        if (roundBar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.hideBossBar(roundBar);
        }
        roundBar = null;
    }

    public String stateLabel() { return state.label; }
    public int roundNumber() { return round; }
    public int aliveCount() { return alivePlayers.size(); }
    public String targetColorName() { return targetTile == null ? "-" : targetTile.displayName(); }

    @Override
    public String probeSummary() {
        return String.format("色盲派对：状态=%s ｜ 轮次=%d ｜ 存活=%d/%d ｜ 棋盘就绪=%s",
            state.label, round, alivePlayers.size(), joinedPlayers.size(), arena.isBuilt());
    }

    @Override
    public List<String> probeAnomalies() {
        List<String> list = new ArrayList<>();
        if (isRunning() && state.code >= State.ROUND_WAIT.code && !arena.isBuilt()) {
            list.add("色盲派对处于对局中，但棋盘未就绪。");
        }
        return list;
    }
}
