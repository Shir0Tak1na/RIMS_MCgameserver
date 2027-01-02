package cn.rims.swon;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.music.MusicCue;
import cn.rims.core.plan.PlanContext;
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
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 天弃之子（SWON）完整状态机与 RimsGame 接入实现。
 */
public final class SwonGame implements RimsGame, Listener {
    public enum State {
        IDLE(0, "空闲"),
        LOBBY(6, "报名中"),
        DROP_WAIT(1, "跳伞入场"),
        TRANSITION(2, "转场预告"),
        STAGE_ACTIVE(3, "灾害阶段"),
        FINAL_WAIT(4, "终局等待"),
        DEATHMATCH(5, "终局死斗");

        final int code;
        final String label;

        State(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final SwonPlugin plugin;
    private final RimsCorePlugin core;
    private final SwonArena arena = new SwonArena();
    private final SwonDisasterEngine engine;

    private State state = State.IDLE;
    private int stage = 0;
    private int timerTicks = 0;
    private int maxTimerTicks = 1;
    private int dropElapsedTicks = 0;
    private boolean soloMode = false;
    private int deathmatchThreatCd = 160;

    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> alivePlayers = new HashSet<>();
    private final Set<UUID> eliminatedPlayers = new HashSet<>();
    private final Map<UUID, Integer> survivalSeconds = new HashMap<>();
    private final List<ActiveDisaster> activeDisasters = new ArrayList<>();
    private final List<ActiveDisaster> plannedNext = new ArrayList<>();
    private BossBar phaseBar;
    private int secondCounter = 0;

    public SwonGame(SwonPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
        this.engine = new SwonDisasterEngine(plugin);
    }

    @Override
    public GameId id() { return GameId.SWON; }

    @Override
    public boolean isRunning() { return state != State.IDLE; }

    @Override
    public int minPlayers() { return Math.clamp(plugin.getConfig().getInt("min-players", 1), 1, 100); }

    @Override
    public int maxPlayers() { return Math.clamp(plugin.getConfig().getInt("max-players", 100), minPlayers(), 100); }

    @Override
    public String checkJoinBlockedReason(Player player) {
        if (state != State.IDLE && state != State.LOBBY) {
            return "天弃之子正在进行中，暂时无法报名。";
        }
        return null;
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(SwonArena.WORLD_NAME, ArenaWorldType.VOID);
    }

    public boolean startLobby() {
        int ticks = core.plan().resolveLobbySeconds(plugin.getConfig().getInt("lobby-time-seconds", 0)) * 20;
        return core.plan().open(PlanRequest.signup(GameId.SWON, true, ticks, 0));
    }

    public boolean startImmediate() {
        return core.plan().open(PlanRequest.direct(GameId.SWON, false, 0, 0, true));
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.state = State.LOBBY;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        World world = arenaWorld();
        if (!arena.isReady()) {
            arena.build(world);
        }
        core.plan().markReady(GameId.SWON);
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> players = new ArrayList<>();
        if (ctx.isSignupMode()) {
            for (Player p : core.signup().getOnlinePending(GameId.SWON)) {
                players.add(p);
                core.signup().consume(p);
            }
        } else {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
                    players.add(p);
                }
            }
        }
        if (players.isEmpty()) {
            Bukkit.broadcast(Component.text("[天弃之子] 无人报名，请先使用 /swon join 报名。", NamedTextColor.YELLOW));
            stopGame(true);
            return;
        }

        World world = arenaWorld();
        arena.markDirty();
        core.gameRules().acquire(world, GameRules.KEEP_INVENTORY, "swon", true);
        core.gameRules().acquire(world, GameRules.IMMEDIATE_RESPAWN, "swon", true);

        participants.clear();
        alivePlayers.clear();
        eliminatedPlayers.clear();
        survivalSeconds.clear();
        activeDisasters.clear();
        plannedNext.clear();
        engine.clearRuntimeState();
        this.soloMode = players.size() == 1;
        this.stage = 0;
        this.secondCounter = 0;
        this.dropElapsedTicks = 0;

