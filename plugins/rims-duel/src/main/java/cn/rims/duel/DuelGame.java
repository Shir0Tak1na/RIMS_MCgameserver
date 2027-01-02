package cn.rims.duel;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.config.KitStorage;
import cn.rims.core.dim.ArenaWorldType;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import cn.rims.core.plan.PlanContext;
import cn.rims.core.plan.PlanRequest;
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
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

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
    private DuelMode pendingMode = DuelMode.CLASSIC;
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
        if (!plugin.getConfig().getBoolean("modes." + selectedMode.key() + ".enabled", true)) {
            Bukkit.broadcast(Component.text("[Duel] 模式 " + selectedMode.label() + " 当前已在配置中禁用。", NamedTextColor.RED));
            return false;
        }
        this.pendingMode = selectedMode;
        int ticks = core.plan().resolveLobbySeconds(plugin.getConfig().getInt("signup-time-seconds", 0)) * 20;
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
        core.transfer().leavePitIfNeeded(player);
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
        this.mode = this.pendingMode;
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

        DuelTraceBridge.beginSession();

        prepareFighter(pA, arena.spawnA(world, mode.isSumoPool()), true);
        prepareFighter(pB, arena.spawnB(world, mode.isSumoPool()), false);
        DuelTraceBridge.enablePlayer(pA);
        DuelTraceBridge.enablePlayer(pB);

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
            core.plan().cancel(GameId.DUEL, silent);
            return;
        }
        boolean wasRunning = state != State.IDLE;
        state = State.IDLE;

        World world = Bukkit.getWorld(DuelArena.WORLD_NAME);
        if (world != null) {
            core.gameRules().release(world, GameRules.NATURAL_HEALTH_REGENERATION, "duel");
            arena.clear(world);
        }

        for (UUID id : ofNullable(fighterA, fighterB)) {
            DuelTraceBridge.disablePlayer(id);
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        for (UUID id : new HashSet<>(spectators)) {
            core.cleanup().returnToLobbyOrDefer(id, false);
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

        // 虚空掉落判定（校验世界）
        for (UUID id : ofNullable(fighterA, fighterB)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.getWorld().getName().equals(DuelArena.WORLD_NAME) && p.getLocation().getY() <= DuelArena.BASE_Y - 12) {
                UUID winner = id.equals(fighterA) ? fighterB : fighterA;
                finishMatch(winner, "击落虚空");
                return;
            }
        }

        // Crossbow 定时补给与石剑升级（1/3/5/7 分钟：锋利 II/III/IV/V）
        if (mode == DuelMode.CROSSBOW && (fightTicks == 1200 || fightTicks == 3600 || fightTicks == 6000 || fightTicks == 8400)) {
            int sharpLevel = switch (fightTicks) {
                case 1200 -> 2;
                case 3600 -> 3;
                case 6000 -> 4;
                default -> 5;
            };
            for (UUID id : ofNullable(fighterA, fighterB)) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    p.getInventory().remove(Material.STONE_SWORD);
                    ItemStack upgraded = new ItemStack(Material.STONE_SWORD);
                    ItemMeta sm = upgraded.getItemMeta();
                    if (sm != null) {
                        sm.addEnchant(Enchantment.SHARPNESS, sharpLevel, true);
                        sm.setUnbreakable(true);
                        upgraded.setItemMeta(sm);
                    }
                    p.getInventory().addItem(upgraded, new ItemStack(Material.ARROW, 32), new ItemStack(Material.GOLDEN_APPLE, 1), new ItemStack(Material.ENDER_PEARL, 1));
                    p.sendMessage(Component.text("[Duel] 阶段升级：石剑锋利 " + sharpLevel + " 与补给已发放！", NamedTextColor.AQUA));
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
    public void onFreezeDamage(EntityDamageEvent event) {
        if (state != State.FREEZE) return;
        if (event.getEntity() instanceof Player p && isFighter(p.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onFreezePlace(BlockPlaceEvent event) {
        if (state == State.FREEZE && isFighter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onFreezeBreak(BlockBreakEvent event) {
        if (state == State.FREEZE && isFighter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onFreezeInteract(PlayerInteractEvent event) {
        if (state == State.FREEZE && isFighter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onFreezeLaunch(ProjectileLaunchEvent event) {
        if (state == State.FREEZE && event.getEntity().getShooter() instanceof Player p && isFighter(p.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFreezeDrop(PlayerDropItemEvent event) {
        if (state == State.FREEZE && isFighter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    private boolean isFighter(UUID id) {
        return id != null && (id.equals(fighterA) || id.equals(fighterB));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (state != State.FIGHTING && state != State.FREEZE) return;
        UUID id = event.getPlayer().getUniqueId();
        if (!isFighter(id)) return;
        event.getDrops().clear();
        UUID winner = id.equals(fighterA) ? fighterB : fighterA;
        finishMatch(winner, "击杀");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (spectators.remove(id)) {
            core.cleanup().markPendingReset(id);
            return;
        }
        if (state != State.FREEZE && state != State.FIGHTING) return;
        if (isFighter(id)) {
            core.cleanup().markPendingReset(id);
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

        DuelTraceBridge.broadcastDuelReport(fighterA, nameA, fighterB, nameB);
        stopGame(true);
    }

    private void prepareFighter(Player p, Location spawn, boolean isRed) {
        core.transfer().leavePitIfNeeded(p);
        GameMode targetGm = (mode == DuelMode.BUILDUHC || mode == DuelMode.CROSSBOW) ? GameMode.SURVIVAL : GameMode.ADVENTURE;
        core.cleanup().resetToCleanState(p, targetGm, true);
        p.teleport(spawn);
        equipKit(p, isRed);
        if (mode == DuelMode.SUMO) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, PotionEffect.INFINITE_DURATION, 0, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, PotionEffect.INFINITE_DURATION, 4, false, false));
        }
    }

    private void equipKit(Player p, boolean isRed) {
        if (KitStorage.applyToPlayer(plugin.getConfig(), "modes." + mode.key() + ".kit", p)) {
            return;
        }
        switch (mode) {
            case CLASSIC -> {
                p.getInventory().setArmorContents(new ItemStack[]{
                    new ItemStack(Material.IRON_BOOTS), new ItemStack(Material.IRON_LEGGINGS),
                    new ItemStack(Material.IRON_CHESTPLATE), new ItemStack(Material.IRON_HELMET)
                });
                core.layouts().placeItem(p, "duel_classic", "sword", 0, new ItemStack(Material.IRON_SWORD));
                core.layouts().placeItem(p, "duel_classic", "axe", 1, new ItemStack(Material.IRON_AXE));
                core.layouts().placeItem(p, "duel_classic", "steak", 2, new ItemStack(Material.COOKED_BEEF, 16));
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
                core.layouts().placeItem(p, "duel_builduhc", "sword", 0, new ItemStack(Material.DIAMOND_SWORD));
                core.layouts().placeItem(p, "duel_builduhc", "bow", 1, new ItemStack(Material.BOW));
                core.layouts().placeItem(p, "duel_builduhc", "pickaxe", 2, new ItemStack(Material.DIAMOND_PICKAXE));
                core.layouts().placeItem(p, "duel_builduhc", "blocks", 3, new ItemStack(Material.COBBLESTONE, 64));
                core.layouts().placeItem(p, "duel_builduhc", "water", 4, new ItemStack(Material.WATER_BUCKET));
                core.layouts().placeItem(p, "duel_builduhc", "lava", 5, new ItemStack(Material.LAVA_BUCKET));
                core.layouts().placeItem(p, "duel_builduhc", "gapple", 6, new ItemStack(Material.GOLDEN_APPLE, 6));
                core.layouts().placeItem(p, "duel_builduhc", "arrows", 7, new ItemStack(Material.ARROW, 32));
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
                core.layouts().placeItem(p, "duel_archer", "bow", 0, bow);
                core.layouts().placeItem(p, "duel_archer", "steak", 1, new ItemStack(Material.COOKED_BEEF, 16));
                core.layouts().placeItem(p, "duel_archer", "arrows", 8, new ItemStack(Material.ARROW, 1));
            }
            case CROSSBOW -> {
                Color color = isRed ? Color.fromRGB(0xB02E26) : Color.fromRGB(0x3C44AA);
                p.getInventory().setHelmet(dyed(Material.LEATHER_HELMET, color));
                p.getInventory().setChestplate(dyed(Material.LEATHER_CHESTPLATE, color));
                p.getInventory().setLeggings(dyed(Material.LEATHER_LEGGINGS, color));
                p.getInventory().setBoots(dyed(Material.LEATHER_BOOTS, color));

                ItemStack xbow = DuelLootBridge.createArtifact("repeater_crossbow");
                if (xbow == null) {
                    xbow = new ItemStack(Material.CROSSBOW);
                    ItemMeta xm = xbow.getItemMeta();
                    if (xm != null) {
                        xm.addEnchant(Enchantment.QUICK_CHARGE, 3, true);
                        xm.setUnbreakable(true);
                        xbow.setItemMeta(xm);
                    }
                }
                ItemStack sword = new ItemStack(Material.STONE_SWORD);
                ItemMeta sm = sword.getItemMeta();
                if (sm != null) {
                    sm.addEnchant(Enchantment.SHARPNESS, 1, true);
                    sm.setUnbreakable(true);
                    sword.setItemMeta(sm);
                }
                ItemStack pick = new ItemStack(Material.STONE_PICKAXE);
                ItemMeta pm = pick.getItemMeta();
                if (pm != null) {
                    pm.addEnchant(Enchantment.EFFICIENCY, 5, true);
                    pm.setUnbreakable(true);
                    pick.setItemMeta(pm);
                }
                ItemStack wallBrick = DuelLootBridge.createArtifact("wall_brick");
                if (wallBrick != null) {
                    wallBrick.setAmount(5);
                } else {
                    wallBrick = new ItemStack(Material.BRICKS, 64);
                }
                core.layouts().placeItem(p, "duel_crossbow", "crossbow", 0, xbow);
                core.layouts().placeItem(p, "duel_crossbow", "sword", 1, sword);
                core.layouts().placeItem(p, "duel_crossbow", "pickaxe", 2, pick);
                core.layouts().placeItem(p, "duel_crossbow", "gapple", 3, new ItemStack(Material.GOLDEN_APPLE, 3));
                core.layouts().placeItem(p, "duel_crossbow", "pearl", 4, new ItemStack(Material.ENDER_PEARL, 3));
                core.layouts().placeItem(p, "duel_crossbow", "wall_brick", 5, wallBrick);
                core.layouts().placeItem(p, "duel_crossbow", "arrow1", 6, new ItemStack(Material.ARROW, 64));
                core.layouts().placeItem(p, "duel_crossbow", "arrow2", 7, new ItemStack(Material.ARROW, 64));
                core.layouts().placeItem(p, "duel_crossbow", "arrow3", 8, new ItemStack(Material.ARROW, 64));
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

    public String stateLabel() { return state.label; }
    public String modeLabel() { return mode.label(); }
    public String mapLabel() { return arena.currentMap().label; }
    public int fightSeconds() { return fightTicks / 20; }
    public String opponentOf(org.bukkit.OfflinePlayer p) {
        if (p == null) return "-";
        UUID other = p.getUniqueId().equals(fighterA) ? fighterB : (p.getUniqueId().equals(fighterB) ? fighterA : null);
        if (other == null) return "观战中";
        Player op = Bukkit.getPlayer(other);
        return op == null ? "-" : op.getName();
    }

    @Override
    public String probeSummary() {
        return String.format("Duel：状态=%s ｜ 模式=%s ｜ 地图=%s", state.label, mode.label(), arena.currentMap().label);
    }
}
