package cn.rims.pubb;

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
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * PUBB 大逃杀完整状态机（8 状态：IDLE/CLEARING/BUILDING/AIRDROP/PLAYING/FINAL/SETTLING/DEATHMATCH）。
 */
public final class PubbGame implements RimsGame, Listener {
    public enum State {
        IDLE(0, "空闲"),
        CLEARING(1, "清场"),
        BUILDING(2, "建图"),
        AIRDROP(3, "跳伞空投"),
        PLAYING(4, "对局中"),
        FINAL(5, "终局阶段"),
        SETTLING(6, "结算中"),
        DEATHMATCH(7, "终局死斗");

        final int code;
        final String label;

        State(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final PubbPlugin plugin;
    private final RimsCorePlugin core;
    private final PubbMapGenerator mapGen;
    private final PubbItemSystem itemSystem;
    private final PubbLootEngine lootEngine;
    private final PubbZoneEngine zoneEngine = new PubbZoneEngine();

    private State state = State.IDLE;
    private int zoneStage = 0; // 0=准备, 1..4=各阶段, 5=终局
    private boolean shrinking = false;
    private int timerTicks = 0;
    private int maxTimerTicks = 1;
    private int dropElapsedTicks = 0;
    private boolean finalWaiting = false;
    private double zoneCenterX = -1.0;
    private double zoneCenterZ = -1.0;
    private int dmThreatCd = 160;
    private boolean soloMode = false;

    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> alivePlayers = new HashSet<>();
    private final Set<UUID> fallImmune = new HashSet<>();
    private BossBar zoneBar;

    public PubbGame(PubbPlugin plugin, RimsCorePlugin core, PubbItemSystem itemSystem) {
        this.plugin = plugin;
        this.core = core;
        this.itemSystem = itemSystem;
        this.mapGen = new PubbMapGenerator(plugin, core.structures());
        this.lootEngine = new PubbLootEngine(itemSystem);
        reloadZoneParams();
    }

    public void reloadZoneParams() {
        zoneEngine.configureFormula(
            plugin.getConfig().getDouble("zone.exposure-ramp-ticks", 4000.0),
            plugin.getConfig().getDouble("zone.max-multiplier", 3.0),
            plugin.getConfig().getDouble("zone.damage-scale", 1.0)
        );
    }

    @Override
    public GameId id() { return GameId.PUBB; }

    @Override
    public boolean isRunning() { return state != State.IDLE; }

    @Override
    public int minPlayers() { return Math.max(1, plugin.getConfig().getInt("min-players", 2)); }

    @Override
    public int maxPlayers() { return Math.max(minPlayers(), plugin.getConfig().getInt("max-players", 100)); }

    @Override
    public String checkJoinBlockedReason(Player player) {
        if (state.code >= State.AIRDROP.code) {
            return "PUBB 大逃杀正在进行中，暂时无法报名。";
        }
        return null;
    }

    public boolean isInCombatPhase() {
        return state == State.AIRDROP || state == State.PLAYING || state == State.FINAL || state == State.DEATHMATCH;
    }

    public boolean isActiveParticipant(Player p) {
        return p != null && alivePlayers.contains(p.getUniqueId());
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(PubbMapGenerator.WORLD_NAME, ArenaWorldType.OCEAN_BEDROCK);
    }

    public PubbItemSystem items() { return itemSystem; }

    public boolean startSignup() {
        int ticks = core.plan().resolveLobbySeconds(plugin.getConfig().getInt("lobby-time-seconds", 0)) * 20;
        return core.plan().open(PlanRequest.signup(GameId.PUBB, true, ticks, 400));
    }

    public boolean startDirectRun() {
        return core.plan().open(PlanRequest.direct(GameId.PUBB, false, 0, 0, true));
    }

    public void debugBuildMap() {
        World world = arenaWorld();
        mapGen.generateAsync(world, ok -> Bukkit.broadcast(Component.text(
            ok ? "[PUBB] 25 格地形模块生成完成！" : "[PUBB] 地形生成出现失败格：" + mapGen.failedCount(),
            ok ? NamedTextColor.GREEN : NamedTextColor.RED
        )));
    }

    public void debugDropAirDrop() {
        World world = arenaWorld();
        lootEngine.dropCarePackage(world, zoneEngine.curCenterX(), zoneEngine.curCenterZ(), zoneEngine.curHalf());
    }

    public void debugNextPhase() {
        if (state == State.PLAYING || state == State.FINAL) {
            timerTicks = 1;
        }
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.state = State.CLEARING;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        this.state = State.BUILDING;
        World world = arenaWorld();
        mapGen.generateAsync(world, ok -> {
            if (ok) {
                core.plan().markReady(GameId.PUBB);
            } else {
                core.plan().current().ifPresent(c -> {
                    if (c.gameId() == GameId.PUBB) c.setHoldStop(true);
                });
                Bukkit.broadcast(Component.text("[PUBB] 建图失败（缺模块），已暂停发车等待管理员处理。", NamedTextColor.RED));
            }
        });
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> players = new ArrayList<>();
        if (ctx.isSignupMode()) {
            for (Player p : core.signup().getOnlinePending(GameId.PUBB)) {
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
            Bukkit.broadcast(Component.text("[PUBB] 没有参赛玩家，取消开局。", NamedTextColor.YELLOW));
            stopGame(true);
            return;
        }

        World world = arenaWorld();
        core.gameRules().acquire(world, GameRules.PVP, "pubb", true);
        core.gameRules().acquire(world, GameRules.KEEP_INVENTORY, "pubb", false);

        // 初始化新版粒子双边界毒圈引擎（原版 WorldBorder 固定远方）
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        this.zoneCenterX = rng.nextInt(-50, 51) + 0.5;
        this.zoneCenterZ = rng.nextInt(-50, 51) + 0.5;
        zoneEngine.init(world, zoneCenterX, zoneCenterZ);

        int lootCount = plugin.getConfig().getInt("loot-count", 100);
        int t1 = plugin.getConfig().getInt("tier1-cutoff", 60);
        int t2 = plugin.getConfig().getInt("tier2-cutoff", 90);
        lootEngine.spawnGroundLoot(world, lootCount, t1, t2);
        itemSystem.clearAllTraps();

        participants.clear();
        alivePlayers.clear();
        fallImmune.clear();
        this.soloMode = players.size() == 1;
        this.dropElapsedTicks = 0;
        this.finalWaiting = false;

        PubbTraceBridge.beginSession(itemSystem::resolveCustomWeaponName);

        boolean dropMode = plugin.getConfig().getBoolean("drop-mode", true);
        for (Player p : players) {
            core.transfer().leavePitIfNeeded(p);
            participants.add(p.getUniqueId());
            alivePlayers.add(p.getUniqueId());
            preparePlayer(p, world, dropMode);
            PubbTraceBridge.enablePlayer(p);
        }

        showZoneBar();
        core.music().playDelayed(MusicCue.PUBB_START, 4L);

        if (dropMode) {
            this.state = State.AIRDROP;
            this.maxTimerTicks = 3600; // 最长 3 分钟落地兜底
            this.timerTicks = 3600;
            Bukkit.broadcast(Component.text("[PUBB] 跳伞空投开始！全员已装备鞘翅，落地后自动进入准备阶段！", NamedTextColor.GOLD, TextDecoration.BOLD));
        } else {
            beginPreparationPhase();
        }
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        mapGen.cancel();
        if (core.plan().isActiveFor(GameId.PUBB)) {
            core.plan().cancel(GameId.PUBB, silent);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;
        finalWaiting = false;
        hideZoneBar();
        itemSystem.clearAllTraps();
        lootEngine.clearPlacedBoxes();
        zoneEngine.reset();

        World world = Bukkit.getWorld(PubbMapGenerator.WORLD_NAME);
        if (world != null) {
            core.gameRules().release(world, GameRules.PVP, "pubb");
            core.gameRules().release(world, GameRules.KEEP_INVENTORY, "pubb");
        }

        for (UUID id : new HashSet<>(participants)) {
            PubbTraceBridge.disablePlayer(id);
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        participants.clear();
        alivePlayers.clear();
        fallImmune.clear();
        core.dimensions().evacuateWorld(PubbMapGenerator.WORLD_NAME);
        core.music().stopAll();

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[PUBB] 大逃杀已中止，所有玩家已返回大厅。", NamedTextColor.YELLOW));
        }
    }

    public void tick() {
        if (state == State.IDLE || state == State.CLEARING || state == State.BUILDING) return;

        List<Player> alive = onlineAlive();
        if (state != State.SETTLING && alive.isEmpty()) {
            enterSettling(null);
            stopGame(true);
            return;
        }
        itemSystem.tick(alive);
        if (state == State.PLAYING || state == State.FINAL || state == State.DEATHMATCH) {
            zoneEngine.tick(arenaWorld(), alive);
        }

        switch (state) {
            case AIRDROP -> {
                dropElapsedTicks++;
                boolean allLanded = dropElapsedTicks >= 15;
                if (dropElapsedTicks >= 15) {
                    for (Player p : alive) {
                        if ((p.isOnGround() && p.getLocation().getY() < 210.0) || p.isInWater()) {
                            clearParachuteGear(p);
                        } else {
                            allLanded = false;
                        }
                    }
                }
                timerTicks--;
                if (allLanded || timerTicks <= 0) {
                    for (Player p : alive) {
                        clearParachuteGear(p);
                    }
                    beginPreparationPhase();
                }
            }
            case PLAYING -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    advanceZoneStage();
                }
            }
            case FINAL -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    if (!finalWaiting) {
                        finalWaiting = true;
                        int waitSec = Math.max(10, plugin.getConfig().getInt("final-wait-seconds", 180));
                        this.maxTimerTicks = waitSec * 20;
                        this.timerTicks = this.maxTimerTicks;
                        Bukkit.broadcast(Component.text("[PUBB 终局] 安全区已缩至 7×7，进入 " + waitSec + " 秒终局对峙，随后开启死斗！", NamedTextColor.GOLD, TextDecoration.BOLD));
                    } else {
                        beginDeathmatch();
                    }
                }
            }
            case DEATHMATCH -> {
                timerTicks--;
                dmThreatCd--;
                if (dmThreatCd <= 0) {
                    World world = arenaWorld();
                    ThreadLocalRandom rng = ThreadLocalRandom.current();
                    double tx = zoneEngine.curCenterX() + rng.nextDouble(-Math.max(4.0, zoneEngine.curHalf()), Math.max(4.0, zoneEngine.curHalf()));
                    double tz = zoneEngine.curCenterZ() + rng.nextDouble(-Math.max(4.0, zoneEngine.curHalf()), Math.max(4.0, zoneEngine.curHalf()));
                    Location loc = new Location(world, tx, world.getHighestBlockYAt((int) tx, (int) tz) + 25, tz);
                    TNTPrimed tnt = (TNTPrimed) world.spawnEntity(loc, EntityType.TNT);
                    tnt.setFuseTicks(45);
                    double ratio = Math.clamp((double) timerTicks / Math.max(1.0, maxTimerTicks), 0.0, 1.0);
                    dmThreatCd = (int) Math.round(20 + 140 * ratio);
                }
            }
            case SETTLING -> {
                timerTicks--;
                if (timerTicks <= 0) {
                    stopGame(true);
                }
            }
            default -> {}
        }

