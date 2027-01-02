package cn.rims.loot;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Egg;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 特色武器运行时机制监听器：
 * - 诸葛连弩 (repeater_crossbow)：32 发弹匣连发，射后自动瞬装下一发，打空后手动上膛自动从背包补满弹匣
 * - 筑墙砖 (wall_brick)：右键消耗 1 个，在面前瞬间筑起 5x3 砖墙掩体
 * - 回见 (got_to_go)：右键高速后撤脱战 + 迅捷 II
 * - C4 (c4)：右键投掷延时引爆 TNT
 * - 救援平台 (rescue_platform)：右键脚下生成临时粘液块防坠平台
 * - 铺路蛋 (paving_egg)：投掷后沿轨迹铺设白色羊毛桥
 * - 放大/缩小蘑菇 (grow_mushroom / shrink_mushroom)：限时改变玩家 SCALE 属性
 */
public final class RimsArtifactListener implements Listener {
    private final RimsLootPlugin plugin;
    private final RimsArtifactRegistry registry;
    private final Map<UUID, Long> gotToGoCd = new ConcurrentHashMap<>();
    private final Map<UUID, Long> repeaterCd = new ConcurrentHashMap<>();

    public RimsArtifactListener(RimsLootPlugin plugin, RimsArtifactRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceDynamicLootBox(BlockPlaceEvent event) {
        String poolId = registry.getLootBoxPoolId(event.getItemInHand());
        if (poolId == null) return;
        Block block = event.getBlockPlaced();
        if (!(block.getState() instanceof ShulkerBox box)) return;

        Player player = event.getPlayer();
        // PUBB 四档动态箱优先挂载原生 1:1 战利品表（pubb:draw/*）
        if (poolId.startsWith("pubb_")) {
            String suffix = poolId.substring("pubb_".length());
            org.bukkit.loot.LootTable nativeTable = Bukkit.getLootTable(new org.bukkit.NamespacedKey("pubb", "draw/" + suffix));
            if (nativeTable != null) {
                box.setLootTable(nativeTable);
                box.update(true, false);
                player.playSound(block.getLocation(), Sound.BLOCK_SHULKER_BOX_OPEN, 0.8f, 1.3f);
                player.sendActionBar(Component.text(
                    "动态物资箱 [" + poolId + "] 已挂载原版 1:1 战利品表（打开瞬间随机生成）！",
                    NamedTextColor.GOLD
                ));
                return;
            }
        }

        int rolls = switch (poolId) {
            case "pubb_rare" -> 14;
            case "pubb_epic" -> 16;
            case "pubb_legendary" -> 18;
            case "pubb_carepackage" -> 12;
            default -> 10;
        };

        Inventory inv = box.getInventory();
        inv.clear();
        List<Integer> slots = new ArrayList<>(inv.getSize());
        for (int i = 0; i < inv.getSize(); i++) slots.add(i);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        Collections.shuffle(slots, rng);

        int filled = 0;
        for (int i = 0; i < rolls && i < slots.size(); i++) {
            String effectivePool = upgradePubbPool(poolId, rng);
            ItemStack rolled = plugin.pools().roll(effectivePool);
            if (rolled != null) {
                inv.setItem(slots.get(i), rolled);
                filled++;
            }
        }

        player.playSound(block.getLocation(), Sound.BLOCK_SHULKER_BOX_OPEN, 0.8f, 1.3f);
        player.sendActionBar(Component.text(
            "动态物资箱 [" + poolId + "] 已实时生成 " + filled + " 件随机战利品！",
            NamedTextColor.GOLD
        ));
    }

    private static String upgradePubbPool(String basePool, ThreadLocalRandom rng) {
        if ("pubb_rare".equals(basePool)) {
            int r = rng.nextInt(100);
            if (r < 90) return "pubb_rare";
            if (r < 99) return "pubb_epic";
            return "pubb_legendary";
        }
        if ("pubb_epic".equals(basePool)) {
            return rng.nextInt(10) < 9 ? "pubb_epic" : "pubb_legendary";
        }
        return basePool;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShootRepeater(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack bow = event.getBow();
        String id = registry.getArtifactId(bow);
        if (!"repeater_crossbow".equals(id)) return;

        int cdTicks = Math.max(2, plugin.getConfig().getInt("repeater-crossbow.cooldown-ticks", 4));
        if (player.hasCooldown(Material.CROSSBOW)) {
            event.setCancelled(true);
            return;
        }

        int maxMag = Math.max(1, plugin.getConfig().getInt("repeater-crossbow.magazine-size", 32));
        int current = bow.getItemMeta().getPersistentDataContainer()
            .getOrDefault(registry.ammoKey(), PersistentDataType.INTEGER, maxMag);

        EquipmentSlot hand = event.getHand();
        int heldSlot = player.getInventory().getHeldItemSlot();

        if (current > 1) {
            // 弹匣尚有余弹：使用客户端同步冷却防止连点错位，不额外消耗背包箭矢，下一 tick 瞬装并同步背包
            event.setConsumeItem(false);
            player.setCooldown(Material.CROSSBOW, cdTicks);
            int finalAmmo = current - 1;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                ItemStack held = hand == EquipmentSlot.OFF_HAND
                    ? player.getInventory().getItemInOffHand()
                    : player.getInventory().getItem(heldSlot);
                if (!"repeater_crossbow".equals(registry.getArtifactId(held))) return;
                if (held.getItemMeta() instanceof CrossbowMeta cm) {
                    cm.setChargedProjectiles(List.of(new ItemStack(Material.ARROW, 1)));
                    cm.getPersistentDataContainer().set(registry.ammoKey(), PersistentDataType.INTEGER, finalAmmo);
                    held.setItemMeta(cm);
                    if (hand == EquipmentSlot.OFF_HAND) {
                        player.getInventory().setItemInOffHand(held);
                    } else {
                        player.getInventory().setItem(heldSlot, held);
                    }
                    player.updateInventory();
                }
            });
            player.sendActionBar(Component.text("诸葛连弩：剩余 " + finalAmmo + " / " + maxMag, NamedTextColor.AQUA));
        } else if (current == 1) {
            // 打出最后一发：置为 0，进入手动拉弦补弹状态
            event.setConsumeItem(false);
            player.setCooldown(Material.CROSSBOW, cdTicks);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                ItemStack held = hand == EquipmentSlot.OFF_HAND
                    ? player.getInventory().getItemInOffHand()
                    : player.getInventory().getItem(heldSlot);
                if (!"repeater_crossbow".equals(registry.getArtifactId(held))) return;
                if (held.getItemMeta() instanceof CrossbowMeta cm) {
                    cm.setChargedProjectiles(List.of());
                    cm.getPersistentDataContainer().set(registry.ammoKey(), PersistentDataType.INTEGER, 0);
                    held.setItemMeta(cm);
                    if (hand == EquipmentSlot.OFF_HAND) {
                        player.getInventory().setItemInOffHand(held);
                    } else {
                        player.getInventory().setItem(heldSlot, held);
                    }
                    player.updateInventory();
                }
            });
            player.sendActionBar(Component.text("诸葛连弩：弹匣已空！请按住右键手动上膛补弹", NamedTextColor.YELLOW));
        } else {
            // current <= 0：玩家手动上膛打出补弹第一发，从背包抽取最多 maxMag-1 支箭补满弹匣
            player.setCooldown(Material.CROSSBOW, cdTicks);
            int pulled = pullArrows(player, maxMag - 1);
            if (pulled > 0) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    ItemStack held = hand == EquipmentSlot.OFF_HAND
                        ? player.getInventory().getItemInOffHand()
                        : player.getInventory().getItem(heldSlot);
                    if (!"repeater_crossbow".equals(registry.getArtifactId(held))) return;
                    if (held.getItemMeta() instanceof CrossbowMeta cm) {
                        cm.setChargedProjectiles(List.of(new ItemStack(Material.ARROW, 1)));
                        cm.getPersistentDataContainer().set(registry.ammoKey(), PersistentDataType.INTEGER, pulled);
                        held.setItemMeta(cm);
                        if (hand == EquipmentSlot.OFF_HAND) {
                            player.getInventory().setItemInOffHand(held);
                        } else {
                            player.getInventory().setItem(heldSlot, held);
                        }
                        player.updateInventory();
                    }
                });
                player.sendActionBar(Component.text("诸葛连弩：已自动补满 " + pulled + " / " + maxMag + " 发！", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.ITEM_CROSSBOW_LOADING_END, 1.0f, 1.3f);
            } else {
                player.sendActionBar(Component.text("诸葛连弩：背包已无多余箭矢！", NamedTextColor.RED));
            }
        }
    }

    @EventHandler
    public void onRightClickArtifact(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        String id = registry.getArtifactId(item);
        if (id == null) return;

        Player player = event.getPlayer();
        switch (id) {
            case "wall_brick" -> {
                event.setCancelled(true);
                consumeOne(item);
                spawnWall(player);
            }
            case "got_to_go" -> {
                event.setCancelled(true);
                int cdSec = Math.max(1, plugin.getConfig().getInt("got-to-go.cooldown-seconds", 8));
                long now = System.currentTimeMillis();
                long last = gotToGoCd.getOrDefault(player.getUniqueId(), 0L);
                if (now - last < cdSec * 1000L) {
                    long left = (cdSec * 1000L - (now - last) + 999L) / 1000L;
                    player.sendActionBar(Component.text("回见！冷却中（剩余 " + left + "s）", NamedTextColor.YELLOW));
                    return;
                }
                gotToGoCd.put(player.getUniqueId(), now);
                double power = plugin.getConfig().getDouble("got-to-go.dash-power", 1.6);
                Vector dir = player.getLocation().getDirection().normalize().multiply(-power);
                dir.setY(Math.max(0.45, Math.min(0.85, dir.getY() + 0.45)));
                player.setVelocity(dir);
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 1, false, false));
                player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 20, 0.4, 0.4, 0.4, 0.05);
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.3f);
            }
            case "c4" -> {
                event.setCancelled(true);
                consumeOne(item);
                Location eye = player.getEyeLocation();
                TNTPrimed tnt = (TNTPrimed) player.getWorld().spawnEntity(eye, EntityType.TNT);
                tnt.setFuseTicks(Math.max(10, plugin.getConfig().getInt("c4.fuse-ticks", 40)));
                tnt.setVelocity(eye.getDirection().normalize().multiply(0.95));
                tnt.setSource(player);
                player.playSound(player.getLocation(), Sound.ENTITY_TNT_PRIMED, 1.0f, 1.2f);
            }
            case "rescue_platform" -> {
                event.setCancelled(true);
                consumeOne(item);
                spawnRescuePlatform(player);
            }
            case "paving_egg" -> {
                event.setCancelled(true);
                consumeOne(item);
                launchPavingEgg(player);
            }
            case "grow_mushroom" -> {
                event.setCancelled(true);
                consumeOne(item);
                applyTempScale(player, 1.5, 30);
            }
            case "shrink_mushroom" -> {
                event.setCancelled(true);
                consumeOne(item);
                applyTempScale(player, 0.5, 30);
            }
            default -> {}
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        gotToGoCd.remove(event.getPlayer().getUniqueId());
        repeaterCd.remove(event.getPlayer().getUniqueId());
        AttributeInstance scale = event.getPlayer().getAttribute(Attribute.SCALE);
        if (scale != null && Math.abs(scale.getBaseValue() - 1.0) > 0.01) {
            scale.setBaseValue(1.0);
        }
    }

    private void spawnWall(Player player) {
        int width = Math.max(1, plugin.getConfig().getInt("wall-brick.width", 5));
        int height = Math.max(1, plugin.getConfig().getInt("wall-brick.height", 4));
        int dist = Math.max(2, plugin.getConfig().getInt("wall-brick.distance", 2));
        String matName = plugin.getConfig().getString("wall-brick.material", "END_STONE").toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(matName);
        if (mat == null || !mat.isBlock()) mat = Material.END_STONE;

        Location loc = player.getLocation();
        Vector fwd = loc.getDirection().setY(0);
        if (fwd.lengthSquared() < 1e-4) fwd = new Vector(0, 0, 1);
        fwd.normalize();
        Vector right = new Vector(-fwd.getZ(), 0, fwd.getX()).normalize();

        Location base = loc.clone().add(fwd.multiply(dist));
        World w = loc.getWorld();
        int halfW = width / 2;
        int placed = 0;
        for (int dw = -halfW; dw <= halfW; dw++) {
            for (int dy = 0; dy < height; dy++) {
                Location pos = base.clone().add(right.clone().multiply(dw)).add(0, dy, 0);
                Block b = w.getBlockAt(pos);
                if (b.isPassable() || b.getType() == Material.AIR) {
                    b.setType(mat, false);
                    placed++;
                }
            }
        }
        w.playSound(base, Sound.BLOCK_STONE_PLACE, 1.2f, 0.9f);
        if (placed > 0) {
            player.sendActionBar(Component.text("筑墙砖：已筑起掩体墙（" + placed + " 格）", NamedTextColor.LIGHT_PURPLE));
        }
    }

    private void spawnRescuePlatform(Player player) {
        int r = Math.clamp(plugin.getConfig().getInt("rescue-platform.radius", 2), 1, 4);
        int durSec = Math.max(2, plugin.getConfig().getInt("rescue-platform.duration-seconds", 10));
        String matName = plugin.getConfig().getString("rescue-platform.material", "SLIME_BLOCK").toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(matName);
        if (mat == null || !mat.isBlock()) mat = Material.SLIME_BLOCK;

        Location center = player.getLocation().clone().add(0, -1, 0);
        World w = center.getWorld();
        List<Block> placed = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                Block b = w.getBlockAt(center.getBlockX() + dx, center.getBlockY(), center.getBlockZ() + dz);
                if (b.getType() == Material.AIR || b.isPassable()) {
                    b.setType(mat, false);
                    placed.add(b);
                }
            }
        }
        // 原版双层粘液平台：下层 3x3
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block b = w.getBlockAt(center.getBlockX() + dx, center.getBlockY() - 1, center.getBlockZ() + dz);
                if (b.getType() == Material.AIR || b.isPassable()) {
                    b.setType(mat, false);
                    placed.add(b);
                }
            }
        }
        player.setFallDistance(0f);
        w.playSound(center, Sound.BLOCK_SLIME_BLOCK_PLACE, 1.2f, 1.0f);
        Material placedMat = mat;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Block b : placed) {
                if (b.getType() == placedMat) {
                    b.setType(Material.AIR, false);
                }
            }
        }, durSec * 20L);
    }

    private void launchPavingEgg(Player player) {
        Egg egg = player.launchProjectile(Egg.class);
        egg.setVelocity(player.getEyeLocation().getDirection().normalize().multiply(1.35));
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                ticks++;
                if (egg.isDead() || !egg.isValid() || ticks > 35) {
                    cancel();
                    return;
                }
                if (ticks < 2) return;
                Location loc = egg.getLocation().clone().add(0, -1.5, 0);
                Block b = loc.getBlock();
                if (b.getType() == Material.AIR) {
                    b.setType(Material.BRICKS, false);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void applyTempScale(Player player, double targetScale, int seconds) {
        AttributeInstance attr = player.getAttribute(Attribute.SCALE);
        if (attr == null) return;
        attr.setBaseValue(targetScale);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_BURP, 1.0f, targetScale > 1.0 ? 0.7f : 1.5f);
        player.sendActionBar(Component.text("体型已变为 " + targetScale + "x（持续 " + seconds + " 秒）", NamedTextColor.LIGHT_PURPLE));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                AttributeInstance cur = player.getAttribute(Attribute.SCALE);
                if (cur != null) cur.setBaseValue(1.0);
            }
        }, seconds * 20L);
    }

    private static int pullArrows(Player player, int maxTake) {
        int taken = 0;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && taken < maxTake; i++) {
            ItemStack st = contents[i];
            if (st == null) continue;
            if (st.getType() == Material.ARROW || st.getType() == Material.TIPPED_ARROW || st.getType() == Material.SPECTRAL_ARROW) {
                int take = Math.min(maxTake - taken, st.getAmount());
                st.setAmount(st.getAmount() - take);
                if (st.getAmount() <= 0) contents[i] = null;
                taken += take;
            }
        }
        player.getInventory().setStorageContents(contents);
        return taken;
    }

    private static void consumeOne(ItemStack item) {
        if (item != null && item.getAmount() > 0) {
            item.setAmount(item.getAmount() - 1);
        }
    }
}
