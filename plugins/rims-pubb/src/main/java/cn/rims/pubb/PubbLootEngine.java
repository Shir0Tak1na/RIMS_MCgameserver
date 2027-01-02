package cn.rims.pubb;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.loot.LootTable;
import org.bukkit.loot.Lootable;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * PUBB 战利品引擎（严格对齐原数据包 draw/*.json 与 tier/*.json 爆率与 9 大品类权重）：
 * - 地面箱（RARE=14抽 / EPIC=16抽 / LEGENDARY=18抽）：
 *   1) 必出 1 份金属锭（offer/<tier>/metal）
 *   2) 按原版 9 大品类精准权重 + 逐抽升档（RARE 90:9:1 / EPIC 9:1）抽取常规装备、工具、战术、材料、方块、食物、弹药、药水
 *   3) 地面箱【不出红字神器】，仅按箱有 2.0%（142857 / 7142857）概率额外出 1 件 LEGACY 遗物
 * - 空投箱（CAREPACKAGE）：
 *   1) 固定 1 件神器/遗物（offer/carepackage/artifact）
 *   2) 从 9 大品类中随机抽取 5 个不同品类，每类出 2 件传说级补给（共 10 件）
 *   3) 必出 1 份高阶金属锭（总计 12 格）
 */
public final class PubbLootEngine {
    public enum Tier {
        RARE(Material.LIGHT_BLUE_SHULKER_BOX, NamedTextColor.AQUA, "#55FFFF", "RARE | 稀有"),
        EPIC(Material.PURPLE_SHULKER_BOX, NamedTextColor.LIGHT_PURPLE, "#C86BFF", "EPIC | 史诗"),
        LEGENDARY(Material.ORANGE_SHULKER_BOX, NamedTextColor.GOLD, "#FFAA00", "LEGENDARY | 传说"),
        CAREPACKAGE(Material.RED_SHULKER_BOX, NamedTextColor.RED, "#FE5533", "CarePackage");

        public final Material boxMaterial;
        public final NamedTextColor color;
        public final String hex;
        public final String label;

        Tier(Material boxMaterial, NamedTextColor color, String hex, String label) {
            this.boxMaterial = boxMaterial;
            this.color = color;
            this.hex = hex;
            this.label = label;
        }
    }

    private enum Category {
        WEAPON("Weapon | 武器", "#FF7A7A"),
        ARMOR("Armor | 护甲", "#7AC7FF"),
        TOOL("Tool | 工具", "#8BE3B0"),
        TACTIC("Tactic | 战术物品", "#FFD166"),
        MATERIAL("Material | 原材料", "#D4D4D4"),
        BLOCK("Block | 方块", "#E6C79C"),
        FOOD("Food | 食物", "#FFD27A"),
        AMMO("Ammo | 弹药", "#FFB38A"),
        POTION("Potion | 药水", "#D8A2FF");

        final String tagLabel;
        final String tagHex;

        Category(String tagLabel, String tagHex) {
            this.tagLabel = tagLabel;
            this.tagHex = tagHex;
        }
    }

    // 严格对应 data/pubb/loot_table/tier/{rare,epic,legendary}.json 9 大品类权重（总和均为 100）
    // 顺序：WEAPON, ARMOR, TOOL, TACTIC, MATERIAL, BLOCK, FOOD, AMMO, POTION
    private static final int[] RARE_WEIGHTS      = {9, 10, 16, 11,  7, 12, 15, 12,  8};
    private static final int[] EPIC_WEIGHTS      = {6, 13, 13, 16, 10, 10,  9,  7, 16};
    private static final int[] LEGENDARY_WEIGHTS = {6, 11,  9, 16, 20, 16, 10,  5,  7};

