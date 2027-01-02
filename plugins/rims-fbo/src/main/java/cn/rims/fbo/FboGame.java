package cn.rims.fbo;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Force Back Others (FBO) 完整状态机与 RimsGame 接入实现。
 */
public final class FboGame implements RimsGame, Listener {
    public enum Mode {
        RANDOM("随机模式"),
        TO_DEATH("To Death · 最后存活"),
        TO_TOP("To Top · 限时积分");

        final String label;

        Mode(String label) {
            this.label = label;
        }
    }

    public enum State {
        IDLE(0, "空闲"),
        PLAYING(1, "对局中"),
        SIGNUP(2, "报名中"),
        WIPING(3, "清场中");

        final int code;
        final String label;

        State(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final FboPlugin plugin;
    private final RimsCorePlugin core;
    private final FboArena arena = new FboArena();
    private final NamespacedKey kitTagKey;

    private State state = State.IDLE;
    private Mode requestedMode = Mode.RANDOM;
    private Mode pendingMode = Mode.RANDOM;
    private Mode activeMode = Mode.TO_DEATH;
    private int elapsedTicks = 0;
    private int toTopRemainingTicks = 0;
    private boolean debugMode = false;
    private boolean pendingDebugMode = false;

    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> alivePlayers = new HashSet<>();
    private final Map<UUID, Integer> scores = new HashMap<>();
    private final Map<UUID, UUID> lastAttacker = new HashMap<>();
    private final Map<UUID, Long> lastAttackTime = new HashMap<>();
    private final Map<Location, Long> tempWoolExpiry = new HashMap<>();

    public FboGame(FboPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
        this.kitTagKey = new NamespacedKey(plugin, "fbo_kit");
    }

    @Override
    public GameId id() {
        return GameId.FBO;
    }

    @Override
    public boolean isRunning() {
        return state != State.IDLE;
    }

    @Override
    public int minPlayers() {
        return debugMode ? 1 : Math.clamp(plugin.getConfig().getInt("min-players", 2), 1, 8);
    }

    @Override
    public int maxPlayers() {
        return Math.clamp(plugin.getConfig().getInt("max-players", 8), 2, 8);
    }

    @Override
    public String checkJoinBlockedReason(Player player) {
        if (state == State.PLAYING || state == State.WIPING) {
            return "FBO 正在对局或清场中，暂时无法报名。";
        }
        return null;
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(FboArena.WORLD_NAME, ArenaWorldType.OCEAN_BEDROCK);
    }

    public boolean startSignup(Mode mode) {
        this.pendingMode = mode;
        this.pendingDebugMode = false;
        int ticks = core.plan().resolveLobbySeconds(plugin.getConfig().getInt("lobby-time-seconds", 0)) * 20;
        return core.plan().open(PlanRequest.signup(GameId.FBO, true, ticks, 0));
    }

    public boolean ministerStart(Player admin, Mode mode) {
        String lobbyWorld = core.getConfig().getString("lobby.world", "world");
        if (!admin.getWorld().getName().equals(lobbyWorld)) {
            admin.sendMessage(Component.text("[FBO] 请在主世界执行 ministerstart。", NamedTextColor.RED));
            return false;
        }
        if (!core.signup().isPending(admin.getUniqueId(), GameId.FBO) && !core.signup().join(admin, GameId.FBO)) {
            return false;
        }
        this.pendingMode = mode;
        this.pendingDebugMode = true;
        boolean ok = core.plan().open(PlanRequest.direct(GameId.FBO, false, 0, 0, false));
        if (!ok) {
            core.signup().leaveGame(admin, GameId.FBO);
        }
        return ok;
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.requestedMode = this.pendingMode;
        this.debugMode = this.pendingDebugMode;
        this.state = ctx.isSignupMode() ? State.SIGNUP : State.WIPING;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        arena.wipe(arenaWorld());
        core.plan().markReady(GameId.FBO);
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> players = new ArrayList<>();
        for (Player p : core.signup().getOnlinePending(GameId.FBO)) {
            players.add(p);
            core.signup().consume(p);
        }
        if (players.isEmpty()) {
            stopGame(true);
            return;
        }

        World world = arenaWorld();
        FboArena.MapVariant variant = arena.generateRandom(world);
        this.activeMode = requestedMode == Mode.RANDOM
            ? (ThreadLocalRandom.current().nextBoolean() ? Mode.TO_DEATH : Mode.TO_TOP)
            : requestedMode;
        this.state = State.PLAYING;
        this.elapsedTicks = 0;
        this.toTopRemainingTicks = (debugMode ? 20 : plugin.getConfig().getInt("to-top-duration-seconds", 180)) * 20;

        participants.clear();
        alivePlayers.clear();
        scores.clear();
        lastAttacker.clear();
        lastAttackTime.clear();

        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            core.transfer().leavePitIfNeeded(p);
            participants.add(p.getUniqueId());
            alivePlayers.add(p.getUniqueId());
            scores.put(p.getUniqueId(), 0);
            preparePlayer(p, arena.spawnPoint(world, i, players.size()), true);
        }

        Bukkit.broadcast(Component.text(
            "[FBO] 对局开始！模式：" + activeMode.label + " ｜ 地图：" + variant.label + " ｜ 参赛 " + players.size() + " 人",
            NamedTextColor.GOLD, TextDecoration.BOLD
        ));
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        if (core.plan().isActiveFor(GameId.FBO)) {
            core.plan().cancel(GameId.FBO, silent);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;
        debugMode = false;
        elapsedTicks = 0;

        for (Location loc : tempWoolExpiry.keySet()) {
            if (loc.getBlock().getType() == Material.WHITE_WOOL) {
                loc.getBlock().setType(Material.AIR, false);
            }
        }
        tempWoolExpiry.clear();

        World world = Bukkit.getWorld(FboArena.WORLD_NAME);
        if (world != null) {
            arena.clearNonPlayers(world);
        }
        for (UUID id : new HashSet<>(participants)) {
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        core.dimensions().evacuateWorld(FboArena.WORLD_NAME);
        participants.clear();
        alivePlayers.clear();
        scores.clear();
        lastAttacker.clear();
        lastAttackTime.clear();
        core.music().stopAll();

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[FBO] 对局已中止，所有玩家已返回大厅。", NamedTextColor.YELLOW));
        }
    }

    public void tick() {
        if (state != State.PLAYING) return;
        boolean anyOnline = participants.stream()
            .map(Bukkit::getPlayer)
            .anyMatch(p -> p != null && p.isOnline());
        if (!anyOnline) {
            Bukkit.broadcast(Component.text(
                "[FBO] 房间内已无玩家，本局结算（时长 " + (elapsedTicks / 20) + " 秒）并自动结束。",
                NamedTextColor.YELLOW
            ));
            stopGame(true);
            return;
        }
        elapsedTicks++;

        World world = arenaWorld();
        int arrowInterval = Math.max(1, plugin.getConfig().getInt("arrow-interval-ticks", 100));
        int pearlInterval = Math.max(1, plugin.getConfig().getInt("pearl-interval-ticks", 200));
        int refillInterval = Math.max(1, plugin.getConfig().getInt("refill-interval-ticks", 1200));

        // 统一驱动临时羊毛过期清除（零覆盖竞态）
        if (!tempWoolExpiry.isEmpty()) {
            var it = tempWoolExpiry.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                if (elapsedTicks >= e.getValue()) {
                    if (e.getKey().getBlock().getType() == Material.WHITE_WOOL) {
                        e.getKey().getBlock().setType(Material.AIR, false);
                    }
                    it.remove();
                }
            }
        }

        if (elapsedTicks % arrowInterval == 0) {
            dropSkyItem(world, new ItemStack(Material.ARROW, 1));
        }
        if (elapsedTicks % pearlInterval == 0) {
            dropSkyItem(world, new ItemStack(Material.ENDER_PEARL, 1));
        }
        if (elapsedTicks % refillInterval == 0) {
            for (UUID id : alivePlayers) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) refillKit(p);
            }
        }