        SwonTraceBridge.beginSession();

        for (Player p : players) {
            core.transfer().leavePitIfNeeded(p);
            participants.add(p.getUniqueId());
            alivePlayers.add(p.getUniqueId());
            survivalSeconds.put(p.getUniqueId(), 0);
            preparePlayer(p, arena.dropLocation(world));
            SwonTraceBridge.enablePlayer(p);
        }

        this.state = State.DROP_WAIT;
        this.maxTimerTicks = 200;
        this.timerTicks = 200;
        showPhaseBar();
        core.music().playDelayed(MusicCue.SWON_START, 4L);
        Bukkit.broadcast(Component.text("[天弃之子] 全员跳伞入场！落地后将开始灾害轮转（生命上限 50）。", NamedTextColor.GOLD, TextDecoration.BOLD));
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        if (core.plan().isActiveFor(GameId.SWON)) {
            core.plan().cancel(GameId.SWON, silent);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        World world = Bukkit.getWorld(SwonArena.WORLD_NAME);
        List<Player> allOnline = onlineParticipants();
        if (world != null) {
            for (ActiveDisaster d : activeDisasters) {
                engine.onEnd(d, world, allOnline);
            }
            core.gameRules().release(world, GameRules.KEEP_INVENTORY, "swon");
            core.gameRules().release(world, GameRules.IMMEDIATE_RESPAWN, "swon");
        }
        activeDisasters.clear();
        plannedNext.clear();
        engine.clearRuntimeState();
        state = State.IDLE;
        hidePhaseBar();

        for (UUID id : new HashSet<>(participants)) {
            SwonTraceBridge.disablePlayer(id);
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        participants.clear();
        alivePlayers.clear();
        eliminatedPlayers.clear();
        core.dimensions().evacuateWorld(SwonArena.WORLD_NAME);
        core.music().stopAll();

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[天弃之子] 本局已中止。", NamedTextColor.YELLOW));
        }
    }

    public void triggerDebugDisaster(SwonDisasterType type, int tier) {
        if (state == State.IDLE || state == State.LOBBY) return;
        ActiveDisaster d = new ActiveDisaster(type, tier, stage + 1);
        activeDisasters.add(d);
        engine.onStart(d, arenaWorld(), onlineAlive(), onlineEliminated(), null);
        Bukkit.broadcast(Component.text("[SWON 调试] 已手动触发灾害：" + d.displayTitle(), NamedTextColor.LIGHT_PURPLE));
    }

