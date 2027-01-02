package cn.rims.pubb;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * PUBB 四档战利品表引擎（RARE / EPIC / LEGENDARY / CAREPACKAGE）+ 逐抽升档（90:9:1 / 9:1）+ 地面撒点与空投箱。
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

    private final PubbItemSystem items;
    private final List<Location> placedBoxes = new ArrayList<>();

    public PubbLootEngine(PubbItemSystem items) {
        this.items = items;
    }

    public int placedBoxCount() {
        return placedBoxes.size();
    }

    public void clearPlacedBoxes() {
        for (Location loc : placedBoxes) {
            Block b = loc.getBlock();
            if (b.getState() instanceof ShulkerBox) {
                b.setType(Material.AIR, false);
            }
        }
        placedBoxes.clear();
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
        return placed;
    }

    /**
     * 在当前毒圈范围内空投一个红色空投补给箱。
     */
    public Location dropCarePackage(World world, double centerX, double centerZ, double radius) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double angle = rng.nextDouble(0, Math.PI * 2);
        double r = rng.nextDouble(0, Math.max(4.0, radius * 0.7));
        int x = Math.clamp((int) Math.round(centerX + Math.cos(angle) * r), -116, 116);
        int z = Math.clamp((int) Math.round(centerZ + Math.sin(angle) * r), -116, 116);
        int y = Math.clamp(world.getHighestBlockYAt(x, z) + 1, -40, 100);
        placeBox(world, x, y, z, Tier.CAREPACKAGE);

        Location loc = new Location(world, x + 0.5, y + 1.0, z + 0.5);
        world.spawnParticle(Particle.FIREWORK, loc, 40, 1.0, 2.0, 1.0, 0.1);
        world.playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 2.0f, 0.8f);
        Bukkit.broadcast(Component.text(
            String.format("[PUBB 空投] 空投补给箱已降落于 (%d, %d, %d)！", x, y, z),
            NamedTextColor.RED, TextDecoration.BOLD
        ));
        return loc;
    }

    private boolean placeBox(World world, int x, int y, int z, Tier tier) {
        Block block = world.getBlockAt(x, y, z);
        block.setType(tier.boxMaterial, false);
        if (block.getState() instanceof ShulkerBox box) {
            TextColor tc = TextColor.fromHexString(tier.hex);
            box.customName(Component.text(tier.label, tc != null ? tc : tier.color, TextDecoration.BOLD));
            // 必须先 update 提交自定义名称，再向最新 BlockState 填充战利品，否则快照 update 会把箱子覆写为空！
            box.update(true, false);
            if (block.getState() instanceof ShulkerBox liveBox) {
                fillLoot(liveBox.getInventory(), tier);
            }
            placedBoxes.add(block.getLocation());
            return true;
        }
        return false;
    }

    /**
     * 严格对齐原数据包抽数与逐抽升档规则：
     * RARE=14 抽 (90:9:1) / EPIC=16 抽 (9:1) / LEGENDARY=18 抽 / CAREPACKAGE=12 抽（保底 2 神器）。
     */
    private void fillLoot(Inventory inv, Tier baseTier) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int rolls = switch (baseTier) {
            case RARE -> 14;
            case EPIC -> 16;
            case LEGENDARY -> 18;
            case CAREPACKAGE -> 12;
        };

        List<Integer> slots = new ArrayList<>(inv.getSize());
        for (int s = 0; s < inv.getSize(); s++) slots.add(s);
        java.util.Collections.shuffle(slots, rng);

        int idx = 0;
        // 空投箱保底 2 件高阶神器
        if (baseTier == Tier.CAREPACKAGE) {
            for (int g = 0; g < 2 && idx < slots.size(); g++) {
                ItemStack art = PubbLootBridge.tryRollArtifact(Tier.CAREPACKAGE);
                if (art != null) {
                    inv.setItem(slots.get(idx++), art);
                }
            }
        }

        for (int i = idx; i < rolls && i < slots.size(); i++) {
            Tier effective = upgradeTier(baseTier, rng);
            ItemStack item = rollSingleItem(effective, rng);
            if (item != null) {
                inv.setItem(slots.get(i), appendTierTagIfMissing(item, effective));
            }
        }
    }

    private static ItemStack appendTierTagIfMissing(ItemStack item, Tier tier) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        boolean hasTag = lore.stream().anyMatch(c -> {
            String s = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c);
            return s.contains("| 稀有") || s.contains("| 史诗") || s.contains("| 传说") || s.contains("| 神器") || s.contains("| 遗物");
        });
        if (!hasTag) {
            TextColor tc = TextColor.fromHexString(tier.hex);
            lore.add(Component.text(tier.label, tc != null ? tc : tier.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            lore.add(categoryTag(item.getType()));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Component categoryTag(Material m) {
        String n = m.name();
        if (n.endsWith("_SWORD") || n.endsWith("_AXE") || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("TRIDENT") || n.equals("MACE")) {
            return Component.text("Weapon | 武器", TextColor.fromHexString("#FF7A7A")).decoration(TextDecoration.ITALIC, false);
        }
        if (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS") || n.equals("SHIELD") || n.equals("ELYTRA")) {
            return Component.text("Armor | 护甲", TextColor.fromHexString("#7AC7FF")).decoration(TextDecoration.ITALIC, false);
        }
        if (m.isEdible()) {
            return Component.text("Food | 食物", TextColor.fromHexString("#FFD27A")).decoration(TextDecoration.ITALIC, false);
        }
        if (n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.equals("SHEARS") || n.equals("COMPASS")) {
            return Component.text("Tool | 工具", TextColor.fromHexString("#8BE3B0")).decoration(TextDecoration.ITALIC, false);
        }
        return Component.text("Supply | 补给", TextColor.fromHexString("#C5B3FF")).decoration(TextDecoration.ITALIC, false);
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

    private ItemStack rollSingleItem(Tier tier, ThreadLocalRandom rng) {
        ItemStack artifact = PubbLootBridge.tryRollArtifact(tier);
        if (artifact != null) {
            return artifact;
        }
        int cat = rng.nextInt(10);
        return switch (cat) {
            case 0 -> switch (tier) { // 武器
                case RARE -> new ItemStack(Material.STONE_SWORD);
                case EPIC -> new ItemStack(Material.IRON_SWORD);
                case LEGENDARY -> enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 2);
                case CAREPACKAGE -> enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 3);
            };
            case 1 -> switch (tier) { // 护甲
                case RARE -> new ItemStack(Material.CHAINMAIL_CHESTPLATE);
                case EPIC -> new ItemStack(Material.IRON_CHESTPLATE);
                case LEGENDARY -> enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 2);
                case CAREPACKAGE -> enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 3);
            };
            case 2 -> switch (tier) { // 远程与弹药
                case RARE -> new ItemStack(Material.BOW);
                case EPIC -> new ItemStack(Material.CROSSBOW);
                case LEGENDARY -> enchanted(Material.BOW, Enchantment.POWER, 2);
                case CAREPACKAGE -> enchanted(Material.CROSSBOW, Enchantment.QUICK_CHARGE, 3);
            };
            case 3 -> new ItemStack(Material.ARROW, rng.nextInt(8, 25)); // 弹药
            case 4 -> { // 异色食物
                Material food = PubbItemSystem.BASE_FOODS.get(rng.nextInt(PubbItemSystem.BASE_FOODS.size()));
                PubbItemSystem.FoodVariant[] vars = PubbItemSystem.FoodVariant.values();
                yield items.createTintedFood(food, vars[rng.nextInt(vars.length)]);
            }
            case 5 -> new ItemStack(Material.GOLDEN_APPLE, tier == Tier.CAREPACKAGE ? 3 : 1); // 回复
            case 6 -> new ItemStack(Material.COBBLESTONE, rng.nextInt(16, 49)); // 方块
            case 7 -> new ItemStack(Material.ENDER_PEARL, rng.nextInt(1, 3)); // 战术
            case 8 -> { // 火箭筒 / 陷阱
                if (tier == Tier.LEGENDARY || tier == Tier.CAREPACKAGE) {
                    PubbItemSystem.RocketType[] r = PubbItemSystem.RocketType.values();
                    yield items.createRocket(r[rng.nextInt(r.length)]);
                } else {
                    PubbItemSystem.TrapType[] t = PubbItemSystem.TrapType.values();
                    yield items.createTrap(t[rng.nextInt(t.length)]);
                }
            }
            default -> { // 背包干扰 / 追踪指针
                if (rng.nextInt(3) == 0) {
                    yield items.createTracker();
                }
                PubbItemSystem.InterfereType[] inf = PubbItemSystem.InterfereType.values();
                yield items.createInterfere(inf[rng.nextInt(inf.length)]);
            }
        };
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
