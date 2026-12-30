package cn.rims.swon;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 天弃之子独立场地管理（swon_arena，中心 120,120，范围 60..180，地表 y≈100，含 20 个随机物资木桶）。
 */
public final class SwonArena {
    public static final String WORLD_NAME = "swon_arena";
    public static final int CENTER = 120;
    public static final int HALF_SIZE = 56;
    public static final int GROUND_Y = 100;

    private boolean ready = false;
    private boolean dirty = true;

    public boolean isReady() {
        return ready && !dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void build(World world) {
        ready = false;
        // 清空非玩家实体
        for (Entity e : world.getEntities()) {
            if (!(e instanceof Player)) {
                e.remove();
            }
        }

        int min = CENTER - HALF_SIZE;
        int max = CENTER + HALF_SIZE;
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        // 生成多样地形平台（地基 y=65..99 + 多变地表 y=100..104 + 顶部清空）
        for (int x = min; x <= max; x++) {
            for (int z = min; z <= max; z++) {
                // 清空上方残留（彻底覆盖 FLOOD 上限 y=159）
                for (int y = GROUND_Y + 6; y <= GROUND_Y + 66; y++) {
                    Block b = world.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
                }

                // 起伏高度
                double wave = Math.sin(x * 0.08) * Math.cos(z * 0.08) * 2.5 + Math.sin((x + z) * 0.05) * 1.5;
                int topY = GROUND_Y + (int) Math.round(wave);

                world.getBlockAt(x, 65, z).setType(Material.BEDROCK, false);
                for (int y = 66; y <= 90; y++) {
                    world.getBlockAt(x, y, z).setType(Material.DEEPSLATE, false);
                }
                for (int y = 91; y <= topY - 2; y++) {
                    world.getBlockAt(x, y, z).setType(Material.STONE, false);
                }
                world.getBlockAt(x, topY - 1, z).setType(Material.DIRT, false);
                Material surface = (topY >= GROUND_Y + 2) ? Material.STONE_BRICKS
                    : (topY <= GROUND_Y - 2 ? Material.SAND : Material.GRASS_BLOCK);
                world.getBlockAt(x, topY, z).setType(surface, false);

                for (int y = topY + 1; y <= GROUND_Y + 5; y++) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
            }
        }

        // 点缀一些小型掩体柱/遮蔽屋顶（给死星镭射/酸雨/冰雹提供掩体博弈！）
        for (int i = 0; i < 18; i++) {
            int cx = rng.nextInt(min + 6, max - 6);
            int cz = rng.nextInt(min + 6, max - 6);
            int base = world.getHighestBlockYAt(cx, cz) + 1;
            for (int y = base; y < base + 4; y++) {
                world.getBlockAt(cx - 1, y, cz - 1).setType(Material.OAK_LOG, false);
                world.getBlockAt(cx + 1, y, cz + 1).setType(Material.OAK_LOG, false);
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    world.getBlockAt(cx + dx, base + 4, cz + dz).setType(Material.COBBLESTONE_SLAB, false);
                }
            }
        }

        // 撒 20 个物资木桶（按 10:5:2 品质权重填充）
        spawnLootBarrels(world, 20);

        world.getWorldBorder().setCenter(CENTER + 0.5, CENTER + 0.5);
        world.getWorldBorder().setSize(HALF_SIZE * 2.0);
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(6000L);

        ready = true;
        dirty = false;
    }

    private void spawnLootBarrels(World world, int count) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int min = CENTER - HALF_SIZE + 4;
        int max = CENTER + HALF_SIZE - 4;

        for (int i = 0; i < count; i++) {
            int x = rng.nextInt(min, max);
            int z = rng.nextInt(min, max);
            int y = world.getHighestBlockYAt(x, z) + 1;
            Block block = world.getBlockAt(x, y, z);
            block.setType(Material.BARREL, false);
            if (block.getState() instanceof Barrel barrel) {
                fillSwonBarrel(barrel.getInventory(), rng);
            }
        }
    }

    private void fillSwonBarrel(Inventory inv, ThreadLocalRandom rng) {
        int roll = rng.nextInt(17); // 10 rare : 5 epic : 2 legendary
        if (roll < 10) {
            inv.addItem(new ItemStack(Material.STONE_SWORD), new ItemStack(Material.COOKED_BEEF, 4),
                new ItemStack(Material.COBBLESTONE, 16), new ItemStack(Material.LEATHER_CHESTPLATE));
        } else if (roll < 15) {
            inv.addItem(new ItemStack(Material.IRON_SWORD), new ItemStack(Material.BOW),
                new ItemStack(Material.ARROW, 12), new ItemStack(Material.IRON_CHESTPLATE),
                new ItemStack(Material.GOLDEN_APPLE, 1), new ItemStack(Material.WATER_BUCKET));
        } else {
            inv.addItem(new ItemStack(Material.DIAMOND_SWORD), new ItemStack(Material.DIAMOND_HELMET),
                new ItemStack(Material.GOLDEN_APPLE, 2), new ItemStack(Material.ENDER_PEARL, 2),
                new ItemStack(Material.TOTEM_OF_UNDYING, 1));
        }
    }

    public Location dropLocation(World world) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double x = CENTER + rng.nextDouble(-20.0, 20.0);
        double z = CENTER + rng.nextDouble(-20.0, 20.0);
        return new Location(world, x, GROUND_Y + 45.0, z);
    }

    public Location centerSurface(World world) {
        int y = world.getHighestBlockYAt(CENTER, CENTER) + 1;
        return new Location(world, CENTER + 0.5, Math.max(GROUND_Y + 1, y), CENTER + 0.5);
    }
}
