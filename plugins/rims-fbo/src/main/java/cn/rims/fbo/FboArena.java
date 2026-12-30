package cn.rims.fbo;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

/**
 * FBO 49x49 MapGen 擂台生成器（四柱竞技场 / 环形护城河 / 阶梯神庙）。
 * 顶面 y=64，站立 y=65，淘汰线 y=56。
 */
public final class FboArena {
    public static final String WORLD_NAME = "fbo_arena";
    public static final int HALF = 24;
    public static final int TOP_Y = 64;
    public static final int ELIM_Y = 56;

    public enum MapVariant {
        FOUR_PILLARS("四柱竞技场"),
        RING_MOAT("环形护城河"),
        STEPPED_TEMPLE("阶梯神庙");

        final String label;

        MapVariant(String label) {
            this.label = label;
        }
    }

    private MapVariant currentVariant = MapVariant.FOUR_PILLARS;

    public MapVariant currentVariant() {
        return currentVariant;
    }

    public void wipe(World world) {
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                for (int y = 55; y <= 95; y++) {
                    var b = world.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
        clearNonPlayers(world);
    }

    public void clearNonPlayers(World world) {
        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof Player)) {
                entity.remove();
            }
        }
    }

    public MapVariant generateRandom(World world) {
        wipe(world);
        MapVariant[] variants = MapVariant.values();
        this.currentVariant = variants[ThreadLocalRandom.current().nextInt(variants.length)];

        // 基础 49x49 平台（带四角 5x5 贯通缺口）
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                if (isCornerGap(x, z)) continue;
                if (currentVariant == MapVariant.RING_MOAT && isMoatGap(x, z)) continue;

                Material surface = ((x + z) & 1) == 0 ? Material.STONE_BRICKS : Material.POLISHED_ANDESITE;
                if (currentVariant == MapVariant.STEPPED_TEMPLE) {
                    surface = ((x + z) & 1) == 0 ? Material.SANDSTONE : Material.SMOOTH_SANDSTONE;
                }
                world.getBlockAt(x, TOP_Y, z).setType(surface, false);
                world.getBlockAt(x, TOP_Y - 1, z).setType(Material.DEEPSLATE, false);
            }
        }

        // 按变体加掩体结构
        switch (currentVariant) {
            case FOUR_PILLARS -> {
                int[] coords = {-10, 10};
                for (int cx : coords) {
                    for (int cz : coords) {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                world.getBlockAt(cx + dx, TOP_Y + 1, cz + dz).setType(Material.DEEPSLATE_BRICKS, false);
                                world.getBlockAt(cx + dx, TOP_Y + 2, cz + dz).setType(Material.DEEPSLATE_BRICKS, false);
                            }
                        }
                    }
                }
            }
            case RING_MOAT -> {
                // 中心 5x5 平台加 4 个小柱
                int[] coords = {-4, 4};
                for (int cx : coords) {
                    for (int cz : coords) {
                        world.getBlockAt(cx, TOP_Y + 1, cz).setType(Material.POLISHED_BLACKSTONE_BRICKS, false);
                        world.getBlockAt(cx, TOP_Y + 2, cz).setType(Material.POLISHED_BLACKSTONE_BRICKS, false);
                    }
                }
            }
            case STEPPED_TEMPLE -> {
                for (int x = -8; x <= 8; x++) {
                    for (int z = -8; z <= 8; z++) {
                        world.getBlockAt(x, TOP_Y + 1, z).setType(Material.CUT_SANDSTONE, false);
                    }
                }
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        world.getBlockAt(x, TOP_Y + 2, z).setType(Material.CHISELED_SANDSTONE, false);
                    }
                }
            }
        }
        return currentVariant;
    }

    public Location spawnPoint(World world, int index, int total) {
        double angle = (2.0 * Math.PI * index) / Math.max(1, total);
        double radius = 20.0;
        double x = Math.cos(angle) * radius;
        double z = Math.sin(angle) * radius;
        float yaw = (float) Math.toDegrees(Math.atan2(-x, z));
        return new Location(world, x, TOP_Y + 1.2, z, yaw, 0.0f);
    }

    private static boolean isCornerGap(int x, int z) {
        return Math.abs(x) >= HALF - 4 && Math.abs(z) >= HALF - 4;
    }

    private static boolean isMoatGap(int x, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r >= 10 && r <= 12) {
            return Math.abs(x) > 2 && Math.abs(z) > 2; // 留出四条 5 格宽的桥
        }
        return false;
    }
}
