package cn.rims.bridge;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.music.MusicCue;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanMode;
import cn.rims.core.plan.PlanRequest;
import cn.rims.trace.RimsTracePlugin;
import cn.rims.trace.TraceSessionConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 战桥完整状态机与 RimsGame 接入实现。
 */
public final class BridgeGame implements RimsGame, Listener {
    public enum Team {
        RED("红队", NamedTextColor.RED, Color.fromRGB(0xFF2D00), Material.RED_WOOL),
        BLUE("蓝队", NamedTextColor.AQUA, Color.fromRGB(0x00E5FF), Material.BLUE_WOOL);

        final String label;
        final NamedTextColor chatColor;
        final Color armorColor;
        final Material wool;

        Team(String label, NamedTextColor chatColor, Color armorColor, Material wool) {
            this.label = label;
            this.chatColor = chatColor;
            this.armorColor = armorColor;
            this.wool = wool;
        }
    }

    public enum State {
        IDLE(0, "空闲"),
        PREPARING(1, "备场"),
        PLAYING(3, "对局中"),
        GOAL_PAUSE(4, "进球复位"),
        GAME_OVER(5, "结算中");

        final int code;
        final String label;

        State(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final BridgePlugin plugin;
    private final RimsCorePlugin core;
    private final BridgeArena arena = new BridgeArena();

    private State state = State.IDLE;
    private boolean testMode = false;
    private int redScore = 0;
    private int blueScore = 0;
    private int remainingTimeTicks = 0;
    private int pauseTicks = 0;

    private final Map<UUID, Team> preselectedTeams = new HashMap<>();
    private final Map<UUID, Team> playerTeams = new HashMap<>();
    private final Map<UUID, Integer> respawnTimers = new HashMap<>();
    private final Map<UUID, Integer> arrowTimers = new HashMap<>();

    public BridgeGame(BridgePlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
    }

    @Override
    public GameId id() {
        return GameId.BRIDGE;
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
        if (state.code >= State.PLAYING.code) {
            return "战桥正在对局中，暂时无法报名。";
        }
        return null;
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(BridgeArena.WORLD_NAME, ArenaWorldType.OCEAN_BEDROCK);
    }

    public boolean startSignup() {
        int ticks = Math.max(1, plugin.getConfig().getInt("lobby-time-seconds", 60)) * 20;
        this.testMode = false;
        return core.plan().open(PlanRequest.signup(GameId.BRIDGE, true, ticks, 400));
    }

    public boolean startTest() {
        this.testMode = true;
        return core.plan().open(PlanRequest.direct(GameId.BRIDGE, false, 60, 400, false));
    }

    public void selectTeam(Player player, Team team) {
        if (state.code >= State.PLAYING.code) {
            player.sendMessage(Component.text("[战桥] 对局进行中不可更换预选队伍。", NamedTextColor.RED));
            return;
        }
        if (team == null) {
            preselectedTeams.remove(player.getUniqueId());
            player.sendMessage(Component.text("[战桥] 已清除预选队伍。", NamedTextColor.GRAY));
        } else {
            preselectedTeams.put(player.getUniqueId(), team);
            player.sendMessage(Component.text("[战桥] 已预选 " + team.label + "。", team.chatColor));
        }
    }

    public boolean debugBuildNow() {
        return arena.build(plugin, core.structures(), arenaWorld());
    }

    @Override
    public void onPlanAdmit(PlanContext ctx) {
        this.state = State.PREPARING;
        this.testMode = ctx.mode() == PlanMode.DIRECT;
    }

    @Override
    public void onPlanBuild(PlanContext ctx) {
        World world = arenaWorld();
        if (arena.build(plugin, core.structures(), world)) {
            core.plan().markReady(GameId.BRIDGE);
        }
    }

    @Override
    public void onPlanEnter(PlanContext ctx) {
        List<Player> candidates = new ArrayList<>();
        if (ctx.isSignupMode()) {
            for (Player p : core.signup().getOnlinePending(GameId.BRIDGE)) {
                candidates.add(p);
                core.signup().consume(p);
            }
        } else {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
                    candidates.add(p);
                }
            }
        }

        if (candidates.isEmpty()) {
            stopGame(true);
            return;
        }

        assignTeams(candidates);
        World world = arenaWorld();
        core.gameRules().acquire(world, GameRules.KEEP_INVENTORY, "bridge", true);
        core.gameRules().acquire(world, GameRules.PVP, "bridge", true);
        core.gameRules().acquire(world, GameRules.IMMEDIATE_RESPAWN, "bridge", true);