    private static final PotionType[] SPLASH_POTIONS = {
        PotionType.HEALING, PotionType.STRONG_HEALING,
        PotionType.SWIFTNESS, PotionType.STRONG_SWIFTNESS,
        PotionType.STRENGTH, PotionType.LONG_STRENGTH,
        PotionType.FIRE_RESISTANCE, PotionType.LONG_FIRE_RESISTANCE,
        PotionType.INVISIBILITY, PotionType.LONG_INVISIBILITY,
        PotionType.REGENERATION, PotionType.STRONG_REGENERATION,
        PotionType.SLOW_FALLING, PotionType.LEAPING,
        PotionType.POISON, PotionType.SLOWNESS, PotionType.HARMING,
        PotionType.WEAKNESS, PotionType.TURTLE_MASTER
    };

    private static final Material[] COMMON_MATERIALS = {
        Material.REDSTONE, Material.QUARTZ, Material.SLIME_BALL, Material.GUNPOWDER,
        Material.FLINT, Material.STRING, Material.COAL, Material.CHARCOAL,
        Material.STICK, Material.LEATHER, Material.FEATHER, Material.PAPER,
        Material.BOOK, Material.AMETHYST_SHARD, Material.LAPIS_LAZULI
    };

    private static final Material[] BUILDING_BLOCKS = {
        Material.COBBLESTONE, Material.OAK_PLANKS, Material.STONE_BRICKS,
        Material.DEEPSLATE_BRICKS, Material.SCAFFOLDING, Material.HAY_BLOCK,
        Material.PACKED_ICE, Material.SOUL_SAND, Material.BRICKS
    };

    private static final Material[] REGULAR_FOODS = {
        Material.BREAD, Material.COOKED_BEEF, Material.COOKED_PORKCHOP,
        Material.COOKED_CHICKEN, Material.COOKED_MUTTON, Material.COOKED_SALMON,
        Material.BAKED_POTATO, Material.GOLDEN_CARROT, Material.PUMPKIN_PIE,
        Material.APPLE, Material.MELON_SLICE, Material.HONEY_BOTTLE, Material.CHORUS_FRUIT
    };

    private final Plugin plugin;
    private final List<Location> placedBoxes = new ArrayList<>();
    private final List<UUID> activeGlowEntities = new ArrayList<>();
    private final List<BukkitTask> activeTasks = new ArrayList<>();

    public PubbLootEngine(Plugin plugin) {
        this.plugin = plugin;
    }

    public int placedBoxCount() {
        return placedBoxes.size();
    }

    public void clearPlacedBoxes() {
        for (BukkitTask task : activeTasks) {
            if (task != null) task.cancel();
        }
        activeTasks.clear();
        for (UUID id : activeGlowEntities) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        activeGlowEntities.clear();
        for (Location loc : placedBoxes) {
            Block b = loc.getBlock();
            if (b.getState() instanceof ShulkerBox) {
                b.setType(Material.AIR, false);
            }
        }
        placedBoxes.clear();
    }

    private static Team ensureGlowTeam(String name, NamedTextColor color) {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        Team team = sb.getTeam(name);
        if (team == null) {
            team = sb.registerNewTeam(name);
        }
        team.color(color);
        return team;
    }

