package cn.rims.pubb;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
        RARE(Material.LIGHT_BLUE_SHULKER_BOX, NamedTextColor.AQUA, "稀有"),
        EPIC(Material.PURPLE_SHULKER_BOX, NamedTextColor.LIGHT_PURPLE, "史诗"),
        LEGENDARY(Material.YELLOW_SHULKER_BOX, NamedTextColor.GOLD, "传说"),
        CAREPACKAGE(Material.RED_SHULKER_BOX, NamedTextColor.RED, "空投补给");

        public final Material boxMaterial;
        public final NamedTextColor color;
        public final String label;

        Tier(Material boxMaterial, NamedTextColor color, String label) {
            this.boxMaterial = boxMaterial;
            this.color = color;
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
                if (y < 66 || y > 240) continue;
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
        int y = Math.clamp(world.getHighestBlockYAt(x, z) + 1, 66, 240);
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
            fillLoot(box.getInventory(), tier);
            placedBoxes.add(block.getLocation());
            return true;
        }
        return false;
    }

    /**
     * 按逐抽升档规则填充箱子（RARE 90:9:1 / EPIC 9:1 / LEGENDARY & CAREPACKAGE 固定）。
     */
    private void fillLoot(Inventory inv, Tier baseTier) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int rolls = switch (baseTier) {
            case RARE -> 4;
            case EPIC -> 5;
            case LEGENDARY -> 6;
            case CAREPACKAGE -> 8;
        };

        List<Integer> slots = new ArrayList<>(inv.getSize());
        for (int s = 0; s < inv.getSize(); s++) slots.add(s);
        java.util.Collections.shuffle(slots, rng);

        for (int i = 0; i < rolls && i < slots.size(); i++) {
            Tier effective = upgradeTier(baseTier, rng);
            ItemStack item = rollSingleItem(effective, rng);
            inv.setItem(slots.get(i), item);
        }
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