        this.redScore = 0;
        this.blueScore = 0;
        this.remainingTimeTicks = plugin.getConfig().getInt("time-limit-seconds", 600) * 20;
        this.respawnTimers.clear();
        this.arrowTimers.clear();
        this.state = State.PLAYING;

        RimsTracePlugin tracePlugin = RimsTracePlugin.get();
        if (tracePlugin != null) {
            tracePlugin.trace().configure(new TraceSessionConfig(null, null, null, false));
            tracePlugin.trace().resetAll();
        }

        for (Player p : candidates) {
            core.transfer().leavePitIfNeeded(p);
            Team team = playerTeams.get(p.getUniqueId());
            if (team == null) continue;
            spawnPlayer(p, team, world, false);
            if (tracePlugin != null) {
                tracePlugin.trace().enablePlayer(p);
            }
            p.sendMessage(Component.text("[战桥] 你被分配到 " + team.label + "，冲进对方洞口得分！", team.chatColor, TextDecoration.BOLD));
        }

        core.music().playDelayed(MusicCue.BRIDGE_START, 4L);
    }

    @Override
    public void onPlanAbort(PlanContext ctx, boolean silent) {
        stopGame(silent);
    }

    public void stopGame(boolean silent) {
        if (core.plan().isActiveFor(GameId.BRIDGE)) {
            core.plan().cancel(GameId.BRIDGE);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;
        respawnTimers.clear();
        arrowTimers.clear();

        RimsTracePlugin tracePlugin = RimsTracePlugin.get();
        World world = Bukkit.getWorld(BridgeArena.WORLD_NAME);
        if (world != null) {
            core.gameRules().release(world, GameRules.KEEP_INVENTORY, "bridge");
            core.gameRules().release(world, GameRules.PVP, "bridge");
            core.gameRules().release(world, GameRules.IMMEDIATE_RESPAWN, "bridge");
        }

        for (UUID id : new HashSet<>(playerTeams.keySet())) {
            if (tracePlugin != null) {
                tracePlugin.trace().disablePlayer(id);
            }
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.getInventory().clear();
                for (PotionEffect eff : p.getActivePotionEffects()) {
                    p.removePotionEffect(eff.getType());
                }
                p.setGameMode(GameMode.ADVENTURE);
                core.dimensions().sendToLobby(p);
            }
        }
        playerTeams.clear();
        core.dimensions().evacuateWorld(BridgeArena.WORLD_NAME);
        core.music().stopAll();

        if (wasRunning && !silent) {
            Bukkit.broadcast(Component.text("[战桥] 对局已中止，所有玩家已返回大厅。", NamedTextColor.YELLOW));
        }
    }

    public void tick() {
        if (state == State.IDLE || state == State.PREPARING) {
            return;
        }

        if (state == State.GOAL_PAUSE) {
            pauseTicks--;
            if (pauseTicks <= 0) {
                resetRoundAfterGoal();
            }
            return;
        }

        if (state == State.GAME_OVER) {
            pauseTicks--;
            if (pauseTicks <= 0) {
                stopGame(true);
            }
            return;
        }

        // PLAYING
        if (remainingTimeTicks > 0) {
            remainingTimeTicks--;
            if (remainingTimeTicks == 0) {
                if (redScore > blueScore) {
                    finishWinner(Team.RED, "时间到");
                    return;
                } else if (blueScore > redScore) {
                    finishWinner(Team.BLUE, "时间到");
                    return;
                } else {
                    Bukkit.broadcast(Component.text("[战桥] 常规时间平分，进入加时赛（先得分者胜）！", NamedTextColor.GOLD, TextDecoration.BOLD));
                }
            }
        }

        World world = arenaWorld();
        tickRespawns(world);
        tickPlayersAndGoals(world);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Team team = playerTeams.get(victim.getUniqueId());
        if (state != State.PLAYING || team == null) return;
        startRespawn(victim, team);
    }