    public void tick() {
        if (state == State.IDLE || state == State.LOBBY) return;

        World world = arenaWorld();
        List<Player> alive = onlineAlive();
        if (alive.isEmpty()) {
            Bukkit.broadcast(Component.text(
                "[天弃之子] 房间内已无玩家，本局结算（最终阶段 " + stage + "）并自动结束。",
                NamedTextColor.YELLOW
            ));
            SwonTraceBridge.broadcastLeaderboard();
            stopGame(true);
            return;
        }

        // 每秒累计存活时间
        if (state != State.DROP_WAIT) {
            secondCounter++;
            if (secondCounter >= 20) {
                secondCounter = 0;
                for (Player p : alive) {
                    survivalSeconds.merge(p.getUniqueId(), 1, Integer::sum);
                }
            }
        }

        // 持续运行所有生效中的灾害
        for (ActiveDisaster d : new ArrayList<>(activeDisasters)) {
            engine.onTick(d, world, alive);
        }

        switch (state) {
            case DROP_WAIT -> {
                dropElapsedTicks++;
                boolean allLanded = dropElapsedTicks >= 15;
                if (dropElapsedTicks >= 15) {
                    for (Player p : alive) {
                        if ((p.isOnGround() && p.getLocation().getY() < SwonArena.GROUND_Y + 35) || p.isInWater()) {
                            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
                        } else {
                            allLanded = false;
                        }
                    }
                }
                timerTicks--;
                if (allLanded || timerTicks <= 0) {
                    for (Player p : alive) p.removePotionEffect(PotionEffectType.SLOW_FALLING);
                    beginTransition();
                }
            }
            case TRANSITION -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    beginStageActive(world, alive);
                }
            }
            case STAGE_ACTIVE -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    endCurrentStage(world, alive);
                }
            }
            case FINAL_WAIT -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    beginDeathmatch(world);
                }
            }
            case DEATHMATCH -> {
                timerTicks--;
                deathmatchThreatCd--;
                if (deathmatchThreatCd <= 0) {
                    engine.spawnDeathmatchThreat(world, new Location(world, SwonArena.CENTER + 0.5, SwonArena.GROUND_Y + 25, SwonArena.CENTER + 0.5));
                    double ratio = Math.clamp((double) timerTicks / Math.max(1.0, maxTimerTicks), 0.0, 1.0);
                    deathmatchThreatCd = (int) Math.round(20 + 140 * ratio); // 8s -> 1s 线性加速
                }
            }
            default -> {}
        }

        updatePhaseBar(alive.size());
        checkWinCondition();
    }

    private void beginTransition() {
        stage++;
        int totalStages = plugin.getConfig().getInt("total-stages", 10);
        if (stage > totalStages) {
            beginFinalWait();
            return;
        }
        this.state = State.TRANSITION;
        this.maxTimerTicks = Math.max(1, plugin.getConfig().getInt("transition-seconds", 10)) * 20;
        this.timerTicks = this.maxTimerTicks;
        planDisastersForStage(stage);
        core.music().playCue(MusicCue.SWON_TRANSITION);

        for (ActiveDisaster d : plannedNext) {
            Bukkit.broadcast(Component.text(
                "[预告] " + d.type.zhName() + "（" + d.type.enName() + "）· 等级 " + SwonDisasterType.tierRoman(d.tier),
                d.type.category().color
            ));
        }
    }

    private void beginStageActive(World world, List<Player> alive) {
        this.state = State.STAGE_ACTIVE;
        this.maxTimerTicks = Math.max(10, plugin.getConfig().getInt("stage-seconds", 60)) * 20;
        this.timerTicks = this.maxTimerTicks;
        core.music().stopAll();

        SwonDisasterType nextMajorHint = pickRandomByCategory(SwonDisasterType.Category.MAJOR);
        for (ActiveDisaster d : plannedNext) {
            activeDisasters.add(d);
            engine.onStart(d, world, alive, onlineEliminated(), nextMajorHint);
            Title t = Title.title(
                Component.text(d.type.zhName(), d.type.category().color, TextDecoration.BOLD),
                Component.text(d.type.enName() + " · Tier " + SwonDisasterType.tierRoman(d.tier), NamedTextColor.GRAY),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1500), Duration.ofMillis(300))
            );
            for (Player p : alive) p.showTitle(t);
        }
        plannedNext.clear();
    }

    private void endCurrentStage(World world, List<Player> alive) {
        Iterator<ActiveDisaster> it = activeDisasters.iterator();
        while (it.hasNext()) {
            ActiveDisaster d = it.next();
            if (stage >= d.expiresStage) {
                engine.onEnd(d, world, alive);
                it.remove();
            }
        }
        beginTransition();
    }

    private void beginFinalWait() {
        World world = arenaWorld();
        this.state = State.FINAL_WAIT;
        int sec = plugin.getConfig().getInt("final-wait-seconds", 180);
        this.maxTimerTicks = sec * 20;
        this.timerTicks = this.maxTimerTicks;
        core.music().stopAll();
        world.getWorldBorder().setSize(32.0);
        world.getWorldBorder().changeSize(7.0, sec * 20L);
        Bukkit.broadcast(Component.text("[天弃之子] 全部阶段结束，进入 3 分钟终局等待（边界收缩 32 → 7）！", NamedTextColor.GOLD, TextDecoration.BOLD));
    }

    private void beginDeathmatch(World world) {
        this.state = State.DEATHMATCH;
        int sec = plugin.getConfig().getInt("deathmatch-seconds", 60);
        this.maxTimerTicks = sec * 20;
        this.timerTicks = this.maxTimerTicks;
        this.deathmatchThreatCd = 160;
        world.getWorldBorder().changeSize(3.0, sec * 20L);
        core.music().playCue(MusicCue.PUBB_DEATHMATCH);
        Bukkit.broadcast(Component.text("[天弃之子] DEATHMATCH 开始！边界收至 3×3，空投威胁持续加速！", NamedTextColor.DARK_RED, TextDecoration.BOLD));
    }

    private void planDisastersForStage(int targetStage) {
        plannedNext.clear();
        boolean allowStack = plugin.getConfig().getBoolean("allow-major-stack", false);
        boolean hasMajor = activeDisasters.stream().anyMatch(d -> d.type.category() == SwonDisasterType.Category.MAJOR);
        int majorDur = Math.max(1, plugin.getConfig().getInt("major-duration-stages", 2));
        if (!hasMajor || allowStack) {
            SwonDisasterType major = pickRandomByCategory(SwonDisasterType.Category.MAJOR);
            if (major != null) {
                plannedNext.add(new ActiveDisaster(major, rollTier(), targetStage + majorDur - 1));
            }
        }
        int clauseChance = plugin.getConfig().getInt("clause-chance-percent", 50);
        SwonDisasterType.Category secondaryCat = ThreadLocalRandom.current().nextInt(100) < clauseChance
            ? SwonDisasterType.Category.CLAUSE
            : SwonDisasterType.Category.MINOR;
        SwonDisasterType secondary = pickNonConflicting(secondaryCat);
        if (secondary != null) {
            plannedNext.add(new ActiveDisaster(secondary, rollTier(), targetStage));
            if (secondary == SwonDisasterType.ITERATION) {
                SwonDisasterType extraMajor = pickRandomByCategory(SwonDisasterType.Category.MAJOR);
                if (extraMajor != null) {
                    plannedNext.add(new ActiveDisaster(extraMajor, rollTier(), targetStage));
                }
            }
        }
    }

    private SwonDisasterType pickNonConflicting(SwonDisasterType.Category cat) {
        Set<String> usedMutex = new HashSet<>();
        Set<SwonDisasterType> usedTypes = new HashSet<>();
        for (ActiveDisaster d : activeDisasters) {
            usedTypes.add(d.type);
            if (d.type.mutexGroup() != null) usedMutex.add(d.type.mutexGroup());
        }
        for (ActiveDisaster d : plannedNext) {
            usedTypes.add(d.type);
            if (d.type.mutexGroup() != null) usedMutex.add(d.type.mutexGroup());
        }
        List<SwonDisasterType> pool = Arrays.stream(SwonDisasterType.values())
            .filter(t -> t.category() == cat && !usedTypes.contains(t))
            .filter(t -> t.mutexGroup() == null || !usedMutex.contains(t.mutexGroup()))
            .filter(this::isDisasterEnabled)
            .toList();
        return pickWeighted(pool);
    }

    private SwonDisasterType pickRandomByCategory(SwonDisasterType.Category cat) {
        List<SwonDisasterType> pool = Arrays.stream(SwonDisasterType.values())
            .filter(t -> t.category() == cat && isDisasterEnabled(t))
            .toList();
        return pickWeighted(pool);
    }

    private boolean isDisasterEnabled(SwonDisasterType type) {
        return plugin.getConfig().getBoolean("disasters." + type.name().toLowerCase() + ".enabled", true);
    }

    private double disasterWeight(SwonDisasterType type) {
        return Math.max(0.0, plugin.getConfig().getDouble("disasters." + type.name().toLowerCase() + ".weight", 1.0));
    }

    private SwonDisasterType pickWeighted(List<SwonDisasterType> pool) {
        if (pool.isEmpty()) return null;
        double total = 0.0;
        for (SwonDisasterType t : pool) total += disasterWeight(t);
        if (total <= 0.0) return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        double roll = ThreadLocalRandom.current().nextDouble(total);
        double acc = 0.0;
        for (SwonDisasterType t : pool) {
            acc += disasterWeight(t);
            if (roll <= acc) return t;
        }
        return pool.getLast();
    }

    private static int rollTier() {
        int r = ThreadLocalRandom.current().nextInt(10); // 6:3:1
        if (r < 6) return 1;
        if (r < 9) return 2;
        return 3;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCombatCancel(EntityDamageByEntityEvent event) {
        if (state == State.IDLE || state == State.LOBBY) return;
        if (!(event.getEntity() instanceof Player victim) || !alivePlayers.contains(victim.getUniqueId())) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player p) attacker = p;
        else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) attacker = p;
        if (engine.shouldCancelCombat(activeDisasters, attacker, victim)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConfirmedDamage(EntityDamageEvent event) {
        if (state == State.IDLE || state == State.LOBBY) return;
        if (!(event.getEntity() instanceof Player victim) || !alivePlayers.contains(victim.getUniqueId())) return;
        Player attacker = null;
        if (event instanceof EntityDamageByEntityEvent byEnt) {
            if (byEnt.getDamager() instanceof Player p) attacker = p;
            else if (byEnt.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) attacker = p;
        }
        engine.handleConfirmedDamage(activeDisasters, attacker, victim, event.getFinalDamage(), onlineAlive());
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        if (state == State.IDLE || state == State.LOBBY) return;
        Player p = event.getPlayer();
        if (!alivePlayers.contains(p.getUniqueId())) return;
        engine.onItemConsumed(activeDisasters, p, event.getItem().getType(),
            () -> state != State.IDLE && state != State.LOBBY && alivePlayers.contains(p.getUniqueId()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (participants.contains(id)) {
            alivePlayers.remove(id);
            eliminatedPlayers.add(id);
            core.cleanup().markPendingReset(id);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        if (state == State.IDLE || state == State.LOBBY || !participants.contains(p.getUniqueId())) return;
        event.setRespawnLocation(arena.centerSurface(arenaWorld()));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && isRunning() && !alivePlayers.contains(p.getUniqueId())) {
                p.setGameMode(GameMode.SPECTATOR);
            }
        }, 1L);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        if (state == State.IDLE || state == State.LOBBY) return;
        if (!alivePlayers.remove(victim.getUniqueId())) return;

        eliminatedPlayers.add(victim.getUniqueId());
        victim.setGameMode(GameMode.SPECTATOR);
        int secs = survivalSeconds.getOrDefault(victim.getUniqueId(), 0);
        Bukkit.broadcast(Component.text("[天弃之子] " + victim.getName() + " 已淘汰（存活 " + secs + " 秒）！", NamedTextColor.RED));

        // 死灵契约返场击杀替代
        Player killer = victim.getKiller();
        if (killer != null) {
            for (ActiveDisaster d : activeDisasters) {
                if (d.type == SwonDisasterType.NECROMANCY_PACT && d.revenants.remove(killer.getUniqueId())) {
                    eliminatedPlayers.remove(killer.getUniqueId());
                    alivePlayers.add(killer.getUniqueId());
                    Bukkit.broadcast(Component.text("[死灵契约] " + killer.getName() + " 成功替代 " + victim.getName() + " 重回战场！", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
                }
            }
        }
    }

    private void checkWinCondition() {
        List<Player> alive = onlineAlive();
        if (soloMode) {
            if (alive.isEmpty()) {
                Bukkit.broadcast(Component.text("[天弃之子] 单人挑战结束！", NamedTextColor.GOLD));
                stopGame(true);
            }
            return;
        }
        if (alive.size() <= 1) {
            if (alive.size() == 1) {
                Player w = alive.getFirst();
                int secs = survivalSeconds.getOrDefault(w.getUniqueId(), 0);
                Bukkit.broadcast(Component.text("[天弃之子] 恭喜 " + w.getName() + " 成为最终幸存者（存活 " + secs + " 秒）！", NamedTextColor.GOLD, TextDecoration.BOLD));
            } else {
                Bukkit.broadcast(Component.text("[天弃之子] 全员淘汰，本局平局！", NamedTextColor.YELLOW));
            }
            stopGame(true);
        }
    }

    private void preparePlayer(Player p, Location loc) {
        core.cleanup().resetToCleanState(p, GameMode.SURVIVAL, true);
        AttributeInstance maxHp = p.getAttribute(Attribute.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(50.0);
        p.setHealth(50.0);
        p.setFoodLevel(20);
        p.setSaturation(5.0f);
        p.teleport(loc);
        p.setRespawnLocation(arena.centerSurface(loc.getWorld()), true);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 240, 0, false, false));
    }

    private List<Player> onlineParticipants() {
        List<Player> list = new ArrayList<>();
        for (UUID id : participants) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) list.add(p);
        }
        return list;
    }

    private void restorePlayer(Player p) {
        p.getInventory().clear();
        for (PotionEffect eff : p.getActivePotionEffects()) p.removePotionEffect(eff.getType());
        AttributeInstance maxHp = p.getAttribute(Attribute.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(20.0);
        AttributeInstance grav = p.getAttribute(Attribute.GRAVITY);
        if (grav != null) grav.setBaseValue(0.08);
        AttributeInstance jump = p.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) jump.setBaseValue(0.42);
        p.setHealth(20.0);
        p.setGameMode(GameMode.ADVENTURE);
        core.dimensions().sendToLobby(p);
    }

    private List<Player> onlineAlive() {
        List<Player> list = new ArrayList<>();
        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) list.add(p);
        }
        return list;
    }

    private List<Player> onlineEliminated() {
        List<Player> list = new ArrayList<>();
        for (UUID id : eliminatedPlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) list.add(p);
        }
        return list;
    }

    private void showPhaseBar() {
        hidePhaseBar();
        phaseBar = BossBar.bossBar(Component.text("天弃之子", NamedTextColor.GOLD), 1.0f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        for (UUID id : participants) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.showBossBar(phaseBar);
        }
    }

    private void updatePhaseBar(int aliveCount) {
        if (phaseBar == null) return;
        int sec = Math.max(0, (timerTicks + 19) / 20);
        float prog = Math.clamp((float) timerTicks / (float) Math.max(1, maxTimerTicks), 0.0f, 1.0f);
        phaseBar.name(Component.text(
            String.format("天弃之子 · %s (第 %d 阶段) ｜ 剩余 %ds ｜ 存活 %d 人 ｜ 活跃灾害 %d",
                state.label, stage, sec, aliveCount, activeDisasters.size()),
            NamedTextColor.GOLD
        ));
        phaseBar.progress(prog);
    }

    private void hidePhaseBar() {
        if (phaseBar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(phaseBar);
        phaseBar = null;
    }

    public String stateLabel() { return state.label; }
    public int stageNumber() { return stage; }
    public int aliveCount() { return alivePlayers.size(); }
    public int remainingSeconds() { return Math.max(0, (timerTicks + 19) / 20); }
    public int activeDisasterCount() { return activeDisasters.size(); }

    @Override
    public String probeSummary() {
        return String.format("天弃之子：状态=%s ｜ 阶段=%d ｜ 存活=%d/%d ｜ 活跃灾害=%d",
            state.label, stage, alivePlayers.size(), participants.size(), activeDisasters.size());
    }
}
