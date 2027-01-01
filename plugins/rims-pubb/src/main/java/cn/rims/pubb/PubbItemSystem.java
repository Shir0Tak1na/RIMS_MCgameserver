package cn.rims.pubb;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * PUBB 扩展物品与异色食物系统：
 * - 63 种异色食物（21 种基础食物 × 迅食 / 丰食 / 奇食）
 * - 7 种火箭筒（铁拳 / 火焰 / 冰霜 / 引力 / 震荡 / 烟雾 / 集束）
 * - 4 种投掷式陷阱（地雷 / 冰冻 / 毒雾 / 弹射）
 * - 6 种背包干扰工具（麒麟弓 / 侵蚀 / 整理大师 / 腐化 / EMT / 锁链）
 * - 追踪罗盘（指向最近存活敌人）
 */
public final class PubbItemSystem implements Listener {
    public enum FoodVariant {
        SWIFT("迅食", NamedTextColor.AQUA),
        HEARTY("丰食", NamedTextColor.GOLD),
        CURIOUS("奇食", NamedTextColor.LIGHT_PURPLE);

        public final String label;
        public final NamedTextColor color;

        FoodVariant(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum RocketType {
        PANZER("铁拳火箭筒", NamedTextColor.RED),
        FLAME("火焰火箭筒", NamedTextColor.GOLD),
        FROST("冰霜火箭筒", NamedTextColor.AQUA),
        GRAVITY("引力火箭筒", NamedTextColor.DARK_PURPLE),
        SHOCK("震荡火箭筒", NamedTextColor.YELLOW),
        SMOKE("烟雾火箭筒", NamedTextColor.GRAY),
        CLUSTER("集束火箭筒", NamedTextColor.DARK_RED);

        public final String label;
        public final NamedTextColor color;

        RocketType(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum TrapType {
        MINE("高爆地雷", NamedTextColor.RED),
        FREEZE("冰冻陷阱", NamedTextColor.AQUA),
        POISON("毒雾陷阱", NamedTextColor.DARK_GREEN),
        LAUNCH("弹射陷阱", NamedTextColor.YELLOW);

        public final String label;
        public final NamedTextColor color;

        TrapType(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum InterfereType {
        QILIN("麒麟弓（夺取装备）", NamedTextColor.GOLD),
        ERODE("侵蚀装置（随机破坏物品）", NamedTextColor.DARK_RED),
        SORTER("整理大师（打乱背包）", NamedTextColor.AQUA),
        CORRUPT("腐化核心（塞入垃圾）", NamedTextColor.DARK_PURPLE),
        EMT("EMT 干扰器（全栏静音锁定）", NamedTextColor.BLUE),
        CHAIN("锁链发射器（强制丢弃手持）", NamedTextColor.GRAY);

        public final String label;
        public final NamedTextColor color;

        InterfereType(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public static final List<Material> BASE_FOODS = List.of(
        Material.APPLE, Material.BREAD, Material.COOKED_BEEF, Material.COOKED_PORKCHOP, Material.COOKED_CHICKEN,
        Material.COOKED_MUTTON, Material.COOKED_RABBIT, Material.COOKED_COD, Material.COOKED_SALMON,
        Material.BAKED_POTATO, Material.CARROT, Material.GOLDEN_CARROT, Material.MELON_SLICE,
        Material.SWEET_BERRIES, Material.GLOW_BERRIES, Material.COOKIE, Material.PUMPKIN_PIE,
        Material.BEETROOT, Material.DRIED_KELP, Material.HONEY_BOTTLE, Material.CHORUS_FRUIT,
        Material.ENCHANTED_GOLDEN_APPLE, Material.BEEF, Material.PORKCHOP, Material.CHICKEN,
        Material.MUTTON, Material.RABBIT, Material.COD, Material.SALMON
    );

    private record DeployedTrap(Location loc, UUID owner, TrapType type, long armedAtMillis) {}

    private final PubbPlugin plugin;
    private final NamespacedKey itemKindKey;
    private final NamespacedKey itemSubtypeKey;
    private final List<DeployedTrap> traps = new ArrayList<>();
    private final Map<UUID, TrapType> flyingTrapBalls = new ConcurrentHashMap<>();
    private final Map<UUID, RocketType> flyingRockets = new ConcurrentHashMap<>();
    private Predicate<Player> activeParticipantGuard = p -> false;
    private BooleanSupplier matchActiveGuard = () -> false;
    private int trackerTickCounter = 0;

    public PubbItemSystem(PubbPlugin plugin) {
        this.plugin = plugin;
        this.itemKindKey = new NamespacedKey(plugin, "pubb_kind");
        this.itemSubtypeKey = new NamespacedKey(plugin, "pubb_sub");
    }

    public void bindGuards(BooleanSupplier matchActiveGuard, Predicate<Player> activeParticipantGuard) {
        this.matchActiveGuard = matchActiveGuard;
        this.activeParticipantGuard = activeParticipantGuard;
    }

    private boolean isAllowedPlayer(Player p) {
        return p != null && matchActiveGuard.getAsBoolean()
            && p.getWorld().getName().equals(PubbMapGenerator.WORLD_NAME)
            && activeParticipantGuard.test(p);
    }

    public void clearAllTraps() {
        traps.clear();
        flyingTrapBalls.clear();
        flyingRockets.clear();
    }

    public ItemStack createTintedFood(Material baseFood, FoodVariant variant) {
        ItemStack stack = new ItemStack(baseFood, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(variant.label + " · " + baseFood.name().toLowerCase(), variant.color, TextDecoration.BOLD));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "food");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, variant.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createRocket(RocketType type) {
        ItemStack stack = new ItemStack(Material.CROSSBOW, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD));
            meta.lore(List.of(Component.text("右键发射自定义弹头（一次性/高威）", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "rocket");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createTrap(TrapType type) {
        ItemStack stack = new ItemStack(Material.SNOWBALL, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD));
            meta.lore(List.of(Component.text("投掷部署陷阱，敌人踩中触发", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "trap");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createInterfere(InterfereType type) {
        ItemStack stack = new ItemStack(Material.BLAZE_ROD, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD));
            meta.lore(List.of(Component.text("攻击敌人触发背包干扰效果（消耗 1 次）", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "interfere");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createTracker() {
        ItemStack stack = new ItemStack(Material.COMPASS, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("敌人追踪指针", NamedTextColor.AQUA, TextDecoration.BOLD));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "tracker");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public String resolveCustomWeaponName(Player attacker, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (kind == null) return null;
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return kind;
        return switch (kind) {
            case "rocket" -> RocketType.valueOf(sub).label;
            case "trap" -> TrapType.valueOf(sub).label;
            case "interfere" -> InterfereType.valueOf(sub).label;
            default -> null;
        };
    }

    public void tick(List<Player> alivePlayers) {
        // 1. 陷阱触发检测
        long now = System.currentTimeMillis();
        Iterator<DeployedTrap> it = traps.iterator();
        while (it.hasNext()) {
            DeployedTrap trap = it.next();
            if (now < trap.armedAtMillis()) continue;
            trap.loc().getWorld().spawnParticle(Particle.SMOKE, trap.loc().clone().add(0, 0.2, 0), 1, 0.1, 0.1, 0.1, 0.0);
            for (Player p : alivePlayers) {
                if (p.getUniqueId().equals(trap.owner())) continue;
                if (p.getWorld().equals(trap.loc().getWorld()) && p.getLocation().distanceSquared(trap.loc()) <= 3.2) {
                    triggerTrap(trap, p);
                    it.remove();
                    break;
                }
            }
        }

        // 2. 追踪指针更新（每 10 tick 刷新一次，避免覆盖 RIMSTrace ActionBar）
        trackerTickCounter++;
        if (trackerTickCounter % 10 != 0) return;
        for (Player p : alivePlayers) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (!hand.hasItemMeta()) continue;
            if (!"tracker".equals(hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) continue;
            Player nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Player other : alivePlayers) {
                if (other.equals(p) || !other.getWorld().equals(p.getWorld())) continue;
                double d2 = other.getLocation().distanceSquared(p.getLocation());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    nearest = other;
                }
            }
            if (nearest != null) {
                p.setCompassTarget(nearest.getLocation());
                p.sendActionBar(Component.text(
                    String.format("追踪目标：%s（距离 %.1f 格）", nearest.getName(), Math.sqrt(bestDistSq)),
                    NamedTextColor.AQUA
                ));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"food".equals(kind)) return;
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;
        FoodVariant variant;
        try {
            variant = FoodVariant.valueOf(sub);
        } catch (IllegalArgumentException ex) {
            return;
        }
        switch (variant) {
            case SWIFT -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1, false, false));
            case HEARTY -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120, 1, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 400, 0, false, false));
            }
            case CURIOUS -> {
                PotionEffectType[] pool = {PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST, PotionEffectType.RESISTANCE, PotionEffectType.INVISIBILITY};
                PotionEffectType chosen = pool[ThreadLocalRandom.current().nextInt(pool.length)];
                p.addPotionEffect(new PotionEffect(chosen, 200, 0, false, false));
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (kind == null || sub == null) return;

        if ("rocket".equals(kind)) {
            event.setCancelled(true);
            RocketType type;
            try { type = RocketType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
            Fireball fb = p.launchProjectile(Fireball.class, p.getLocation().getDirection().multiply(1.8));
            fb.setYield(0.0f);
            flyingRockets.put(fb.getUniqueId(), type);
            p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f);
            item.setAmount(item.getAmount() - 1);
        } else if ("trap".equals(kind)) {
            event.setCancelled(true);
            TrapType type;
            try { type = TrapType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
            Snowball sb = p.launchProjectile(Snowball.class);
            flyingTrapBalls.put(sb.getUniqueId(), type);
            item.setAmount(item.getAmount() - 1);
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        UUID id = event.getEntity().getUniqueId();
        RocketType rType = flyingRockets.remove(id);
        if (rType != null) {
            if (!matchActiveGuard.getAsBoolean() || !event.getEntity().getWorld().getName().equals(PubbMapGenerator.WORLD_NAME)) {
                return;
            }
            Location hit = event.getEntity().getLocation();
            World w = hit.getWorld();
            switch (rType) {
                case PANZER -> w.createExplosion(hit, 3.5f, false, true);
                case FLAME -> w.createExplosion(hit, 2.5f, true, false);
                case FROST -> {
                    w.spawnParticle(Particle.SNOWFLAKE, hit, 40, 2.5, 1.0, 2.5, 0.05);
                    for (Player p : hit.getNearbyPlayers(4.5)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3));
                        p.damage(4.0);
                    }
                }
                case GRAVITY -> {
                    w.spawnParticle(Particle.PORTAL, hit, 40, 2.0, 2.0, 2.0, 0.2);
                    for (Player p : hit.getNearbyPlayers(6.0)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        Vector delta = hit.toVector().subtract(p.getLocation().toVector());
                        if (delta.lengthSquared() < 1e-6) continue;
                        p.setVelocity(delta.normalize().multiply(1.1));
                    }
                }
                case SHOCK -> {
                    w.spawnParticle(Particle.EXPLOSION, hit, 3);
                    for (Player p : hit.getNearbyPlayers(5.0)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        Vector delta = p.getLocation().toVector().subtract(hit.toVector());
                        Vector dir = delta.lengthSquared() < 1e-6 ? new Vector(0, 1, 0) : delta.normalize();
                        p.setVelocity(dir.multiply(1.5).setY(0.8));
                    }
                }
                case SMOKE -> w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, hit, 80, 3.0, 2.0, 3.0, 0.02);
                case CLUSTER -> {
                    w.createExplosion(hit, 2.0f, false, false);
                    for (int i = 0; i < 4; i++) {
                        Location subLoc = hit.clone().add(ThreadLocalRandom.current().nextDouble(-3, 3), 0.5, ThreadLocalRandom.current().nextDouble(-3, 3));
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            if (matchActiveGuard.getAsBoolean()) {
                                w.createExplosion(subLoc, 1.8f, false, false);
                            }
                        }, 10L);
                    }
                }
            }
            return;
        }

        TrapType tType = flyingTrapBalls.remove(id);
        if (tType != null && event.getEntity().getShooter() instanceof Player owner && isAllowedPlayer(owner)) {
            Location deploy = event.getEntity().getLocation();
            traps.add(new DeployedTrap(deploy, owner.getUniqueId(), tType, System.currentTimeMillis() + 1500L));
            owner.sendMessage(Component.text("[PUBB] 已部署 " + tType.label + "（1.5 秒后激活）。", tType.color));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInterfereHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || !(event.getEntity() instanceof Player victim)) return;
        if (!isAllowedPlayer(attacker) || !isAllowedPlayer(victim)) return;
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (!hand.hasItemMeta()) return;
        String kind = hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"interfere".equals(kind)) return;
        String sub = hand.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;

        InterfereType type;
        try { type = InterfereType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
        if (applyInterfere(type, attacker, victim)) {
            hand.setAmount(hand.getAmount() - 1);
        }
    }

    private void triggerTrap(DeployedTrap trap, Player victim) {
        World w = trap.loc().getWorld();
        victim.sendMessage(Component.text("[陷阱] 你触发了 " + trap.type().label + "！", trap.type().color, TextDecoration.BOLD));
        switch (trap.type()) {
            case MINE -> w.createExplosion(trap.loc(), 3.0f, false, false);
            case FREEZE -> {
                victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 4));
                victim.setFreezeTicks(140);
            }
            case POISON -> victim.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 140, 1));
            case LAUNCH -> victim.setVelocity(new Vector(0, 1.8, 0));
        }
    }

    private boolean applyInterfere(InterfereType type, Player attacker, Player victim) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        switch (type) {
            case SORTER -> {
                List<ItemStack> bag = new ArrayList<>();
                for (int i = 9; i < 36; i++) bag.add(victim.getInventory().getItem(i));
                Collections.shuffle(bag);
                for (int i = 9; i < 36; i++) victim.getInventory().setItem(i, bag.get(i - 9));
                victim.sendMessage(Component.text("[干扰] 你的背包被整理大师打乱了！", NamedTextColor.AQUA));
                return true;
            }
            case ERODE -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 9; i < 36; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s != null && s.getType() != Material.AIR) occupied.add(i);
                }
                if (occupied.isEmpty()) return false;
                victim.getInventory().setItem(occupied.get(rng.nextInt(occupied.size())), null);
                victim.sendMessage(Component.text("[干扰] 侵蚀装置摧毁了你背包中的一个物品！", NamedTextColor.RED));
                return true;
            }
            case CORRUPT -> {
                int added = 0;
                for (int i = 9; i < 36 && added < 3; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s == null || s.getType() == Material.AIR) {
                        victim.getInventory().setItem(i, new ItemStack(Material.DEAD_BUSH, 1));
                        added++;
                    }
                }
                if (added > 0) {
                    victim.sendMessage(Component.text("[干扰] 腐化核心向你的背包塞入了杂物！", NamedTextColor.DARK_PURPLE));
                }
                return added > 0;
            }
            case CHAIN -> {
                ItemStack held = victim.getInventory().getItemInMainHand();
                if (held.getType() == Material.AIR) return false;
                victim.getWorld().dropItemNaturally(victim.getLocation(), held.clone());
                victim.getInventory().setItemInMainHand(null);
                victim.sendMessage(Component.text("[干扰] 锁链震飞了你的主手物品！", NamedTextColor.GRAY));
                return true;
            }
            case QILIN -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 0; i < 36; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s != null && s.getType() != Material.AIR) occupied.add(i);
                }
                if (occupied.isEmpty()) return false;
                int slot = occupied.get(rng.nextInt(occupied.size()));
                ItemStack stolen = victim.getInventory().getItem(slot);
                victim.getInventory().setItem(slot, null);
                var overflow = attacker.getInventory().addItem(stolen);
                for (ItemStack drop : overflow.values()) {
                    attacker.getWorld().dropItemNaturally(attacker.getLocation(), drop);
                }
                attacker.sendMessage(Component.text("[麒麟弓] 成功夺取了对方一件物品！", NamedTextColor.GOLD));
                return true;
            }
            case EMT -> {
                victim.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 120, 2));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 120, 1));
                victim.sendMessage(Component.text("[干扰] 受到 EMT 电磁干扰！", NamedTextColor.BLUE));
                return true;
            }
        }
        return false;
    }
}
