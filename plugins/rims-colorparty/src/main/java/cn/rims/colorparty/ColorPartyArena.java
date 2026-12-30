package cn.rims.colorparty;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 色盲派对 60x60 棋盘管理器（20x20 个 3x3 单元，y=200）。
 */
public final class ColorPartyArena {
    public static final String WORLD_NAME = "colorparty_arena";
    public static final int BASE_X = -30;
    public static final int BASE_Z = -30;
    public static final int FLOOR_Y = 200;
    public static final int GRID_SIZE = 20;
    public static final int CELL_SIZE = 3;

    private final List<ColorTile> presentTiles = new ArrayList<>();
    private boolean built = false;

    public boolean isBuilt() {
        return built;
    }

    /**
     * 按当前 clump 边长（4 -> 3 -> 2 -> 1）生成一张 60x60 棋盘。
     */
    public void generate(World world, int clumpSize) {
        int clump = Math.max(1, clumpSize);
        ColorTile[] all = ColorTile.values();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        Set<ColorTile> used = new LinkedHashSet<>();

        for (int gx = 0; gx < GRID_SIZE; gx += clump) {
            for (int gz = 0; gz < GRID_SIZE; gz += clump) {
                ColorTile tile = all[rng.nextInt(all.length)];
                used.add(tile);
                int maxGx = Math.min(GRID_SIZE, gx + clump);
                int maxGz = Math.min(GRID_SIZE, gz + clump);
                int x1 = BASE_X + gx * CELL_SIZE;
                int z1 = BASE_Z + gz * CELL_SIZE;
                int x2 = BASE_X + maxGx * CELL_SIZE - 1;
                int z2 = BASE_Z + maxGz * CELL_SIZE - 1;

                for (int x = x1; x <= x2; x++) {
                    for (int z = z1; z <= z2; z++) {
                        world.getBlockAt(x, FLOOR_Y, z).setType(tile.material(), false);
                    }
                }
            }
        }
        presentTiles.clear();
        presentTiles.addAll(used);
        built = true;
    }

    /**
     * 从当前棋盘实际存在的色块中随机抽取目标色块。
     */
    public ColorTile pickTarget() {
        if (presentTiles.isEmpty()) {
            ColorTile[] all = ColorTile.values();
            return all[ThreadLocalRandom.current().nextInt(all.length)];
        }
        return presentTiles.get(ThreadLocalRandom.current().nextInt(presentTiles.size()));
    }

    /**
     * 坍塌：仅保留目标颜色方块，其余全部清除为空气。
     */
    public void collapseExcept(World world, ColorTile target) {
        Material keep = target.material();
        int maxX = BASE_X + GRID_SIZE * CELL_SIZE - 1;
        int maxZ = BASE_Z + GRID_SIZE * CELL_SIZE - 1;
        for (int x = BASE_X; x <= maxX; x++) {
            for (int z = BASE_Z; z <= maxZ; z++) {
                var block = world.getBlockAt(x, FLOOR_Y, z);
                if (block.getType() != keep) {
                    block.setType(Material.AIR, false);
                }
            }
        }
    }

    /**
     * 清理棋盘。
     */
    public void clear(World world) {
        int maxX = BASE_X + GRID_SIZE * CELL_SIZE - 1;
        int maxZ = BASE_Z + GRID_SIZE * CELL_SIZE - 1;
        for (int x = BASE_X; x <= maxX; x++) {
            for (int z = BASE_Z; z <= maxZ; z++) {
                world.getBlockAt(x, FLOOR_Y, z).setType(Material.AIR, false);
            }
        }
        presentTiles.clear();
        built = false;
    }

    public Location randomSpawnLocation(World world) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double x = rng.nextInt(-28, 27) + 0.5;
        double z = rng.nextInt(-28, 28) + 0.5;
        return new Location(world, x, FLOOR_Y + 1.0, z);
    }
}
