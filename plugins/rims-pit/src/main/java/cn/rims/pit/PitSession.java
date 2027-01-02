package cn.rims.pit;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.config.KitStorage;
import cn.rims.core.dim.ArenaWorldType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 天坑独立玩法会话管理器（随时直入，不占 rims:plan / rims:signup）。
 */
public final class PitSession implements Listener {
    private final PitPlugin plugin;
    private final RimsCorePlugin core;
    private final PitProfileStore profiles;
    private final ClassicPitArena arena = new ClassicPitArena();

    private boolean running = false;
    private boolean built = false;
    private int uptimeTicks = 0;
    private final Set<UUID> activePlayers = new HashSet<>();
    private final Map<UUID, Integer> currentStreak = new HashMap<>();

    public PitSession(PitPlugin plugin, RimsCorePlugin core, PitProfileStore profiles) {
        this.plugin = plugin;
        this.core = core;
        this.profiles = profiles;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isInPit(UUID uuid) {
        return activePlayers.contains(uuid);
    }

    public World arenaWorld() {
        return core.dimensions().ensureArenaWorld(ClassicPitArena.WORLD_NAME, ArenaWorldType.VOID);
    }

    public void join(Player player) {
        if (activePlayers.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("[天坑] 你已在本场对局中。", NamedTextColor.YELLOW));
            return;
        }
        String lobbyWorld = core.getConfig().getString("lobby.world", "world");
        if (!player.getWorld().getName().equals(lobbyWorld)) {
            player.sendMessage(Component.text("[天坑] 请先返回主世界后再进入天坑。", NamedTextColor.RED));
            return;
        }

        World world = arenaWorld();
        if (!running) {
            if (!built) {
                arena.build(world);
                built = true;
            }
            running = true;
            uptimeTicks = 0;
        }

        activePlayers.add(player.getUniqueId());
        currentStreak.put(player.getUniqueId(), 0);
        enterPlayer(player, world);
    }

    public void leave(Player player) {
        if (!activePlayers.remove(player.getUniqueId())) {
            player.sendMessage(Component.text("[天坑] 你当前未参加天坑对局。", NamedTextColor.YELLOW));
            return;
        }
        currentStreak.remove(player.getUniqueId());
        exitPlayer(player);
        Bukkit.broadcast(Component.text("[天坑] " + player.getName() + " 离开了天坑。", NamedTextColor.GRAY));
        checkEmpty();
    }

    /**
     * 供 rims-core TransferService 调用：当玩家从天坑转场到其他报名玩法时静默退坑。
     */
    public void leaveIfPresent(Player player) {
        if (!activePlayers.remove(player.getUniqueId())) {
            return;
        }
        currentStreak.remove(player.getUniqueId());
        exitPlayer(player);
        checkEmpty();
    }

    public void stop(boolean silent) {
        if (!running && activePlayers.isEmpty()) {
            return;
        }
        running = false;
        for (UUID id : new HashSet<>(activePlayers)) {
            core.cleanup().returnToLobbyOrDefer(id, true);
        }
        activePlayers.clear();
        currentStreak.clear();
        core.dimensions().evacuateWorld(ClassicPitArena.WORLD_NAME);
        profiles.save();
        if (!silent) {
            Bukkit.broadcast(Component.text("[天坑] 本场对局已结束。", NamedTextColor.YELLOW));
        }
    }

    public void tick() {
        if (!running) return;
        uptimeTicks++;

        // 每 10 tick (0.5s) 刷新行动栏 + 越界拉回
        if (uptimeTicks % 10 == 0) {
            World world = arenaWorld();
            for (UUID id : new HashSet<>(activePlayers)) {
                Player p = Bukkit.getPlayer(id);
                if (p == null) continue;
                if (p.getWorld().equals(world) && p.getLocation().getY() < ClassicPitArena.FLOOR_Y - 2) {
                    p.teleport(arena.randomSpawn(world));
                }
                sendHud(p);
            }
        }

        // 每 100 tick (5s) 空场兜底检查
        if (uptimeTicks % 100 == 0) {
            checkEmpty();
        }
    }