        updateZoneBar(alive.size());
        if (state == State.PLAYING || state == State.FINAL || state == State.DEATHMATCH) {
            checkWinCondition(alive);
        }
    }

    private void beginPreparationPhase() {
        this.state = State.PLAYING;
        this.zoneStage = 0;
        this.shrinking = false;
        this.maxTimerTicks = Math.max(5, plugin.getConfig().getInt("prep-seconds", 60)) * 20;
        this.timerTicks = this.maxTimerTicks;
        List<Double> sizes = plugin.getConfig().getDoubleList("border-sizes");
        double firstTarget = sizes.size() > 1 ? sizes.get(1) : 160.0;
        zoneEngine.planNextZone(firstTarget, 0);
        Bukkit.broadcast(Component.text("[PUBB] 全员落地！进入准备阶段，青色粒子墙为下阶段安全区预告！", NamedTextColor.GREEN, TextDecoration.BOLD));
    }

    private void advanceZoneStage() {
        World world = arenaWorld();
        List<Integer> waits = plugin.getConfig().getIntegerList("phase-wait-seconds");
        List<Integer> shrinks = plugin.getConfig().getIntegerList("shrink-seconds");
        List<Double> sizes = plugin.getConfig().getDoubleList("border-sizes");

        if (!shrinking) {
            this.shrinking = true;
            int shrinkSec = zoneStage < shrinks.size() ? shrinks.get(zoneStage) : 45;
            double targetSize = (zoneStage + 1) < sizes.size() ? sizes.get(zoneStage + 1) : 7.0;

            zoneEngine.beginShrink(shrinkSec * 20, zoneStage + 1);
            this.maxTimerTicks = shrinkSec * 20;
            this.timerTicks = this.maxTimerTicks;

            if (zoneStage >= 4) {
                this.state = State.FINAL;
                core.music().playCue(MusicCue.PUBB_FINAL);
                Bukkit.broadcast(Component.text("[PUBB 终局] 最终缩圈开始（39 → 7，递增真实毒圈伤害）！", NamedTextColor.RED, TextDecoration.BOLD));
            } else {
                core.music().playCue(MusicCue.PUBB_SHRINK);
                Bukkit.broadcast(Component.text(
                    String.format("[PUBB 缩圈] 第 %d 阶段毒圈收缩开始 → 目标直径 %.0f 格（%d 秒）！", zoneStage + 1, targetSize, shrinkSec),
                    NamedTextColor.GOLD
                ));
            }
        } else {
            this.shrinking = false;
            core.music().stopAll();
            this.zoneStage++;

            if (plugin.getConfig().getBoolean("airdrop-enabled", true) && zoneStage <= 4) {
                lootEngine.dropCarePackage(world, zoneEngine.curCenterX(), zoneEngine.curCenterZ(), zoneEngine.curHalf());
            }

            double nextSize = (zoneStage + 1) < sizes.size() ? sizes.get(zoneStage + 1) : 7.0;
            zoneEngine.planNextZone(nextSize, zoneStage);

            int waitSec = (zoneStage - 1) < waits.size() ? waits.get(zoneStage - 1) : 30;
            this.maxTimerTicks = waitSec * 20;
            this.timerTicks = this.maxTimerTicks;
            Bukkit.broadcast(Component.text("[PUBB] 第 " + zoneStage + " 阶段安全区已稳定，下阶段安全区（青墙）已预告，" + waitSec + " 秒后缩圈。", NamedTextColor.AQUA));
        }
    }

