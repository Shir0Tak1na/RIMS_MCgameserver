package cn.rims.duel;

import cn.rims.core.structure.StructureService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Duel 竞技场池（基础竞技场 / river1）与 Sumo 专用池（八角悬浮台 / cake）。
 */
public final class DuelArena {
    public static final String WORLD_NAME = "duel_arena";
    public static final int BASE_Y = 64;

    public enum MapId {
        BASIC_ARENA(1, "基础竞技场", false),
        OCTAGON_SUMO(2, "八角悬浮台", true),
        RIVER1(3, "River1 河谷", false),
        CAKE(4, "Cake 蛋糕台", true);

        final int id;
        final String label;
        final boolean sumo;

        MapId(int id, String label, boolean sumo) {
            this.id = id;
            this.label = label;
            this.sumo = sumo;
        }
    }

    private MapId lastArenaMap;
    private MapId lastSumoMap;
    private MapId currentMap = MapId.BASIC_ARENA;

    public MapId currentMap() {
        return currentMap;
    }

    public MapId pickNextMap(boolean sumo) {
        MapId[] pool = sumo
            ? new MapId[]{MapId.OCTAGON_SUMO, MapId.CAKE}
            : new MapId[]{MapId.BASIC_ARENA, MapId.RIVER1};
        MapId last = sumo ? lastSumoMap : lastArenaMap;
        MapId chosen = pool[ThreadLocalRandom.current().nextInt(pool.length)];
        if (pool.length > 1 && chosen == last) {
            chosen = pool[0] == last ? pool[1] : pool[0];
        }
        if (sumo) lastSumoMap = chosen;
        else lastArenaMap = chosen;
        this.currentMap = chosen;
        return chosen;
    }

    public void build(Plugin owner, StructureService structures, World world, MapId map) {
        this.currentMap = map;
        clear(world);
        switch (map) {
            case BASIC_ARENA -> buildBasicArena(world);
            case OCTAGON_SUMO -> buildOctagonSumo(world);
            case CAKE -> {
                if (!structures.place(owner, "structures/cake.nbt", new Location(world, -24, 60, -24))) {
                    buildOctagonSumo(world);
                }
            }
            case RIVER1 -> {
                boolean ok = structures.place(owner, "structures/river1_nw.nbt", new Location(world, -48, 60, -48))
                    && structures.place(owner, "structures/river1_ne.nbt", new Location(world, 0, 60, -48))
                    && structures.place(owner, "structures/river1_sw.nbt", new Location(world, -48, 60, 0))
                    && structures.place(owner, "structures/river1_se.nbt", new Location(world, 0, 60, 0));
                if (!ok) {
                    buildBasicArena(world);
                }
            }
        }
    }

    public void clear(World world) {
        for (int x = -48; x <= 48; x++) {
            for (int z = -48; z <= 48; z++) {
                for (int y = 58; y <= 96; y++) {
                    var b = world.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
        for (Entity e : world.getEntities()) {
            if (!(e instanceof Player)) {
                e.remove();
            }
        }
    }

    private void buildBasicArena(World world) {
        for (int x = -24; x <= 24; x++) {
            for (int z = -24; z <= 24; z++) {
                boolean border = Math.abs(x) == 24 || Math.abs(z) == 24;
                Material floor = ((x + z) & 1) == 0 ? Material.SMOOTH_STONE : Material.STONE_BRICKS;
                world.getBlockAt(x, BASE_Y, z).setType(floor, false);
                if (border) {
                    for (int y = BASE_Y + 1; y <= BASE_Y + 20; y++) {
                        world.getBlockAt(x, y, z).setType(Material.BARRIER, false);
                    }
                }
            }
        }
    }

    private void buildOctagonSumo(World world) {
        int r = 8;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (Math.abs(x) + Math.abs(z) <= r + 3) {
                    Material m = ((x + z) & 1) == 0 ? Material.RED_CONCRETE : Material.WHITE_CONCRETE;
                    world.getBlockAt(x, BASE_Y, z).setType(m, false);
                }
            }
        }
    }

    public Location spawnA(World world, boolean sumo) {
        return switch (currentMap) {
            case RIVER1 -> new Location(world, -36.5, 66.0, -37.5, -45.0f, 0.0f);
            case CAKE -> new Location(world, -6.5, 70.0, -0.5, -90.0f, 0.0f);
            default -> {
                double dist = sumo ? 5.5 : 16.5;
                yield new Location(world, 0.5, BASE_Y + 1.2, -dist, 0.0f, 0.0f);
            }
        };
    }

    public Location spawnB(World world, boolean sumo) {
        return switch (currentMap) {
            case RIVER1 -> new Location(world, 36.5, 66.0, 37.5, 135.0f, 0.0f);
            case CAKE -> new Location(world, 6.5, 70.0, 0.5, 90.0f, 0.0f);
            default -> {
                double dist = sumo ? 5.5 : 16.5;
                yield new Location(world, 0.5, BASE_Y + 1.2, dist, 180.0f, 0.0f);
            }
        };
    }

    public Location spectatorSpawn(World world) {
        if (currentMap == MapId.RIVER1) {
            return new Location(world, 0.5, 85.0, 0.5, 0.0f, 90.0f);
        }
        return new Location(world, 0.5, BASE_Y + 14.0, 0.5, 0.0f, 60.0f);
    }
}
