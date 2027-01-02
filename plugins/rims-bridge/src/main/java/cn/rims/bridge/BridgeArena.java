package cn.rims.bridge;

import cn.rims.core.structure.StructureService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 战桥 113 格五段结构拼接场地管理器（对应 bridge:arena）。
 */
public final class BridgeArena {
    public static final String WORLD_NAME = "bridge_arena";

    private boolean ready = false;

    public boolean isReady() {
        return ready;
    }

    public boolean build(Plugin owner, StructureService structures, World world) {
        ready = false;
        clearRegion(world);

        boolean ok = structures.place(owner, "structures/redbase.nbt", new Location(world, -18, 64, -56))
            && structures.place(owner, "structures/redbridge.nbt", new Location(world, 0, 80, -22))
            && structures.place(owner, "structures/midconnector.nbt", new Location(world, 0, 80, -2))
            && structures.place(owner, "structures/bluebridge.nbt", new Location(world, 0, 80, 3))
            && structures.place(owner, "structures/bluebase.nbt", new Location(world, -17, 63, 23));

        ready = ok;
        return ok;
    }

    public void clearRegion(World world) {
        for (int x = -20; x <= 20; x++) {
            for (int z = -58; z <= 58; z++) {
                // 还原海平面 y=63 水层，避免清场把场地正下方水面削低一格
                var waterBlock = world.getBlockAt(x, 63, z);
                if (waterBlock.getType() != Material.WATER) {
                    waterBlock.setType(Material.WATER, false);
                }
                for (int y = 64; y <= 120; y++) {
                    var b = world.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof Player)) {
                entity.remove();
            }
        }
    }

    public Location redSpawn(World world) {
        return new Location(world, 0.5, 86.0, -27.5, 0.0f, 0.0f);
    }

    public Location blueSpawn(World world) {
        return new Location(world, 0.5, 86.0, 28.5, 180.0f, 0.0f);
    }

    public Location spectatorSpawn(World world) {
        return new Location(world, 0.5, 140.0, 0.5, 0.0f, 90.0f);
    }

    /** 蓝队进攻目标：红方洞口 x -1..1 / y 81..84 / z -40..-38 */
    public boolean isInRedGoal(Location loc) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        return x >= -1 && x <= 1 && y >= 81 && y <= 84 && z >= -40 && z <= -38;
    }

    /** 红队进攻目标：蓝方洞口 x -1..1 / y 81..84 / z 38..40 */
    public boolean isInBlueGoal(Location loc) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        return x >= -1 && x <= 1 && y >= 81 && y <= 84 && z >= 38 && z <= 40;
    }
}