    private void beginDeathmatch() {
        this.state = State.DEATHMATCH;
        int sec = plugin.getConfig().getInt("deathmatch-seconds", 180);
        this.maxTimerTicks = sec * 20;
        this.timerTicks = this.maxTimerTicks;
        this.dmThreatCd = 160;
        zoneEngine.beginDeathmatchShrink(sec * 20);
        core.music().playCue(MusicCue.PUBB_DEATHMATCH);
        Bukkit.broadcast(Component.text("[PUBB] DEATHMATCH 死斗开始！安全区持续收至 0×0，全图高空威胁加速空投！", NamedTextColor.DARK_RED, TextDecoration.BOLD));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (state.code < State.AIRDROP.code || state == State.SETTLING) return;
        Player victim = event.getPlayer();
        if (!alivePlayers.remove(victim.getUniqueId())) return;
        victim.setGameMode(GameMode.SPECTATOR);
        Bukkit.broadcast(Component.text(
            "[PUBB] " + victim.getName() + " 被淘汰！当前剩余 " + alivePlayers.size() + " 人。",
            NamedTextColor.RED
        ));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLandingFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player p)) return;
        if (fallImmune.remove(p.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (participants.contains(id)) {
            alivePlayers.remove(id);
            fallImmune.remove(id);
            core.cleanup().markPendingReset(id);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        if (!isInCombatPhase() || !participants.contains(p.getUniqueId())) return;
        World world = arenaWorld();
        event.setRespawnLocation(new Location(world, zoneCenterX, 140.0, zoneCenterZ));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && isRunning() && !alivePlayers.contains(p.getUniqueId())) {
                p.setGameMode(GameMode.SPECTATOR);
            }
        }, 1L);
    }

    private void checkWinCondition(List<Player> alive) {
        if (soloMode) {
            if (alive.isEmpty()) enterSettling(null);
            return;
        }
        if (alive.size() <= 1) {
            enterSettling(alive.isEmpty() ? null : alive.getFirst());
        }
    }

    private void enterSettling(Player winner) {
        this.state = State.SETTLING;
        this.maxTimerTicks = 200;
        this.timerTicks = 200;
        core.music().stopAll();

        if (winner != null) {
            Bukkit.broadcast(Component.text("★ [PUBB] 大吉大利！" + winner.getName() + " 赢得了本局大逃杀胜利！ ★", NamedTextColor.GOLD, TextDecoration.BOLD));
        } else {
            Bukkit.broadcast(Component.text("[PUBB] 全员淘汰，本局平局！", NamedTextColor.YELLOW, TextDecoration.BOLD));
        }

        PubbTraceBridge.broadcastLeaderboard();
    }

    private void preparePlayer(Player p, World world, boolean dropMode) {
        core.cleanup().resetToCleanState(p, GameMode.SURVIVAL, true);
        p.getEnderChest().clear();
        p.setLevel(30);

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double x = rng.nextInt(-80, 81) + 0.5;
        double z = rng.nextInt(-80, 81) + 0.5;
        p.setRespawnLocation(new Location(world, zoneCenterX, 140.0, zoneCenterZ), true);
        if (dropMode) {
            p.teleport(new Location(world, x, 220.0, z));
            ItemStack elytra = createParachuteElytra();
            ItemStack rockets = createParachuteRockets();
            ItemStack anvil = new ItemStack(Material.ANVIL, 1);

            p.getInventory().setChestplate(elytra);
            p.getInventory().setItem(0, rockets);
            p.getInventory().setItem(8, anvil);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 240, 0, false, false));
            fallImmune.add(p.getUniqueId());
            p.updateInventory();

            // 跨世界传送后 2 tick 再次同步背包与胸甲，避免客户端隐藏鞘翅
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!p.isOnline() || state != State.AIRDROP || !alivePlayers.contains(p.getUniqueId())) return;
                if (p.getInventory().getChestplate() == null || p.getInventory().getChestplate().getType() != Material.ELYTRA) {
                    p.getInventory().setChestplate(createParachuteElytra());
                }
                p.updateInventory();
            }, 2L);
        } else {
            int y = world.getHighestBlockYAt((int) x, (int) z) + 1;
            p.teleport(new Location(world, x, Math.max(108, y), z));
            p.getInventory().setItem(8, new ItemStack(Material.ANVIL, 1));
            p.updateInventory();
        }
    }

    private static ItemStack createParachuteElytra() {
        ItemStack elytra = new ItemStack(Material.ELYTRA, 1);
        if (elytra.getItemMeta() instanceof Damageable dmg) {
            // 严格对齐原数据包 pubb:drop/equip：damage=300（432-300 = 剩余 132 耐久）
            dmg.setDamage(300);
            elytra.setItemMeta(dmg);
        }
        return elytra;
    }

    private static ItemStack createParachuteRockets() {
        ItemStack rockets = new ItemStack(Material.FIREWORK_ROCKET, 3);
        if (rockets.getItemMeta() instanceof FireworkMeta fm) {
            fm.setPower(2);
            rockets.setItemMeta(fm);
        }
        return rockets;
    }

    private void clearParachuteGear(Player p) {
        boolean changed = false;
        if (p.getInventory().getChestplate() != null && p.getInventory().getChestplate().getType() == Material.ELYTRA) {
            p.getInventory().setChestplate(null);
            changed = true;
        }
        if (p.getInventory().contains(Material.ELYTRA)) {
            p.getInventory().remove(Material.ELYTRA);
            changed = true;
        }
        if (p.getInventory().contains(Material.FIREWORK_ROCKET)) {
            p.getInventory().remove(Material.FIREWORK_ROCKET);
            changed = true;
        }
        if (p.hasPotionEffect(PotionEffectType.SLOW_FALLING)) {
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
        }
        if (changed) {
            p.updateInventory();
        }
    }

    private List<Player> onlineAlive() {
        List<Player> list = new ArrayList<>();
        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) list.add(p);
        }
        return list;
    }

    private void showZoneBar() {
        hideZoneBar();
        zoneBar = BossBar.bossBar(Component.text("PUBB 大逃杀", NamedTextColor.GOLD), 1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        for (UUID id : participants) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.showBossBar(zoneBar);
        }
    }

    private void updateZoneBar(int aliveCount) {
        if (zoneBar == null) return;
        int sec = Math.max(0, (timerTicks + 19) / 20);
        float prog = Math.clamp((float) timerTicks / (float) Math.max(1, maxTimerTicks), 0.0f, 1.0f);
        String tag = shrinking ? "缩圈中" : state.label;
        zoneBar.name(Component.text(
            String.format("PUBB · %s (阶段 %d) ｜ 剩余 %ds ｜ 存活 %d 人", tag, zoneStage, sec, aliveCount),
            shrinking ? NamedTextColor.RED : NamedTextColor.GOLD
        ));
        zoneBar.color(shrinking ? BossBar.Color.RED : BossBar.Color.YELLOW);
        zoneBar.progress(prog);
    }

    private void hideZoneBar() {
        if (zoneBar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(zoneBar);
        zoneBar = null;
    }

    public String stateLabel() { return state.label; }
    public int zoneStage() { return zoneStage; }
    public int aliveCount() { return alivePlayers.size(); }
    public int remainingSeconds() { return Math.max(0, (timerTicks + 19) / 20); }

    @Override
    public String probeSummary() {
        return String.format("PUBB：状态=%s ｜ 建图=%d/25 (失败%d) ｜ 阶段=%d ｜ 物资箱=%d ｜ 存活=%d/%d",
            state.label, mapGen.placedCount(), mapGen.failedCount(), zoneStage, lootEngine.placedBoxCount(), alivePlayers.size(), participants.size());
    }
}