    /**
     * 在地图中心 (-1, -1) 半径 116 的圆内拒绝采样放置 count 个地面物资潜影盒（默认 6:3:1 品质）。
     */
    public int spawnGroundLoot(World world, int count, int tier1Cutoff, int tier2Cutoff) {
        clearPlacedBoxes();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int placed = 0;

        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < 6; attempt++) {
                int dx, dz;
                do {
                    dx = rng.nextInt(-116, 117);
                    dz = rng.nextInt(-116, 117);
                } while (dx * dx + dz * dz > 116 * 116);

                int x = -1 + dx;
                int z = -1 + dz;
                int topY = world.getHighestBlockYAt(x, z);
                int y = topY + 1;
                if (y < -40 || y > 100) continue;
                Material ground = world.getBlockAt(x, topY, z).getType();
                if (ground == Material.WATER || ground == Material.LAVA || ground.name().endsWith("_LEAVES")) {
                    continue;
                }

                int roll = rng.nextInt(100);
                Tier tier = roll < tier1Cutoff ? Tier.RARE : (roll < tier2Cutoff ? Tier.EPIC : Tier.LEGENDARY);
                if (placeBox(world, x, y, z, tier)) {
                    placed++;
                }
                break;
            }
        }
        // 原版地面箱开局 5 秒白色发光标记（loot_all）
        if (!placedBoxes.isEmpty()) {
            Team whiteTeam = ensureGlowTeam("loot_all", NamedTextColor.WHITE);
            List<UUID> groundGlows = new ArrayList<>();
            for (Location loc : placedBoxes) {
                ArmorStand stand = world.spawn(loc.clone().add(0.5, 0.2, 0.5), ArmorStand.class, as -> {
                    as.setInvisible(true);
                    as.setGravity(false);
                    as.setInvulnerable(true);
                    as.setSilent(true);
                    as.setSmall(true);
                    as.setGlowing(true);
                    as.addScoreboardTag("lootglow");
                });
                whiteTeam.addEntity(stand);
                activeGlowEntities.add(stand.getUniqueId());
                groundGlows.add(stand.getUniqueId());
                world.spawnParticle(Particle.GLOW, loc.clone().add(0.5, 1.0, 0.5), 8, 0.3, 0.4, 0.3, 0.02);
            }
            BukkitTask clearTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (UUID id : groundGlows) {
                    Entity e = Bukkit.getEntity(id);
                    if (e != null) e.remove();
                    activeGlowEntities.remove(id);
                }
            }, 100L);
            activeTasks.add(clearTask);
        }
        return placed;
    }

    /**
     * 扫描 240×240 地形模板内预埋的空箱子/木桶/潜影盒（Chunk -9..8），挂载原版 1:1 战利品表（零开局卡顿、打开时延迟生成）。
     */
    public int fillEmbeddedContainers(World world, int tier1Cutoff, int tier2Cutoff) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int filled = 0;
        for (int cx = -9; cx <= 8; cx++) {
            for (int cz = -9; cz <= 8; cz++) {
                Chunk chunk = world.getChunkAt(cx, cz);
                for (BlockState state : chunk.getTileEntities(false)) {
                    if (!(state instanceof Chest) && !(state instanceof Barrel) && !(state instanceof ShulkerBox)) {
                        continue;
                    }
                    if (placedBoxes.contains(state.getLocation())) {
                        continue;
                    }
                    if (!(state instanceof Container container)) {
                        continue;
                    }
                    Inventory inv = container.getInventory();
                    if (!inv.isEmpty()) continue;

                    int roll = rng.nextInt(100);
                    Tier tier = roll < tier1Cutoff ? Tier.RARE : (roll < tier2Cutoff ? Tier.EPIC : Tier.LEGENDARY);
                    LootTable nativeTable = resolveNativeTable(tier);
                    if (nativeTable != null && state instanceof Lootable lootable) {
                        lootable.setLootTable(nativeTable);
                        state.update(true, false);
                    } else {
                        if (state instanceof Lootable lootable && lootable.getLootTable() != null) {
                            lootable.setLootTable(null);
                        }
                        state.update(true, false);
                        fillLoot(inv, tier);
                    }
                    filled++;
                }
            }
        }
        return filled;
    }

    private static LootTable resolveNativeTable(Tier tier) {
        return Bukkit.getLootTable(new NamespacedKey("pubb", "draw/" + tier.name().toLowerCase(Locale.ROOT)));
    }

    /**
     * 在当前毒圈范围内空投一个红色空投补给箱，附带原版红色队伍发光轮廓（cp_red，30s）、
     * 竖直 END_ROD 光柱与持续高空/近地烟花提醒。
     */
    public Location dropCarePackage(World world, double centerX, double centerZ, double radius) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double angle = rng.nextDouble(0, Math.PI * 2);
        double r = rng.nextDouble(0, Math.max(4.0, radius * 0.7));
        int x = Math.clamp((int) Math.round(centerX + Math.cos(angle) * r), -116, 116);
        int z = Math.clamp((int) Math.round(centerZ + Math.sin(angle) * r), -116, 116);
        int y = Math.clamp(world.getHighestBlockYAt(x, z) + 1, -40, 100);
        placeBox(world, x, y, z, Tier.CAREPACKAGE);

        Location boxLoc = new Location(world, x, y, z);
        Location loc = new Location(world, x + 0.5, y + 1.0, z + 0.5);

        // 1. 红色发光轮廓盔甲架（Invisible + Glowing + 非 Marker 保留发光碰撞箱 + cp_red 红色队伍）
        Team redTeam = ensureGlowTeam("cp_red", NamedTextColor.RED);
        ArmorStand glowStand = world.spawn(new Location(world, x + 0.5, y, z + 0.5), ArmorStand.class, as -> {
            as.setInvisible(true);
            as.setGravity(false);
            as.setInvulnerable(true);
            as.setSilent(true);
            as.setGlowing(true);
            as.addScoreboardTag("cp_glow");
        });
        redTeam.addEntity(glowStand);
        UUID glowId = glowStand.getUniqueId();
        activeGlowEntities.add(glowId);

        // 2. 持续 30 秒的竖直 END_ROD 光柱 + 周期性高空/近地红白烟花（每 2.5 秒刷光柱、每 5 秒放烟花）
        final int[] pulse = {0};
        BukkitTask beaconTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            pulse[0]++;
            Block cur = boxLoc.getBlock();
            if (cur.getType() != Material.RED_SHULKER_BOX || pulse[0] > 12) {
                Entity e = Bukkit.getEntity(glowId);
                if (e != null) e.remove();
                activeGlowEntities.remove(glowId);
                return;
            }
            // 竖直光柱（从箱顶向上 90 格）
            for (int dy = 1; dy <= 90; dy += 2) {
                world.spawnParticle(Particle.END_ROD, x + 0.5, y + dy, z + 0.5, 2, 0.12, 0.4, 0.12, 0.01);
            }
            // 每 5 秒（每 2 次 pulse）发射近地 + 高空醒目红白烟花
            if (pulse[0] % 2 == 1) {
                spawnCarePackageFirework(world, new Location(world, x + 0.5, y + 3.0, z + 0.5), Color.ORANGE, Color.RED, 1);
                spawnCarePackageFirework(world, new Location(world, x + 0.5, Math.min(240, y + 80.0), z + 0.5), Color.RED, Color.WHITE, 1);
            }
        }, 0L, 50L);
        activeTasks.add(beaconTask);

        // 30 秒后自动停止光柱任务与清理发光标记
        BukkitTask endTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            beaconTask.cancel();
            activeTasks.remove(beaconTask);
            Entity e = Bukkit.getEntity(glowId);
            if (e != null) e.remove();
            activeGlowEntities.remove(glowId);
        }, 620L);
        activeTasks.add(endTask);

        world.playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 2.0f, 0.8f);
        Bukkit.broadcast(Component.text(
            String.format("[PUBB 空投] 空投补给箱已降落于 (%d, %d, %d)！（红色发光 + 光柱持续 30 秒）", x, y, z),
            NamedTextColor.RED, TextDecoration.BOLD
        ));
        return loc;
    }

    private static void spawnCarePackageFirework(World world, Location loc, Color primary, Color fade, int power) {
        world.spawn(loc, Firework.class, fw -> {
            FireworkMeta fm = fw.getFireworkMeta();
            fm.setPower(power);
            fm.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(primary)
                .withFade(fade)
                .trail(true)
                .flicker(true)
                .build());
            fw.setFireworkMeta(fm);
        });
    }

    private boolean placeBox(World world, int x, int y, int z, Tier tier) {
        Block block = world.getBlockAt(x, y, z);
        block.setType(tier.boxMaterial, false);
        if (block.getState() instanceof ShulkerBox box) {
            TextColor tc = TextColor.fromHexString(tier.hex);
            box.customName(Component.text(tier.label, tc != null ? tc : tier.color, TextDecoration.BOLD));
            LootTable nativeTable = resolveNativeTable(tier);
            if (nativeTable != null) {
                // 原生 1:1 战利品表延迟生成（打开/破坏瞬间由 Paper 实时按 503 份原版 JSON 生成）
                box.setLootTable(nativeTable);
                box.update(true, false);
            } else {
                box.update(true, false);
                if (block.getState() instanceof ShulkerBox liveBox) {
                    fillLoot(liveBox.getInventory(), tier);
                }
            }
            placedBoxes.add(block.getLocation());
            return true;
        }
        return false;
    }

    private void fillLoot(Inventory inv, Tier baseTier) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        List<Integer> slots = new ArrayList<>(inv.getSize());
        for (int s = 0; s < inv.getSize(); s++) slots.add(s);
        Collections.shuffle(slots, rng);

        int idx = 0;
        if (baseTier == Tier.CAREPACKAGE) {
            // 1. 固定 1 件（可配置）神器/遗物（data/pubb/loot_table/offer/carepackage/artifact.json）
            int artCount = PubbLootBridge.carePackageArtifactCount();
            for (int a = 0; a < artCount && idx < slots.size(); a++) {
                ItemStack art = PubbLootBridge.rollCarePackageArtifact();
                if (art != null) {
                    inv.setItem(slots.get(idx++), art);
                }
            }
            // 2. 从 9 大品类中任选 5 个不同品类，每类出 2 件传说级补给
            List<Category> cats = new ArrayList<>(List.of(Category.values()));
            Collections.shuffle(cats, rng);
            for (int c = 0; c < 5 && idx < slots.size(); c++) {
                Category cat = cats.get(c);
                for (int k = 0; k < 2 && idx < slots.size(); k++) {
                    ItemStack item = rollCategoryItem(cat, Tier.LEGENDARY, rng);
                    if (item != null) {
                        inv.setItem(slots.get(idx++), appendTagsIfMissing(item, Tier.LEGENDARY, cat));
                    }
                }
            }
            // 3. 必出 1 份高阶金属锭
            if (idx < slots.size()) {
                inv.setItem(slots.get(idx++), appendTagsIfMissing(rollMetal(Tier.CAREPACKAGE, rng), Tier.LEGENDARY, Category.MATERIAL));
            }
            return;
        }

        // 纯原版兜底回退（仅当原生 503 战利品表尚未加载时触发）
        if (idx < slots.size()) {
            inv.setItem(slots.get(idx++), appendTagsIfMissing(rollMetal(baseTier, rng), baseTier, Category.MATERIAL));
        }

        int rolls = switch (baseTier) {
            case RARE -> 14;
            case EPIC -> 16;
            case LEGENDARY -> 18;
            default -> 14;
        };
        int[] weights = switch (baseTier) {
            case RARE -> RARE_WEIGHTS;
            case EPIC -> EPIC_WEIGHTS;
            default -> LEGENDARY_WEIGHTS;
        };
        for (int i = 0; i < rolls && idx < slots.size(); i++) {
            Category cat = pickWeightedCategory(weights, rng);
            Tier effective = upgradeTier(baseTier, rng);
            ItemStack item = rollCategoryItem(cat, effective, rng);
            if (item != null) {
                inv.setItem(slots.get(idx++), appendTagsIfMissing(item, effective, cat));
            }
        }
    }

    private static Category pickWeightedCategory(int[] weights, ThreadLocalRandom rng) {
        int r = rng.nextInt(100);
        int acc = 0;
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            acc += weights[i];
            if (r < acc) return cats[i];
        }
        return Category.WEAPON;
    }

    private static Tier upgradeTier(Tier base, ThreadLocalRandom rng) {
        if (base == Tier.RARE) {
            int r = rng.nextInt(100);
            if (r < 90) return Tier.RARE;
            if (r < 99) return Tier.EPIC;
            return Tier.LEGENDARY;
        }
        if (base == Tier.EPIC) {
            return rng.nextInt(10) < 9 ? Tier.EPIC : Tier.LEGENDARY;
        }
        return base;
    }

    private static ItemStack rollMetal(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(10);
        return switch (tier) {
            case RARE -> {
                if (r < 3) yield new ItemStack(Material.COPPER_INGOT, rng.nextInt(1, 9));
                if (r < 6) yield new ItemStack(Material.IRON_INGOT, rng.nextInt(1, 9));
                if (r < 8) yield new ItemStack(Material.GOLD_INGOT, rng.nextInt(1, 9));
                yield new ItemStack(Material.DIAMOND, rng.nextInt(1, 5));
            }
            case EPIC -> {
                if (r < 2) yield new ItemStack(Material.COPPER_INGOT, rng.nextInt(2, 10));
                if (r < 5) yield new ItemStack(Material.IRON_INGOT, rng.nextInt(2, 10));
                if (r < 8) yield new ItemStack(Material.GOLD_INGOT, rng.nextInt(2, 10));
                yield new ItemStack(Material.DIAMOND, rng.nextInt(2, 7));
            }
            case LEGENDARY -> {
                if (r < 3) yield new ItemStack(Material.IRON_INGOT, rng.nextInt(4, 13));
                if (r < 6) yield new ItemStack(Material.GOLD_INGOT, rng.nextInt(4, 13));
                if (r < 9) yield new ItemStack(Material.DIAMOND, rng.nextInt(3, 9));
                yield new ItemStack(Material.NETHERITE_SCRAP, rng.nextInt(1, 3));
            }
            case CAREPACKAGE -> {
                if (r < 5) yield new ItemStack(Material.DIAMOND, rng.nextInt(4, 10));
                if (r < 8) yield new ItemStack(Material.GOLD_INGOT, rng.nextInt(8, 17));
                yield new ItemStack(Material.NETHERITE_INGOT, rng.nextInt(1, 3));
            }
        };
    }

    private ItemStack rollCategoryItem(Category cat, Tier tier, ThreadLocalRandom rng) {
        return switch (cat) {
            case WEAPON -> rollWeapon(tier, rng);
            case ARMOR -> rollArmor(tier, rng);
            case TOOL -> rollTool(tier, rng);
            case TACTIC -> rollTactic(tier, rng);
            case MATERIAL -> rollMaterial(tier, rng);
            case BLOCK -> rollBlock(tier, rng);
            case FOOD -> rollFood(tier, rng);
            case AMMO -> rollAmmo(tier, rng);
            case POTION -> rollPotion(tier, rng);
        };
    }

    private static ItemStack rollWeapon(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(6);
        return switch (tier) {
            case RARE -> switch (r) {
                case 0 -> new ItemStack(Material.STONE_SWORD);
                case 1 -> new ItemStack(Material.IRON_SWORD);
                case 2 -> new ItemStack(Material.STONE_AXE);
                case 3 -> new ItemStack(Material.IRON_AXE);
                case 4 -> new ItemStack(Material.BOW);
                default -> new ItemStack(Material.CROSSBOW);
            };
            case EPIC -> switch (r) {
                case 0 -> enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 1);
                case 1 -> new ItemStack(Material.DIAMOND_SWORD);
                case 2 -> enchanted(Material.IRON_AXE, Enchantment.SHARPNESS, 1);
                case 3 -> new ItemStack(Material.DIAMOND_AXE);
                case 4 -> enchanted(Material.BOW, Enchantment.POWER, 1);
                default -> enchanted(Material.CROSSBOW, Enchantment.QUICK_CHARGE, 1);
            };
            default -> switch (r) {
                case 0 -> enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 2);
                case 1 -> enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 2);
                case 2 -> enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 2);
                case 3 -> enchanted(Material.BOW, Enchantment.POWER, 3);
                case 4 -> enchanted(Material.CROSSBOW, Enchantment.QUICK_CHARGE, 2);
                default -> new ItemStack(Material.TRIDENT);
            };
        };
    }

    private static ItemStack rollArmor(Tier tier, ThreadLocalRandom rng) {
        int piece = rng.nextInt(5);
        if (piece == 4) return new ItemStack(Material.SHIELD);
        return switch (tier) {
            case RARE -> switch (piece) {
                case 0 -> new ItemStack(rng.nextBoolean() ? Material.CHAINMAIL_HELMET : Material.IRON_HELMET);
                case 1 -> new ItemStack(rng.nextBoolean() ? Material.CHAINMAIL_CHESTPLATE : Material.IRON_CHESTPLATE);
                case 2 -> new ItemStack(rng.nextBoolean() ? Material.CHAINMAIL_LEGGINGS : Material.IRON_LEGGINGS);
                default -> new ItemStack(rng.nextBoolean() ? Material.CHAINMAIL_BOOTS : Material.IRON_BOOTS);
            };
            case EPIC -> switch (piece) {
                case 0 -> enchanted(Material.IRON_HELMET, Enchantment.PROTECTION, 1);
                case 1 -> enchanted(Material.IRON_CHESTPLATE, Enchantment.PROTECTION, 2);
                case 2 -> new ItemStack(Material.DIAMOND_LEGGINGS);
                default -> new ItemStack(Material.DIAMOND_BOOTS);
            };
            default -> switch (piece) {
                case 0 -> enchanted(Material.DIAMOND_HELMET, Enchantment.PROTECTION, 2);
                case 1 -> enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 2);
                case 2 -> enchanted(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 2);
                default -> enchanted(Material.NETHERITE_BOOTS, Enchantment.FEATHER_FALLING, 3);
            };
        };
    }

    private static ItemStack rollTool(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(5);
        return switch (tier) {
            case RARE -> switch (r) {
                case 0 -> new ItemStack(Material.STONE_PICKAXE);
                case 1 -> new ItemStack(Material.IRON_PICKAXE);
                case 2 -> new ItemStack(Material.IRON_SHOVEL);
                case 3 -> new ItemStack(Material.SHEARS);
                default -> new ItemStack(Material.SPYGLASS);
            };
            case EPIC -> switch (r) {
                case 0 -> enchanted(Material.IRON_PICKAXE, Enchantment.EFFICIENCY, 2);
                case 1 -> new ItemStack(Material.DIAMOND_PICKAXE);
                case 2 -> enchanted(Material.IRON_SHOVEL, Enchantment.EFFICIENCY, 2);
                case 3 -> enchanted(Material.SHEARS, Enchantment.EFFICIENCY, 2);
                default -> new ItemStack(Material.FLINT_AND_STEEL);
            };
            default -> switch (r) {
                case 0 -> enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 3);
                case 1 -> enchanted(Material.NETHERITE_PICKAXE, Enchantment.EFFICIENCY, 2);
                case 2 -> enchanted(Material.DIAMOND_SHOVEL, Enchantment.EFFICIENCY, 3);
                case 3 -> new ItemStack(Material.FISHING_ROD);
                default -> new ItemStack(Material.FLINT_AND_STEEL);
            };
        };
    }

    private static ItemStack rollTactic(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(100);
        if (r < 22) return new ItemStack(Material.ENDER_PEARL, rng.nextInt(1, 5));
        if (r < 38) {
            Material[] buckets = {Material.WATER_BUCKET, Material.LAVA_BUCKET, Material.MILK_BUCKET, Material.POWDER_SNOW_BUCKET};
            return new ItemStack(buckets[rng.nextInt(buckets.length)]);
        }
        if (r < 52) return new ItemStack(Material.TNT, rng.nextInt(1, tier == Tier.LEGENDARY ? 10 : 6));
        if (r < 64) return new ItemStack(Material.LADDER, rng.nextInt(4, 17));
        if (r < 74) return new ItemStack(Material.OAK_BOAT);
        if (r < 84) return new ItemStack(Material.COBWEB, rng.nextInt(1, 5));
        if (r < 94) return new ItemStack(Material.WIND_CHARGE, rng.nextInt(2, 7));
        return new ItemStack(Material.FLINT_AND_STEEL);
    }

    private static ItemStack rollMaterial(Tier tier, ThreadLocalRandom rng) {
        Material m = COMMON_MATERIALS[rng.nextInt(COMMON_MATERIALS.length)];
        int max = switch (tier) {
            case RARE -> 6;
            case EPIC -> 10;
            default -> 16;
        };
        if (tier == Tier.LEGENDARY && rng.nextInt(5) == 0) {
            return new ItemStack(Material.REDSTONE_BLOCK, rng.nextInt(1, 4));
        }
        return new ItemStack(m, rng.nextInt(1, max + 1));
    }

    private static ItemStack rollBlock(Tier tier, ThreadLocalRandom rng) {
        if (tier == Tier.LEGENDARY && rng.nextInt(6) == 0) {
            return new ItemStack(Material.OBSIDIAN, rng.nextInt(4, 13));
        }
        Material m = BUILDING_BLOCKS[rng.nextInt(BUILDING_BLOCKS.length)];
        return new ItemStack(m, rng.nextInt(16, 49));
    }

    private static ItemStack rollFood(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(100);
        if (r < (tier == Tier.LEGENDARY ? 28 : (tier == Tier.EPIC ? 18 : 12))) {
            return new ItemStack(Material.GOLDEN_APPLE, tier == Tier.LEGENDARY ? rng.nextInt(1, 4) : 1);
        }
        Material food = REGULAR_FOODS[rng.nextInt(REGULAR_FOODS.length)];
        int maxStack = Math.min(food.getMaxStackSize(), rng.nextInt(2, 9));
        return new ItemStack(food, Math.max(1, maxStack));
    }

    private static ItemStack rollAmmo(Tier tier, ThreadLocalRandom rng) {
        int r = rng.nextInt(10);
        if (r < 6) return new ItemStack(Material.ARROW, rng.nextInt(8, tier == Tier.LEGENDARY ? 33 : 21));
        if (r < 8) return new ItemStack(Material.SPECTRAL_ARROW, rng.nextInt(4, 13));
        return new ItemStack(Material.FIREWORK_ROCKET, rng.nextInt(2, 7));
    }

    private static ItemStack rollPotion(Tier tier, ThreadLocalRandom rng) {
        if (rng.nextInt(4) == 0) {
            return new ItemStack(Material.EXPERIENCE_BOTTLE, rng.nextInt(1, tier == Tier.RARE ? 9 : 17));
        }
        boolean lingering = rng.nextInt(6) == 0;
        ItemStack pot = new ItemStack(lingering ? Material.LINGERING_POTION : Material.SPLASH_POTION, 1);
        if (pot.getItemMeta() instanceof PotionMeta pm) {
            pm.setBasePotionType(SPLASH_POTIONS[rng.nextInt(SPLASH_POTIONS.length)]);
            pot.setItemMeta(pm);
        }
        return pot;
    }

    private static ItemStack appendTagsIfMissing(ItemStack item, Tier tier, Category cat) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        boolean hasTier = lore.stream().anyMatch(c -> {
            String s = PlainTextComponentSerializer.plainText().serialize(c);
            return s.contains("| 稀有") || s.contains("| 史诗") || s.contains("| 传说")
                || s.contains("| 神器") || s.contains("| 遗物") || s.contains("| 异色");
        });
        if (!hasTier) {
            TextColor tc = TextColor.fromHexString(tier.hex);
            lore.add(Component.text(tier.label, tc != null ? tc : tier.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            TextColor cc = TextColor.fromHexString(cat.tagHex);
            lore.add(Component.text(cat.tagLabel, cc != null ? cc : NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack appendLegacyTag(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.add(Component.text("LEGACY | 遗物", TextColor.color(0x00E5C7), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Weapon | 武器", TextColor.color(0xFF7A7A)).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack enchanted(Material mat, Enchantment ench, int level) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(ench, level, true);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