    public void openShop(Player player) {
        if (!activePlayers.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("[天坑] 只有正在参与天坑的玩家才能打开商店。", NamedTextColor.RED));
            return;
        }
        PitProfileStore.Profile prof = profiles.get(player.getUniqueId());
        int pGapple = plugin.getConfig().getInt("prices.gapple", 60);
        int pPearl = plugin.getConfig().getInt("prices.pearl", 30);
        int pSteak = plugin.getConfig().getInt("prices.steak", 12);
        int pArrows = plugin.getConfig().getInt("prices.arrows", 10);

        player.sendMessage(Component.text("━━━ 天坑补给商店（金币：" + prof.gold + "G）━━━", NamedTextColor.GOLD));
        player.sendMessage(shopButton("金苹果 x1", pGapple, "gapple")
            .append(Component.text("  "))
            .append(shopButton("末影珍珠 x1", pPearl, "pearl"))
            .append(Component.text("  "))
            .append(shopButton("牛排 x4", pSteak, "steak"))
            .append(Component.text("  "))
            .append(shopButton("箭 x16", pArrows, "arrows")));
    }

    public void buyItem(Player player, String itemKey) {
        if (!activePlayers.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("[天坑] 你不在天坑对局中。", NamedTextColor.RED));
            return;
        }
        PitProfileStore.Profile prof = profiles.get(player.getUniqueId());
        int price;
        ItemStack stack;
        switch (itemKey) {
            case "gapple" -> {
                price = plugin.getConfig().getInt("prices.gapple", 60);
                stack = new ItemStack(Material.GOLDEN_APPLE, 1);
            }
            case "pearl" -> {
                price = plugin.getConfig().getInt("prices.pearl", 30);
                stack = new ItemStack(Material.ENDER_PEARL, 1);
            }
            case "steak" -> {
                price = plugin.getConfig().getInt("prices.steak", 12);
                stack = new ItemStack(Material.COOKED_BEEF, 4);
            }
            case "arrows" -> {
                price = plugin.getConfig().getInt("prices.arrows", 10);
                stack = new ItemStack(Material.ARROW, 16);
            }
            default -> {
                return;
            }
        }
        if (prof.gold < price) {
            player.sendMessage(Component.text("[天坑] 金币不足（需要 " + price + "G，当前 " + prof.gold + "G）。", NamedTextColor.RED));
            return;
        }
        prof.gold -= price;
        var leftover = player.getInventory().addItem(stack);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
        player.sendMessage(Component.text("[天坑] 购买成功！花费 " + price + "G，剩余 " + prof.gold + "G。", NamedTextColor.GREEN));
    }

    public void prestige(Player player) {
        if (!activePlayers.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("[天坑] 请进入天坑后再执行转生。", NamedTextColor.RED));
            return;
        }
        PitProfileStore.Profile prof = profiles.get(player.getUniqueId());
        int maxLevel = plugin.getConfig().getInt("max-level", 10);
        int prestigeMax = plugin.getConfig().getInt("prestige-max", 10);
        if (prof.level < maxLevel) {
            player.sendMessage(Component.text("[天坑] 需达到满级 Lv." + maxLevel + " 才能转生（当前 Lv." + prof.level + "）。", NamedTextColor.RED));
            return;
        }
        if (prof.prestige >= prestigeMax) {
            player.sendMessage(Component.text("[天坑] 你已达到最高转生次数（" + prestigeMax + " 次）。", NamedTextColor.YELLOW));
            return;
        }
        prof.prestige++;
        prof.level = 1;
        prof.xp = 0;
        applyEffects(player, prof);
        profiles.save();
        Bukkit.broadcast(Component.text("[天坑] 恭喜 " + player.getName() + " 完成第 " + prof.prestige + " 次转生！", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        if (!activePlayers.contains(victim.getUniqueId())) return;

        event.getDrops().clear();
        event.setDroppedExp(0);

        PitProfileStore.Profile vProf = profiles.get(victim.getUniqueId());
        vProf.deaths++;
        currentStreak.put(victim.getUniqueId(), 0);

        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim) && activePlayers.contains(killer.getUniqueId())) {
            PitProfileStore.Profile kProf = profiles.get(killer.getUniqueId());
            int streak = currentStreak.merge(killer.getUniqueId(), 1, Integer::sum);
            kProf.kills++;
            if (streak > kProf.bestStreak) {
                kProf.bestStreak = streak;
            }
            double mult = Math.max(0.1, plugin.getConfig().getDouble("prestige.gold-multiplier", 1.0));
            int goldGain = (int) Math.round((plugin.getConfig().getInt("kill-gold", 15) + streak) * (1.0 + kProf.prestige * (mult - 1.0)));
            int xpGain = plugin.getConfig().getInt("kill-xp", 10) + streak;
            kProf.gold += goldGain;

            int maxLevel = plugin.getConfig().getInt("max-level", 10);
            int xpPerLevel = plugin.getConfig().getInt("xp-per-level", 100);
            int levelReward = plugin.getConfig().getInt("level-reward", 50);
            if (kProf.level < maxLevel) {
                kProf.xp += xpGain;
                while (kProf.level < maxLevel && kProf.xp >= kProf.level * xpPerLevel) {
                    kProf.xp -= kProf.level * xpPerLevel;
                    kProf.level++;
                    kProf.gold += levelReward;
                    killer.sendMessage(Component.text("[天坑] 升级！当前 Lv." + kProf.level + "（奖励 +" + levelReward + "G）", NamedTextColor.GOLD));
                }
            }
            int gappleAmt = Math.max(0, plugin.getConfig().getInt("kill-rewards.gapple-amount", 1));
            if (gappleAmt > 0) {
                var leftover = killer.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, gappleAmt));
                for (ItemStack drop : leftover.values()) {
                    killer.getWorld().dropItemNaturally(killer.getLocation(), drop);
                }
            }
            int spdSec = Math.max(0, plugin.getConfig().getInt("kill-rewards.speed-seconds", 5));
            int spdLvl = Math.max(1, plugin.getConfig().getInt("kill-rewards.speed-level", 2));
            if (spdSec > 0) {
                killer.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, spdSec * 20, spdLvl - 1, false, false));
            }
            killer.sendMessage(Component.text("[天坑] 击杀 " + victim.getName() + "：+" + goldGain + "G  +" + xpGain + "XP  金苹果 ×1（" + streak + " 连杀）", NamedTextColor.GREEN));
            if (streak == 3 || streak == 5 || streak == 10) {
                Bukkit.broadcast(Component.text("[天坑] " + killer.getName() + " 已达成 " + streak + " 连杀！", NamedTextColor.GOLD, TextDecoration.BOLD));
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!activePlayers.contains(player.getUniqueId())) return;
        World world = arenaWorld();
        Location spawn = arena.randomSpawn(world);
        event.setRespawnLocation(spawn);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && activePlayers.contains(player.getUniqueId())) {
                giveLoadout(player);
                applyEffects(player, profiles.get(player.getUniqueId()));
            }
        }, 1L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (activePlayers.remove(id)) {
            currentStreak.remove(id);
            core.cleanup().markPendingReset(id);
            profiles.save();
            checkEmpty();
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        if (activePlayers.contains(p.getUniqueId())
            && !p.getWorld().getName().equals(ClassicPitArena.WORLD_NAME)) {
            activePlayers.remove(p.getUniqueId());
            currentStreak.remove(p.getUniqueId());
            checkEmpty();
        }
    }

    private void enterPlayer(Player player, World world) {
        core.cleanup().resetToCleanState(player, GameMode.ADVENTURE, true);
        Location spawn = arena.randomSpawn(world);
        player.teleport(spawn);
        player.setRespawnLocation(spawn, true);
        giveLoadout(player);
        applyEffects(player, profiles.get(player.getUniqueId()));

        Component leaveBtn = Component.text("[一键退出]", NamedTextColor.RED, TextDecoration.BOLD)
            .clickEvent(ClickEvent.runCommand("/pit leave"));
        Component shopBtn = Component.text("[打开商店]", NamedTextColor.GOLD, TextDecoration.BOLD)
            .clickEvent(ClickEvent.runCommand("/pit shop"));
        player.sendMessage(Component.text("[天坑] 欢迎进入天坑！ ", NamedTextColor.AQUA)
            .append(shopBtn).append(Component.space()).append(leaveBtn));
    }

    private void exitPlayer(Player player) {
        core.cleanup().resetToCleanState(player, GameMode.ADVENTURE, true);
        core.dimensions().sendToLobby(player);
    }

    private void checkEmpty() {
        if (!running) return;
        World world = Bukkit.getWorld(ClassicPitArena.WORLD_NAME);
        if (world == null) {
            stop(true);
            return;
        }
        long onlineInPit = activePlayers.stream()
            .map(Bukkit::getPlayer)
            .filter(p -> p != null && p.isOnline() && p.getWorld().equals(world))
            .count();
        if (onlineInPit == 0) {
            stop(true);
        }
    }

    private void sendHud(Player player) {
        PitProfileStore.Profile p = profiles.get(player.getUniqueId());
        int streak = currentStreak.getOrDefault(player.getUniqueId(), 0);
        int need = p.level * plugin.getConfig().getInt("xp-per-level", 100);
        player.sendActionBar(Component.text(
            String.format("Lv.%d (%d/%d XP) ｜ %dG ｜ 击杀 %d ｜ 连杀 %d ｜ 死亡 %d ｜ 转生 %d",
                p.level, p.xp, need, p.gold, p.kills, streak, p.deaths, p.prestige),
            NamedTextColor.GOLD
        ));
    }

    private void giveLoadout(Player player) {
        if (KitStorage.applyToPlayer(plugin.getConfig(), "kit", player)) {
            return;
        }
        player.getInventory().clear();
        player.getInventory().addItem(
            unbreakableItem(Material.IRON_SWORD, Map.of(Enchantment.SHARPNESS, 1, Enchantment.UNBREAKING, 2)),
            unbreakableItem(Material.IRON_AXE, Map.of(Enchantment.SHARPNESS, 1, Enchantment.UNBREAKING, 2)),
            unbreakableItem(Material.BOW, Map.of(Enchantment.POWER, 1, Enchantment.UNBREAKING, 2)),
            new ItemStack(Material.ARROW, 32)
        );
        player.getInventory().setItemInOffHand(unbreakableItem(Material.SHIELD, Map.of()));
        player.getInventory().setHelmet(unbreakableItem(Material.IRON_HELMET, Map.of(Enchantment.PROTECTION, 1, Enchantment.UNBREAKING, 2)));
        player.getInventory().setChestplate(unbreakableItem(Material.IRON_CHESTPLATE, Map.of(Enchantment.PROTECTION, 1, Enchantment.UNBREAKING, 2)));
        player.getInventory().setLeggings(unbreakableItem(Material.IRON_LEGGINGS, Map.of(Enchantment.PROTECTION, 1, Enchantment.UNBREAKING, 2)));
        player.getInventory().setBoots(unbreakableItem(Material.IRON_BOOTS, Map.of(Enchantment.PROTECTION, 1, Enchantment.UNBREAKING, 2)));
    }

    private static ItemStack unbreakableItem(Material mat, Map<Enchantment, Integer> enchants) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setUnbreakable(true);
            for (var e : enchants.entrySet()) {
                meta.addEnchant(e.getKey(), e.getValue(), true);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void applyEffects(Player player, PitProfileStore.Profile prof) {
        player.removePotionEffect(PotionEffectType.HEALTH_BOOST);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, PotionEffect.INFINITE_DURATION, 2, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, PotionEffect.INFINITE_DURATION, 0, false, false));
        int tier = 0;
        if (prof.prestige >= 10) tier = 3;
        else if (prof.prestige >= 5) tier = 2;
        else if (prof.prestige >= 1) tier = 1;
        if (tier > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HEALTH_BOOST, PotionEffect.INFINITE_DURATION, tier - 1, false, false));
        }
    }

    private static Component shopButton(String label, int price, String key) {
        return Component.text("[" + label + " · " + price + "G]", NamedTextColor.AQUA)
            .clickEvent(ClickEvent.runCommand("/pit buy " + key));
    }

    public String statusSummary() {
        return String.format("天坑：%s ｜ 在场人数=%d ｜ 已运行=%ds",
            running ? "运行中" : "空闲", activePlayers.size(), uptimeTicks / 20);
    }
}
