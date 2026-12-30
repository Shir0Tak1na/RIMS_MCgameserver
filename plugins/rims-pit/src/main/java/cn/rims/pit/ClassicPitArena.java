package cn.rims.pit;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 经典天坑地图（5 层环形平台 + 外墙 + 中心徽记，边界 114）。
 */
public final class ClassicPitArena {
    public static final String WORLD_NAME = "pit_arena";
    public static final int RADIUS = 57;
    public static final int FLOOR_Y = -10;

    public void build(World world) {
        // 清理管理区核心空间
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int distSq = x * x + z * z;
                if (distSq > RADIUS * RADIUS) {
                    continue;
                }
                int r = (int) Math.sqrt(distSq);

                // 底层基岩防止穿底
                world.getBlockAt(x, FLOOR_Y - 1, z).setType(Material.BEDROCK, false);

                // 5 层阶梯环形平台
                int topY;
                Material surface;
                if (r <= 14) {
                    topY = FLOOR_Y;
                    surface = (r <= 3) ? Material.GOLD_BLOCK : Material.DEEPSLATE_TILES;
                } else if (r <= 25) {
                    topY = FLOOR_Y + 2;
                    surface = Material.POLISHED_DEEPSLATE;
                } else if (r <= 36) {
                    topY = FLOOR_Y + 4;
                    surface = Material.STONE_BRICKS;
                } else if (r <= 47) {
                    topY = FLOOR_Y + 6;
                    surface = Material.SMOOTH_STONE;
                } else if (r <= 55) {
                    topY = 0;
                    surface = Material.POLISHED_ANDESITE;
                } else {
                    topY = 6;
                    surface = Material.POLISHED_BLACKSTONE;
                }

                for (int y = FLOOR_Y; y <= topY; y++) {
                    Material mat = (y == topY) ? surface : Material.STONE;
                    world.getBlockAt(x, y, z).setType(mat, false);
                }
                for (int y = topY + 1; y <= 14; y++) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
            }
        }

        world.getWorldBorder().setCenter(0.0, 0.0);
        world.getWorldBorder().setSize(RADIUS * 2.0);
    }

    public Location randomSpawn(World world) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double angle = rng.nextDouble(0, Math.PI * 2);
        double dist = rng.nextDouble(2.0, 10.0);
        double x = Math.cos(angle) * dist;
        double z = Math.sin(angle) * dist;
        return new Location(world, x, FLOOR_Y + 1.2, z);
    }
}