        // 检查落台
        List<Player> fallen = new ArrayList<>();
        for (UUID id : new HashSet<>(alivePlayers)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                alivePlayers.remove(id);
                continue;
            }
            if (p.getLocation().getY() <= FboArena.ELIM_Y) {
                fallen.add(p);
            }
        }
        for (Player p : fallen) {
            handleFall(p, world);
        }

        // 胜负判定
        if (activeMode == Mode.TO_DEATH) {
            if (debugMode) {
                if (elapsedTicks >= 200 || alivePlayers.isEmpty()) {
                    String winner = alivePlayers.isEmpty() ? "无" : nameOf(alivePlayers.iterator().next());
                    Bukkit.broadcast(Component.text("[FBO 调试] To Death 结束！胜者：" + winner, NamedTextColor.GOLD, TextDecoration.BOLD));
                    stopGame(true);
                }
            } else {
                boolean finished = participants.size() >= 2 ? alivePlayers.size() <= 1 : alivePlayers.isEmpty();
                if (finished) {
                    String winner = alivePlayers.isEmpty() ? "无（平局）" : nameOf(alivePlayers.iterator().next());
                    Bukkit.broadcast(Component.text("[FBO] To Death 结束！最终胜者：" + winner, NamedTextColor.GOLD, TextDecoration.BOLD));
                    stopGame(true);
                }
            }
        } else {
            toTopRemainingTicks--;
            if (toTopRemainingTicks <= 0) {
                int maxScore = scores.values().stream().mapToInt(Integer::intValue).max().orElse(0);
                if (maxScore <= 0) {
                    Bukkit.broadcast(Component.text("[FBO] To Top 时间到！全员 0 分，本局平局！", NamedTextColor.YELLOW, TextDecoration.BOLD));
                } else {
                    List<String> winners = scores.entrySet().stream()
                        .filter(e -> e.getValue() == maxScore)
                        .map(e -> nameOf(e.getKey()))
                        .toList();
                    Bukkit.broadcast(Component.text("[FBO] To Top 时间到！最高分胜者：" + String.join("、", winners) + "（" + maxScore + " 分）", NamedTextColor.GOLD, TextDecoration.BOLD));
                }
                stopGame(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (state != State.PLAYING) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!victim.getWorld().getName().equals(FboArena.WORLD_NAME) || !alivePlayers.contains(victim.getUniqueId())) return;
        if (elapsedTicks < 40) {
            event.setCancelled(true);
            return;
        }

        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof org.bukkit.entity.Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }
        if (attacker != null && !attacker.equals(victim) && alivePlayers.contains(attacker.getUniqueId())) {
            lastAttacker.put(victim.getUniqueId(), attacker.getUniqueId());
            lastAttackTime.put(victim.getUniqueId(), System.currentTimeMillis());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (state != State.PLAYING) return;
        if (!event.getBlock().getWorld().getName().equals(FboArena.WORLD_NAME)) return;
        if (!alivePlayers.contains(event.getPlayer().getUniqueId()) || event.getBlockPlaced().getType() != Material.WHITE_WOOL) {
            event.setCancelled(true);
            return;
        }
        int delay = Math.max(1, plugin.getConfig().getInt("temp-wool-ticks", 100));
        tempWoolExpiry.put(event.getBlockPlaced().getLocation(), (long) elapsedTicks + delay);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (state != State.PLAYING) return;
        if (!event.getBlock().getWorld().getName().equals(FboArena.WORLD_NAME)) return;
        if (!alivePlayers.contains(event.getPlayer().getUniqueId()) || event.getBlock().getType() != Material.WHITE_WOOL) {
            event.setCancelled(true);
            return;
        }
        event.setDropItems(false);
        tempWoolExpiry.remove(event.getBlock().getLocation());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (participants.contains(id)) {
            alivePlayers.remove(id);
            core.cleanup().markPendingReset(id);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        if (state != State.PLAYING || !alivePlayers.contains(p.getUniqueId())) return;
        event.getDrops().clear();
        handleFall(p, arenaWorld());
    }

    @EventHandler
    public void onEndermiteSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() == EntityType.ENDERMITE
            && event.getLocation().getWorld().getName().equals(FboArena.WORLD_NAME)) {
            event.setCancelled(true);
        }
    }

    private void handleFall(Player victim, World world) {
        UUID killerId = resolveRecentAttacker(victim.getUniqueId());
        if (killerId != null) {
            int nextScore = scores.merge(killerId, 1, Integer::sum);
            Bukkit.broadcast(Component.text(
                "[FBO] " + nameOf(killerId) + " 将 " + victim.getName() + " 击落擂台！（" + nextScore + " 分）",
                NamedTextColor.AQUA
            ));
        } else {
            Bukkit.broadcast(Component.text("[FBO] " + victim.getName() + " 掉下了擂台！", NamedTextColor.GRAY));
        }

        if (activeMode == Mode.TO_DEATH) {
            alivePlayers.remove(victim.getUniqueId());
            victim.setGameMode(GameMode.SPECTATOR);
            victim.getInventory().clear();
            victim.teleport(new Location(world, 0.5, FboArena.TOP_Y + 12.0, 0.5));
        } else {
            lastAttacker.remove(victim.getUniqueId());
            lastAttackTime.remove(victim.getUniqueId());
            int idx = ThreadLocalRandom.current().nextInt(Math.max(1, participants.size()));
            preparePlayer(victim, arena.spawnPoint(world, idx, Math.max(1, participants.size())), false);
            victim.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, PotionEffect.INFINITE_DURATION, 4, false, false));
        }
    }

    private UUID resolveRecentAttacker(UUID victimId) {
        Long ts = lastAttackTime.get(victimId);
        if (ts == null || System.currentTimeMillis() - ts > 8000L) {
            return null;
        }
        return lastAttacker.get(victimId);
    }

    private void dropSkyItem(World world, ItemStack item) {
        List<Player> onlineAlive = alivePlayers.stream()
            .map(Bukkit::getPlayer)
            .filter(p -> p != null && p.isOnline())
            .toList();
        if (onlineAlive.isEmpty()) return;
        Player target = onlineAlive.get(ThreadLocalRandom.current().nextInt(onlineAlive.size()));
        Location dropLoc = target.getLocation().clone().add(0.0, 30.0, 0.0);
        var dropped = world.dropItem(dropLoc, item);
        dropped.setPickupDelay(20);
    }

    private void preparePlayer(Player player, Location spawn, boolean openingFreeze) {
        core.cleanup().resetToCleanState(player, GameMode.SURVIVAL, true);
        player.teleport(spawn);
        refillKit(player);

        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 4, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, PotionEffect.INFINITE_DURATION, 0, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, PotionEffect.INFINITE_DURATION, 0, false, false));
        if (openingFreeze) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 3, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, false));
        }
    }

    private void refillKit(Player player) {
        // 羊毛补满 64
        int woolCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.WHITE_WOOL) {
                woolCount += item.getAmount();
            }
        }
        if (woolCount < 64) {
            player.getInventory().remove(Material.WHITE_WOOL);
            core.layouts().placeItem(player, "fbo", "wool", 3, taggedItem(Material.WHITE_WOOL, 64, "wool", Map.of(), false));
        }
        if (!hasKitItem(player, "stick")) {
            core.layouts().placeItem(player, "fbo", "stick", 0, taggedItem(Material.STICK, 1, "stick", Map.of(Enchantment.KNOCKBACK, 1), false));
        }
        if (!hasKitItem(player, "bow")) {
            core.layouts().placeItem(player, "fbo", "bow", 1, taggedItem(Material.BOW, 1, "bow", Map.of(Enchantment.PUNCH, 2), true));
        }
        if (!hasKitItem(player, "shears")) {
            core.layouts().placeItem(player, "fbo", "shears", 2, taggedItem(Material.SHEARS, 1, "shears", Map.of(Enchantment.EFFICIENCY, 5), true));
        }
    }

    private boolean hasKitItem(Player player, String tag) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String val = item.getItemMeta().getPersistentDataContainer().get(kitTagKey, PersistentDataType.STRING);
            if (tag.equals(val)) return true;
        }
        return false;
    }

    private ItemStack taggedItem(Material mat, int amount, String tag, Map<Enchantment, Integer> enchants, boolean unbreakable) {
        ItemStack stack = new ItemStack(mat, amount);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(kitTagKey, PersistentDataType.STRING, tag);
            meta.setUnbreakable(unbreakable);
            for (var e : enchants.entrySet()) {
                meta.addEnchant(e.getKey(), e.getValue(), true);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private static String nameOf(UUID id) {
        Player p = Bukkit.getPlayer(id);
        return p == null ? id.toString().substring(0, 8) : p.getName();
    }

    public String stateLabel() { return state.label; }
    public String modeLabel() { return activeMode.label; }
    public String mapLabel() { return arena.currentVariant().label; }
    public int aliveCount() { return alivePlayers.size(); }
    public int remainingSeconds() {
        return activeMode == Mode.TO_TOP
            ? Math.max(0, (toTopRemainingTicks + 19) / 20)
            : (elapsedTicks / 20);
    }

    @Override
    public String probeSummary() {
        return String.format("FBO：状态=%s ｜ 模式=%s ｜ 地图=%s ｜ 存活=%d/%d",
            state.label, activeMode.label, arena.currentVariant().label, alivePlayers.size(), participants.size());
    }
}
