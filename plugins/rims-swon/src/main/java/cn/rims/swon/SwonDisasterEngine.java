package cn.rims.swon;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 天弃之子 40 种灾害的生命周期执行引擎（onStart / onTick / onEnd + 战斗与消耗事件钩子）。
 */
public final class SwonDisasterEngine {
    private final SwonPlugin plugin;
    private final NamespacedKey itemTagKey;
    private final Map<UUID, Location> adhdPositions = new HashMap<>();
    private final Map<UUID, Location> brittlePositions = new HashMap<>();
    private final Map<UUID, Long> droughtImmuneUntil = new HashMap<>();
    private boolean linkGuard = false;

    public void clearRuntimeState() {
        adhdPositions.clear();
        brittlePositions.clear();
        droughtImmuneUntil.clear();
    }

    public SwonDisasterEngine(SwonPlugin plugin) {
        this.plugin = plugin;
        this.itemTagKey = new NamespacedKey(plugin, "swon_item");
    }

    public void onStart(ActiveDisaster d, World world, List<Player> alive, List<Player> eliminated, SwonDisasterType nextMajorHint) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        switch (d.type) {
            case FLOOD -> d.currentY = plugin.getConfig().getInt("waterline-start-y", 100);
            case LAVA -> d.currentY = plugin.getConfig().getInt("lava-start-y", 85);
            case HURRICANE -> {
                d.eyeX = SwonArena.CENTER;
                d.eyeZ = SwonArena.CENTER;
                double spd = switch (d.tier) { case 2 -> 0.2; case 3 -> 0.3; default -> 0.1; };
                double ang = rng.nextDouble(0, Math.PI * 2);
                d.eyeVx = Math.cos(ang) * spd;
                d.eyeVz = Math.sin(ang) * spd;
            }
            case ZOMBIE_HORDE, DAY_OF_DEAD -> {
                world.setTime(15000L);
                world.setDifficulty(switch (d.tier) {
                    case 1 -> Difficulty.EASY;
                    case 2 -> Difficulty.NORMAL;
                    default -> Difficulty.HARD;
                });
            }
            case ACID_RAIN -> {
                world.setStorm(true);
                world.setThundering(false);
            }
            case THUNDERSTORM -> {
                world.setStorm(true);
                world.setThundering(true);
            }
            case DEATH_STAR_LASER -> world.setTime(18000L);
            case HOT_POTATO -> {
                if (!alive.isEmpty()) {
                    Player holder = alive.get(rng.nextInt(alive.size()));
                    d.targetHolder = holder.getUniqueId();
                    giveSpecialItem(holder, Material.BAKED_POTATO, "hot_potato", "烫手山芋（攻击他人传递！）", NamedTextColor.RED);
                    Bukkit.broadcast(Component.text("[灾害] 烫手山芋落在了 " + holder.getName() + " 手里！", NamedTextColor.RED));
                }
            }
            case PLAGUE -> {
                if (!alive.isEmpty()) {
                    Player patientZero = alive.get(rng.nextInt(alive.size()));
                    d.infected.add(patientZero.getUniqueId());
                    patientZero.sendMessage(Component.text("[灾害] 你感染了瘟疫！靠近他人将传染剧毒。", NamedTextColor.DARK_GREEN));
                }
            }
            case LOW_GRAVITY -> {
                double factor = switch (d.tier) { case 2 -> 0.7; case 3 -> 0.6; default -> 0.8; };
                for (Player p : alive) {
                    AttributeInstance grav = p.getAttribute(Attribute.GRAVITY);
                    if (grav != null) grav.setBaseValue(0.08 * factor);
                }
            }
            case FRAILTY -> {
                double factor = switch (d.tier) { case 2 -> 0.5; case 3 -> 0.25; default -> 0.75; };
                for (Player p : alive) {
                    AttributeInstance jump = p.getAttribute(Attribute.JUMP_STRENGTH);
                    if (jump != null) jump.setBaseValue(0.42 * factor);
                }
            }
            case HUNTER -> {
                if (!alive.isEmpty()) {
                    Player hunter = alive.get(rng.nextInt(alive.size()));
                    d.targetHolder = hunter.getUniqueId();
                    giveSpecialItem(hunter, Material.NETHERITE_SWORD, "hunter_blade", "猎杀者之刃", NamedTextColor.DARK_RED);
                    Bukkit.broadcast(Component.text("[灾害] " + hunter.getName() + " 成为猎杀者！", NamedTextColor.DARK_RED, TextDecoration.BOLD));
                }
            }
            case NECROMANCY_PACT -> {
                for (Player dead : eliminated) {
                    d.revenants.add(dead.getUniqueId());
                    dead.setGameMode(org.bukkit.GameMode.SURVIVAL);
                    dead.setHealth(20.0);
                    dead.teleport(new Location(world, SwonArena.CENTER + 0.5, SwonArena.GROUND_Y + 2.0, SwonArena.CENTER + 0.5));
                    dead.getInventory().addItem(new ItemStack(Material.IRON_SWORD));
                    dead.sendMessage(Component.text("[死灵契约] 你已返场！在阶段结束前击杀一名存活者以替代其位置！", NamedTextColor.LIGHT_PURPLE));
                }
            }
            case ALLIANCE_ARRAY -> {
                for (Player p : alive) {
                    giveSpecialItem(p, Material.PAPER, "alliance_pact", "联盟契约（攻击玩家结盟）", NamedTextColor.AQUA);
                }
            }
            case SEER -> {
                if (!alive.isEmpty() && nextMajorHint != null) {
                    Player seer = alive.get(rng.nextInt(alive.size()));
                    d.targetHolder = seer.getUniqueId();
                    seer.sendMessage(Component.text("[预知者] 你提前窥见了下一个主刑：" + nextMajorHint.zhName() + "（" + nextMajorHint.enName() + "）", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
                }
            }
            case STIMULANT -> {
                for (Player p : alive) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1, false, false));
                }
            }
            case HARDENED -> {
                for (Player p : alive) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 1, false, false));
                }
            }
            default -> {}
        }
    }

    public void onTick(ActiveDisaster d, World world, List<Player> alive) {
        d.elapsedTicks++;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int periodicInterval = switch (d.tier) { case 2 -> 40; case 3 -> 20; default -> 60; }; // 3 / 2 / 1 秒

        switch (d.type) {
            case FLOOD -> {
                int stepTicks = switch (d.tier) { case 2 -> 140; case 3 -> 100; default -> 200; };
                if (d.elapsedTicks % stepTicks == 0 && d.currentY < 160) {
                    fillLayerAirOnly(world, d.currentY, Material.WATER);
                    d.currentY++;
                }
                if (d.elapsedTicks % 40 == 0) {
                    for (Player p : alive) {
                        if (p.isInWater()) {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0, false, false));
                        }
                    }
                }
            }
            case LAVA -> {
                if (d.elapsedTicks % 40 == 0 && d.currentY < 140) {
                    raiseLavaLayer(world, d.currentY, d.tier);
                    d.currentY++;
                }
            }
            case METEOR_SHOWER -> {
                int interval = switch (d.tier) { case 2 -> 20; case 3 -> 10; default -> 40; };
                if (d.elapsedTicks % interval == 0) {
                    Location loc = randomBorderLocation(world, SwonArena.GROUND_Y + 38);
                    boolean isFireball = rng.nextInt(100) < (d.tier == 1 ? 50 : d.tier == 2 ? 60 : 67);
                    if (isFireball) {
                        Fireball fb = (Fireball) world.spawnEntity(loc, EntityType.FIREBALL);
                        fb.setDirection(new Vector(0, -1, 0));
                        fb.setYield(d.tier == 1 ? 3.0f : d.tier == 2 ? 4.0f : 5.0f);
                        fb.setGlowing(true);
                    } else {
                        TNTPrimed tnt = (TNTPrimed) world.spawnEntity(loc, EntityType.TNT);
                        tnt.setFuseTicks(60);
                        tnt.setGlowing(true);
                    }
                    world.spawnParticle(Particle.FLAME, loc, 8, 0.5, 0.5, 0.5, 0.02);
                }
            }
            case HURRICANE -> {
                double radius = switch (d.tier) { case 2 -> 17.0; case 3 -> 24.0; default -> 12.0; };
                double borderHalf = Math.min(40.0, world.getWorldBorder().getSize() / 2.0);
                d.eyeX += d.eyeVx;
                d.eyeZ += d.eyeVz;
                if (Math.abs(d.eyeX - SwonArena.CENTER) > borderHalf) d.eyeVx = -d.eyeVx;
                if (Math.abs(d.eyeZ - SwonArena.CENTER) > borderHalf) d.eyeVz = -d.eyeVz;
                Location eye = new Location(world, d.eyeX, SwonArena.GROUND_Y + 4, d.eyeZ);
                if (d.elapsedTicks % 4 == 0) {
                    world.spawnParticle(Particle.CLOUD, eye, 12, 2.0, 5.0, 2.0, 0.05);
                }
                for (Player p : alive) {
                    double dist = p.getLocation().distance(eye);
                    if (dist <= radius && dist > 1.0) {
                        Vector pull = eye.toVector().subtract(p.getLocation().toVector()).normalize().multiply(0.12);
                        Vector nextVel = p.getVelocity().add(pull);
                        nextVel.setY(Math.min(0.35, nextVel.getY() + 0.05));
                        p.setVelocity(nextVel);
                    }
                }
            }
            case EARTHQUAKE -> {
                if (d.elapsedTicks % 80 == 0) {
                    Location center = randomBorderLocation(world, SwonArena.GROUND_Y);
                    int halfW = d.tier == 1 ? 0 : d.tier == 2 ? 1 : 2;
                    for (int dx = -halfW; dx <= halfW; dx++) {
                        for (int dz = -8; dz <= 8; dz++) {
                            for (int y = 70; y <= SwonArena.GROUND_Y + 6; y++) {
                                world.getBlockAt(center.getBlockX() + dx, y, center.getBlockZ() + dz).setType(Material.AIR, false);
                            }
                        }
                    }
                    TNTPrimed tnt = (TNTPrimed) world.spawnEntity(center.clone().add(0, 2, 0), EntityType.TNT);
                    tnt.setFuseTicks(40);
                }
            }
            case ZOMBIE_HORDE -> {
                if (d.elapsedTicks % 60 == 0) {
                    Location loc = randomSurfaceLocation(world);
                    world.spawnEntity(loc, EntityType.ZOMBIE);
                }
            }
            case DAY_OF_DEAD -> {
                if (d.elapsedTicks % 60 == 0) {
                    Location loc = randomSurfaceLocation(world);
                    world.spawnEntity(loc, EntityType.SKELETON);
                }
            }
            case ACID_RAIN -> {
                if (d.elapsedTicks % 20 == 0) {
                    double dmg = switch (d.tier) { case 2 -> 2.0; case 3 -> 4.0; default -> 1.0; };
                    for (Player p : alive) {
                        if (isExposedToSky(p)) {
                            p.damage(dmg);
                        }
                    }
                }
            }
            case HAILSTORM -> {
                int interval = switch (d.tier) { case 2 -> 10; case 3 -> 5; default -> 20; };
                if (d.elapsedTicks % interval == 0) {
                    Location loc = randomSurfaceLocation(world);
                    world.createExplosion(loc, 1.0f, false, false);
                    loc.getBlock().setType(Material.SNOW_BLOCK, false);
                    loc.clone().add(1, 0, 0).getBlock().setType(Material.PACKED_ICE, false);
                }
            }
            case DROUGHT -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    long now = System.currentTimeMillis();
                    for (Player p : alive) {
                        if (!p.isInWater() && droughtImmuneUntil.getOrDefault(p.getUniqueId(), 0L) < now) {
                            p.damage(1.0);
                        }
                    }
                }
            }
            case ARTIFACT_CARNIVAL -> {
                int interval = switch (d.tier) { case 2 -> 20; case 3 -> 10; default -> 40; };
                if (d.elapsedTicks % interval == 0) {
                    spawnDeathmatchThreat(world, randomBorderLocation(world, SwonArena.GROUND_Y + 30));
                }
            }
            case DEATH_STAR_LASER -> {
                int interval = switch (d.tier) { case 2 -> 100; case 3 -> 60; default -> 140; };
                if (d.elapsedTicks % interval == 0) {
                    double dmg = switch (d.tier) { case 2 -> 7.0; case 3 -> 10.0; default -> 5.0; };
                    for (Player p : alive) {
                        if (isExposedToSky(p)) {
                            p.damage(dmg);
                            world.spawnParticle(Particle.END_ROD, p.getLocation(), 15, 0.4, 1.5, 0.4, 0.05);
                        }
                    }
                    // 激光剥离随机暴露顶层块
                    for (int i = 0; i < 40; i++) {
                        Location s = randomBorderLocation(world, SwonArena.GROUND_Y);
                        int hy = world.getHighestBlockYAt(s);
                        if (hy > 66) world.getBlockAt(s.getBlockX(), hy, s.getBlockZ()).setType(Material.AIR, false);
                    }
                }
            }
            case HOT_POTATO -> {
                if (d.targetHolder != null && d.elapsedTicks % 20 == 0) {
                    Player holder = Bukkit.getPlayer(d.targetHolder);
                    if (holder != null && alive.contains(holder)) {
                        holder.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, false, false));
                    }
                }
            }
            case FAMINE -> {
                if (d.elapsedTicks % 40 == 0) {
                    for (Player p : alive) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 60, d.tier - 1, false, false));
                    }
                }
            }
            case THUNDERSTORM -> {
                int interval = switch (d.tier) { case 2 -> 30; case 3 -> 15; default -> 50; };
                if (d.elapsedTicks % interval == 0) {
                    world.strikeLightning(randomSurfaceLocation(world));
                }
            }
            case FRAILTY -> {
                if (d.elapsedTicks % 40 == 0) {
                    for (Player p : alive) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, d.tier - 1, false, false));
                    }
                }
            }
            case BLINDNESS -> {
                if (d.elapsedTicks % 40 == 0) {
                    for (Player p : alive) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, d.tier - 1, false, false));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, d.tier - 1, false, false));
                    }
                }
            }
            case CLAUSTROPHOBIA -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        if (!isExposedToSky(p)) p.damage(1.0);
                    }
                }
            }
            case SOCIAL_PHOBIA -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        boolean near = alive.stream().anyMatch(o -> !o.equals(p) && o.getLocation().distanceSquared(p.getLocation()) <= 196.0);
                        if (near) p.damage(1.0);
                    }
                }
            }
            case SUSPENSION_BRIDGE -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        boolean near = alive.stream().anyMatch(o -> !o.equals(p) && o.getLocation().distanceSquared(p.getLocation()) <= 196.0);
                        if (!near && alive.size() > 1) p.damage(1.0);
                    }
                }
            }
            case PLAGUE -> {
                if (d.elapsedTicks % 20 == 0) {
                    List<UUID> newlyInfected = new ArrayList<>();
                    for (Player p : alive) {
                        if (d.infected.contains(p.getUniqueId())) {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 40, d.tier - 1, false, false));
                            for (Player other : alive) {
                                if (!d.infected.contains(other.getUniqueId())
                                    && other.getLocation().distanceSquared(p.getLocation()) <= 4.0) {
                                    newlyInfected.add(other.getUniqueId());
                                    other.sendMessage(Component.text("[瘟疫] 你被 " + p.getName() + " 传染了！", NamedTextColor.DARK_GREEN));
                                }
                            }
                        }
                    }
                    d.infected.addAll(newlyInfected);
                }
            }
            case PRESSURE_DISORDER -> {
                if (d.elapsedTicks % 200 == 0) {
                    int dur = switch (d.tier) { case 2 -> 200; case 3 -> 300; default -> 100; };
                    for (Player p : alive) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, dur, 0, false, false));
                    }
                }
            }
            case LIGHTLESS -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        if (p.getLocation().getBlock().getLightLevel() > 8) p.damage(1.0);
                    }
                }
            }
            case NYCTOPHOBIA -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        if (p.getLocation().getBlock().getLightLevel() < 6) p.damage(1.0);
                    }
                }
            }
            case ADHD -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        Location prev = adhdPositions.put(p.getUniqueId(), p.getLocation());
                        if (prev != null && prev.getWorld().equals(p.getWorld()) && prev.distanceSquared(p.getLocation()) < 0.04) {
                            p.damage(1.0);
                        }
                    }
                }
            }
            case BRITTLE_BONES -> {
                if (d.elapsedTicks % periodicInterval == 0) {
                    for (Player p : alive) {
                        Location prev = brittlePositions.put(p.getUniqueId(), p.getLocation());
                        if (prev != null && prev.getWorld().equals(p.getWorld()) && prev.distanceSquared(p.getLocation()) > 0.09) {
                            p.damage(1.0);
                        }
                    }
                }
            }
            case WATER_OF_LIFE -> {
                if (d.elapsedTicks % 20 == 0) {
                    double heal = d.tier; // 1 / 2 / 3 HP/s
                    for (Player p : alive) {
                        if (p.isInWater() || (world.hasStorm() && isExposedToSky(p))) {
                            healPlayer(p, heal);
                        }
                    }
                }
            }
            default -> {}
        }
    }

    public void onEnd(ActiveDisaster d, World world, List<Player> alive) {
        switch (d.type) {
            case ACID_RAIN, THUNDERSTORM -> {
                world.setStorm(false);
                world.setThundering(false);
            }
            case ZOMBIE_HORDE, DAY_OF_DEAD, DEATH_STAR_LASER -> world.setTime(6000L);
            case LOW_GRAVITY -> {
                for (Player p : alive) {
                    AttributeInstance grav = p.getAttribute(Attribute.GRAVITY);
                    if (grav != null) grav.setBaseValue(0.08);
                }
            }
            case FRAILTY -> {
                for (Player p : alive) {
                    AttributeInstance jump = p.getAttribute(Attribute.JUMP_STRENGTH);
                    if (jump != null) jump.setBaseValue(0.42);
                    p.removePotionEffect(PotionEffectType.SLOWNESS);
                }
            }
            case BLINDNESS -> {
                for (Player p : alive) {
                    p.removePotionEffect(PotionEffectType.BLINDNESS);
                    p.removePotionEffect(PotionEffectType.DARKNESS);
                }
            }
            case FAMINE -> {
                for (Player p : alive) p.removePotionEffect(PotionEffectType.HUNGER);
            }
            case HARDENED -> {
                for (Player p : alive) p.removePotionEffect(PotionEffectType.RESISTANCE);
            }
            case STIMULANT -> {
                for (Player p : alive) {
                    p.removePotionEffect(PotionEffectType.SPEED);
                    p.removePotionEffect(PotionEffectType.SLOWNESS);
                }
            }
            case HOT_POTATO -> {
                if (d.targetHolder != null) {
                    Player holder = Bukkit.getPlayer(d.targetHolder);
                    if (holder != null) {
                        removeSpecialItem(holder, "hot_potato");
                        if (alive.contains(holder)) {
                            world.createExplosion(holder.getLocation(), 3.0f, false, false);
                            holder.damage(25.0);
                            Bukkit.broadcast(Component.text("[烫手山芋] 阶段结束！" + holder.getName() + " 手中的山芋引爆了！", NamedTextColor.RED, TextDecoration.BOLD));
                        }
                    }
                }
            }
            case ALLIANCE_ARRAY -> {
                for (Player p : alive) removeSpecialItem(p, "alliance_pact");
            }
            case HUNTER -> {
                if (d.targetHolder != null) {
                    Player h = Bukkit.getPlayer(d.targetHolder);
                    if (h != null) removeSpecialItem(h, "hunter_blade");
                }
            }
            case NECROMANCY_PACT -> {
                for (UUID revId : d.revenants) {
                    Player rev = Bukkit.getPlayer(revId);
                    if (rev != null) {
                        rev.setGameMode(org.bukkit.GameMode.SPECTATOR);
                        rev.getInventory().clear();
                        rev.sendMessage(Component.text("[死灵契约] 契约到期，你未能替代存活者，重新回归淘汰。", NamedTextColor.GRAY));
                    }
                }
            }
            default -> {}
        }
    }

    /**
     * HIGHEST 阶段：仅做取消判定（和平协议、联盟结盟与友伤拦截）。
     */
    public boolean shouldCancelCombat(Collection<ActiveDisaster> actives, Player attacker, Player victim) {
        if (linkGuard || attacker == null) return false;
        for (ActiveDisaster d : actives) {
            if (d.type == SwonDisasterType.PEACE_TREATY) {
                return true;
            }
            if (d.type == SwonDisasterType.ALLIANCE_ARRAY) {
                if (isHoldingSpecial(attacker, "alliance_pact")) {
                    // 解除旧双向绑定，避免单向免伤
                    UUID oldA = d.allies.remove(attacker.getUniqueId());
                    if (oldA != null) d.allies.remove(oldA);
                    UUID oldV = d.allies.remove(victim.getUniqueId());
                    if (oldV != null) d.allies.remove(oldV);
                    d.allies.put(attacker.getUniqueId(), victim.getUniqueId());
                    d.allies.put(victim.getUniqueId(), attacker.getUniqueId());
                    attacker.sendMessage(Component.text("[联盟] 已与 " + victim.getName() + " 结为同盟（友伤关闭）。", NamedTextColor.AQUA));
                    victim.sendMessage(Component.text("[联盟] 已与 " + attacker.getName() + " 结为同盟（友伤关闭）。", NamedTextColor.AQUA));
                    return true;
                }
                if (victim.getUniqueId().equals(d.allies.get(attacker.getUniqueId()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * MONITOR 阶段：确认伤害未被取消后执行后置效果（山芋传递、食人、荆棘、换心链接、兴奋剂）。
     */
    public void handleConfirmedDamage(Collection<ActiveDisaster> actives, Player attacker, Player victim, double finalDamage, List<Player> alive) {
        if (linkGuard || finalDamage <= 0.0) return;
        for (ActiveDisaster d : actives) {
            if (d.type == SwonDisasterType.HOT_POTATO && attacker != null && attacker.getUniqueId().equals(d.targetHolder)) {
                d.targetHolder = victim.getUniqueId();
                removeSpecialItem(attacker, "hot_potato");
                giveSpecialItem(victim, Material.BAKED_POTATO, "hot_potato", "烫手山芋（攻击他人传递！）", NamedTextColor.RED);
                Bukkit.broadcast(Component.text("[烫手山芋] " + attacker.getName() + " 将山芋传给了 " + victim.getName() + "！", NamedTextColor.GOLD));
            }
            if (d.type == SwonDisasterType.CANNIBALISM && attacker != null) {
                healPlayer(attacker, finalDamage);
            }
            if (d.type == SwonDisasterType.THORNS && attacker != null && !attacker.equals(victim)) {
                linkGuard = true;
                try {
                    attacker.damage(finalDamage);
                } finally {
                    linkGuard = false;
                }
            }
            if (d.type == SwonDisasterType.SOUL_LINK) {
                linkGuard = true;
                try {
                    for (Player other : alive) {
                        if (!other.equals(victim)) {
                            other.damage(finalDamage);
                        }
                    }
                } finally {
                    linkGuard = false;
                }
            }
            if (d.type == SwonDisasterType.STIMULANT && d.infected.add(victim.getUniqueId())) {
                victim.removePotionEffect(PotionEffectType.SPEED);
                victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, PotionEffect.INFINITE_DURATION, 1, false, false));
            }
        }
    }

    public void onItemConsumed(Collection<ActiveDisaster> actives, Player player, Material mat, java.util.function.BooleanSupplier stillActive) {
        if (mat == Material.POTION || mat == Material.MILK_BUCKET) {
            droughtImmuneUntil.put(player.getUniqueId(), System.currentTimeMillis() + 5000L);
        }
        for (ActiveDisaster d : actives) {
            if (d.type == SwonDisasterType.EXTINCTION) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!player.isOnline() || !stillActive.getAsBoolean()) return;
                    player.getInventory().remove(mat);
                    if (player.getInventory().getItemInOffHand().getType() == mat) {
                        player.getInventory().setItemInOffHand(null);
                    }
                    player.sendMessage(Component.text("[灭绝] 背包内所有 " + mat.name() + " 已消失！", NamedTextColor.YELLOW));
                }, 1L);
            }
        }
    }

    public void spawnDeathmatchThreat(World world, Location loc) {
        int pick = ThreadLocalRandom.current().nextInt(3);
        switch (pick) {
            case 0 -> {
                TNTPrimed tnt = (TNTPrimed) world.spawnEntity(loc, EntityType.TNT);
                tnt.setFuseTicks(45);
            }
            case 1 -> {
                Fireball fb = (Fireball) world.spawnEntity(loc, EntityType.FIREBALL);
                fb.setDirection(new Vector(0, -1, 0));
                fb.setYield(2.5f);
            }
            default -> world.strikeLightning(new Location(world, loc.getX(), world.getHighestBlockYAt(loc), loc.getZ()));
        }
    }

    private void fillLayerAirOnly(World world, int y, Material mat) {
        int half = Math.min(SwonArena.HALF_SIZE, (int) (world.getWorldBorder().getSize() / 2.0));
        for (int x = SwonArena.CENTER - half; x <= SwonArena.CENTER + half; x++) {
            for (int z = SwonArena.CENTER - half; z <= SwonArena.CENTER + half; z++) {
                Block b = world.getBlockAt(x, y, z);
                if (b.getType() == Material.AIR) {
                    b.setType(mat, false);
                }
            }
        }
    }

    private void raiseLavaLayer(World world, int y, int tier) {
        int half = Math.min(SwonArena.HALF_SIZE, (int) (world.getWorldBorder().getSize() / 2.0));
        for (int x = SwonArena.CENTER - half; x <= SwonArena.CENTER + half; x++) {
            for (int z = SwonArena.CENTER - half; z <= SwonArena.CENTER + half; z++) {
                Block b = world.getBlockAt(x, y, z);
                if (tier >= 3) {
                    b.setType(Material.LAVA, false);
                } else if (b.getType() == Material.AIR) {
                    b.setType(Material.LAVA, false);
                } else {
                    b.setType(Material.MAGMA_BLOCK, false);
                }
            }
        }
    }

    private static boolean isExposedToSky(Player p) {
        Location loc = p.getLocation();
        return loc.getWorld().getHighestBlockYAt(loc) <= loc.getBlockY();
    }

    private static Location randomBorderLocation(World world, int y) {
        int half = Math.max(4, Math.min(SwonArena.HALF_SIZE, (int) (world.getWorldBorder().getSize() / 2.0)));
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        return new Location(world,
            SwonArena.CENTER + rng.nextInt(-half, half + 1) + 0.5,
            y,
            SwonArena.CENTER + rng.nextInt(-half, half + 1) + 0.5);
    }

    private static Location randomSurfaceLocation(World world) {
        Location l = randomBorderLocation(world, SwonArena.GROUND_Y);
        l.setY(world.getHighestBlockYAt(l) + 1.0);
        return l;
    }

    private static void healPlayer(Player p, double amount) {
        AttributeInstance maxHp = p.getAttribute(Attribute.MAX_HEALTH);
        double cap = maxHp == null ? 20.0 : maxHp.getValue();
        p.setHealth(Math.min(cap, p.getHealth() + amount));
    }

    private void giveSpecialItem(Player p, Material mat, String tag, String name, NamedTextColor color) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name, color, TextDecoration.BOLD));
            meta.getPersistentDataContainer().set(itemTagKey, PersistentDataType.STRING, tag);
            item.setItemMeta(meta);
        }
        p.getInventory().addItem(item);
    }

    private boolean isHoldingSpecial(Player p, String tag) {
        ItemStack item = p.getInventory().getItemInMainHand();
        if (!item.hasItemMeta()) return false;
        return tag.equals(item.getItemMeta().getPersistentDataContainer().get(itemTagKey, PersistentDataType.STRING));
    }

    private void removeSpecialItem(Player p, String tag) {
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack item = p.getInventory().getItem(i);
            if (item != null && item.hasItemMeta()
                && tag.equals(item.getItemMeta().getPersistentDataContainer().get(itemTagKey, PersistentDataType.STRING))) {
                p.getInventory().setItem(i, null);
            }
        }
    }
}