    public void scoreFor(Team scoringTeam, String scorerName) {
        if (state != State.PLAYING) return;
        if (scoringTeam == Team.RED) redScore++;
        else blueScore++;

        int target = plugin.getConfig().getInt("target-goals", 5);
        Bukkit.broadcast(Component.text(
            "[战桥] " + scorerName + " 为 " + scoringTeam.label + " 拿下一分！当前比分 红 " + redScore + " : " + blueScore + " 蓝",
            scoringTeam.chatColor, TextDecoration.BOLD
        ));

        Title title = Title.title(
            Component.text(scoringTeam.label + " 得分！", scoringTeam.chatColor, TextDecoration.BOLD),
            Component.text("红 " + redScore + " : " + blueScore + " 蓝", NamedTextColor.WHITE),
            Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1400), Duration.ofMillis(300))
        );
        for (UUID id : playerTeams.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.showTitle(title);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            }
        }

        boolean overtimeWin = remainingTimeTicks == 0 && redScore != blueScore;
        if (overtimeWin || (target > 0 && (redScore >= target || blueScore >= target))) {
            finishWinner(scoringTeam, overtimeWin ? "加时绝杀" : "率先达到目标分");
            return;
        }

        this.state = State.GOAL_PAUSE;
        this.pauseTicks = 40;
    }

    private void resetRoundAfterGoal() {
        World world = arenaWorld();
        if (plugin.getConfig().getBoolean("restore-on-goal", true)) {
            arena.build(plugin, core.structures(), world);
        }
        respawnTimers.clear();
        arrowTimers.clear();
        for (var entry : playerTeams.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null) {
                spawnPlayer(p, entry.getValue(), world, false);
            }
        }
        this.state = State.PLAYING;
    }

    private void finishWinner(Team winner, String reason) {
        this.state = State.GAME_OVER;
        this.pauseTicks = 100;
        core.music().stopAll();
        Bukkit.broadcast(Component.text(
            "[战桥] " + winner.label + " 获胜（" + reason + "，最终比分 红 " + redScore + " : " + blueScore + " 蓝）！",
            winner.chatColor, TextDecoration.BOLD
        ));
    }

    private void tickRespawns(World world) {
        List<UUID> ready = new ArrayList<>();
        for (var entry : respawnTimers.entrySet()) {
            int left = entry.getValue() - 1;
            if (left <= 0) {
                ready.add(entry.getKey());
            } else {
                entry.setValue(left);
            }
        }
        for (UUID id : ready) {
            respawnTimers.remove(id);
            Player p = Bukkit.getPlayer(id);
            Team team = playerTeams.get(id);
            if (p != null && team != null) {
                spawnPlayer(p, team, world, true);
            }
        }
    }

    private void tickPlayersAndGoals(World world) {
        int arrowMax = plugin.getConfig().getInt("arrow-max", 3);
        int arrowBase = plugin.getConfig().getInt("arrow-base-ticks", 300);
        int arrowStep = plugin.getConfig().getInt("arrow-step-ticks", 40);
        int arrowMin = plugin.getConfig().getInt("arrow-min-ticks", 20);

        for (var entry : playerTeams.entrySet()) {
            UUID id = entry.getKey();
            Team team = entry.getValue();
            Player p = Bukkit.getPlayer(id);
            if (p == null || respawnTimers.containsKey(id)) continue;

            // 落水判定
            if (p.getLocation().getY() <= 63.0) {
                startRespawn(p, team);
                continue;
            }

            // 进球判定
            if (team == Team.RED && arena.isInBlueGoal(p.getLocation())) {
                scoreFor(Team.RED, p.getName());
                return;
            }
            if (team == Team.BLUE && arena.isInRedGoal(p.getLocation())) {
                scoreFor(Team.BLUE, p.getName());
                return;
            }

            // 阶梯补箭
            int arrows = countArrows(p);
            if (arrows > arrowMax) {
                p.getInventory().removeItem(new ItemStack(Material.ARROW, arrows - arrowMax));
                arrowTimers.remove(id);
            } else if (arrows < arrowMax) {
                int missing = arrowMax - arrows;
                int targetInterval = Math.max(arrowMin, arrowBase - missing * arrowStep);
                int cur = arrowTimers.getOrDefault(id, targetInterval);
                if (cur > targetInterval) cur = targetInterval;
                cur--;
                if (cur <= 0) {
                    p.getInventory().addItem(new ItemStack(Material.ARROW, 1));
                    arrowTimers.remove(id);
                } else {
                    arrowTimers.put(id, cur);
                }
            } else {
                arrowTimers.remove(id);
            }
        }
    }

    private void startRespawn(Player player, Team team) {
        int delay = plugin.getConfig().getInt("respawn-delay-ticks", 60);
        respawnTimers.put(player.getUniqueId(), delay);
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(arena.spectatorSpawn(arenaWorld()));
        player.sendActionBar(Component.text("3 秒后复活…", NamedTextColor.YELLOW));
    }

    private void spawnPlayer(Player player, Team team, World world, boolean isRespawn) {
        player.getInventory().clear();
        for (PotionEffect eff : player.getActivePotionEffects()) {
            player.removePotionEffect(eff.getType());
        }
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        player.teleport(team == Team.RED ? arena.redSpawn(world) : arena.blueSpawn(world));

        // 战桥标准装备
        ItemStack sword = new ItemStack(Material.WOODEN_SWORD);
        ItemMeta swordMeta = sword.getItemMeta();
        if (swordMeta != null) {
            swordMeta.addEnchant(Enchantment.KNOCKBACK, 2, true);
            swordMeta.setUnbreakable(true);
            sword.setItemMeta(swordMeta);
        }
        ItemStack bow = new ItemStack(Material.BOW);
        ItemMeta bowMeta = bow.getItemMeta();
        if (bowMeta != null) {
            bowMeta.addEnchant(Enchantment.PUNCH, 1, true);
            bowMeta.setUnbreakable(true);
            bow.setItemMeta(bowMeta);
        }
        ItemStack shears = new ItemStack(Material.SHEARS);
        ItemMeta shearsMeta = shears.getItemMeta();
        if (shearsMeta != null) {
            shearsMeta.setUnbreakable(true);
            shears.setItemMeta(shearsMeta);
        }

        player.getInventory().setItem(0, sword);
        player.getInventory().setItem(1, bow);
        player.getInventory().setItem(2, shears);
        player.getInventory().setItem(3, new ItemStack(team.wool, 64));
        player.getInventory().setItem(4, new ItemStack(Material.BREAD, 4));
        player.getInventory().setItem(5, new ItemStack(Material.GOLDEN_APPLE, 1));
        player.getInventory().setItem(8, new ItemStack(Material.ARROW, plugin.getConfig().getInt("arrow-max", 3)));

        player.getInventory().setHelmet(dyedArmor(Material.LEATHER_HELMET, team.armorColor));
        player.getInventory().setChestplate(dyedArmor(Material.LEATHER_CHESTPLATE, team.armorColor));
        player.getInventory().setLeggings(dyedArmor(Material.LEATHER_LEGGINGS, team.armorColor));
        player.getInventory().setBoots(dyedArmor(Material.LEATHER_BOOTS, team.armorColor));

        // 全程抗性提升 I；复活附带 3 秒抗火
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false));
        if (isRespawn) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
        }
    }

    private static ItemStack dyedArmor(Material mat, Color color) {
        ItemStack stack = new ItemStack(mat);
        if (stack.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            meta.setUnbreakable(true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void assignTeams(List<Player> candidates) {
        playerTeams.clear();
        List<Player> unassigned = new ArrayList<>();
        int red = 0;
        int blue = 0;

        for (Player p : candidates) {
            Team pre = preselectedTeams.get(p.getUniqueId());
            if (pre == Team.RED) {
                playerTeams.put(p.getUniqueId(), Team.RED);
                red++;
            } else if (pre == Team.BLUE) {
                playerTeams.put(p.getUniqueId(), Team.BLUE);
                blue++;
            } else {
                unassigned.add(p);
            }
        }

        Collections.shuffle(unassigned);
        for (Player p : unassigned) {
            if (red <= blue) {
                playerTeams.put(p.getUniqueId(), Team.RED);
                red++;
            } else {
                playerTeams.put(p.getUniqueId(), Team.BLUE);
                blue++;
            }
        }

        if (plugin.getConfig().getBoolean("auto-balance", true) && candidates.size() >= 2) {
            while (Math.abs(red - blue) > 1) {
                Team heavy = red > blue ? Team.RED : Team.BLUE;
                Team light = heavy == Team.RED ? Team.BLUE : Team.RED;
                UUID moveId = playerTeams.entrySet().stream()
                    .filter(e -> e.getValue() == heavy)
                    .map(Map.Entry::getKey)
                    .findFirst().orElse(null);
                if (moveId == null) break;
                playerTeams.put(moveId, light);
                if (heavy == Team.RED) { red--; blue++; } else { blue--; red++; }
            }
        }

        Bukkit.broadcast(Component.text("[战桥] 分队完成：红队 " + red + " 人 ｜ 蓝队 " + blue + " 人", NamedTextColor.AQUA));
    }

    private static int countArrows(Player player) {
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.ARROW) {
                total += item.getAmount();
            }
        }
        return total;
    }

    @Override
    public String probeSummary() {
        return String.format("战桥：状态=%s ｜ 场地就绪=%s ｜ 比分 红%d:蓝%d ｜ 玩家=%d",
            state.label, arena.isReady(), redScore, blueScore, playerTeams.size());
    }
}
