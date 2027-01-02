package cn.rims.core.dim;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * 基于 Multiverse-Core 硬依赖的多世界管理器。
 * 所有 RIMS 场地世界均通过 Multiverse 创建/纳管，使用 RIMSCore 提供的无结冰温带海洋/纯虚空生成器。
 */
public final class DimensionManager {
    private final RimsCorePlugin core;
    private final Map<String, ArenaWorldType> managedArenas = new LinkedHashMap<>();

    public DimensionManager(RimsCorePlugin core) {
        this.core = core;
    }

    public static ChunkGenerator createGenerator(String id) {
        if (id != null && id.toLowerCase(Locale.ROOT).contains("void")) {
            return new VoidChunkGenerator();
        }
        return new OceanBedrockChunkGenerator();
    }

    public static BiomeProvider createBiomeProvider() {
        return new FixedTemperateBiomeProvider();
    }

    /**
     * 通过 Multiverse-Core 确保独立场地世界存在并已纳入 MV 管理（/mv list、/mv tp 可直接访问）。
     */
    public World ensureArenaWorld(String worldName, ArenaWorldType type) {
        String genId = (type == ArenaWorldType.VOID) ? "void" : "ocean_bedrock";
        World world = Bukkit.getWorld(worldName);

        if (world == null) {
            // 优先交由 Multiverse-Core 创建并登记到 worlds.yml
            String mvCmd = "mv create " + worldName + " normal -g RIMSCore:" + genId;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), mvCmd);
            world = Bukkit.getWorld(worldName);

            // 若磁盘已有旧世界目录导致 create 跳过，尝试 mv import
            if (world == null) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv import " + worldName + " normal -g RIMSCore:" + genId);
                world = Bukkit.getWorld(worldName);
            }

            // 最终兜底：防止 MV 异步/版本语法差异导致 null
            if (world == null) {
                WorldCreator creator = new WorldCreator(worldName)
                    .environment(World.Environment.NORMAL)
                    .generateStructures(false)
                    .biomeProvider(createBiomeProvider())
                    .generator(createGenerator(genId));
                world = creator.createWorld();
                if (world != null) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv import " + worldName + " normal -g RIMSCore:" + genId);
                }
            }
        }

        if (world != null) {
            world.setAutoSave(false);
            boolean firstAttach = !managedArenas.containsKey(worldName);
            managedArenas.put(worldName, type);
            applyArenaDefaults(world, firstAttach);
        }
        return world;
    }

    /**
     * 统一锁定所有 RIMS 场地世界默认规则：禁自然刷怪、锁定正午白天与晴天。
     * （SWON 灾害如酸雨/雷暴/尸潮等会在灾害触发期间按需临时修改天气或时间）
     */
    private void applyArenaDefaults(World world, boolean syncMultiverse) {
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.IMMEDIATE_RESPAWN, true);
        world.setTime(6000L);
        world.setStorm(false);
        world.setThundering(false);
        if (syncMultiverse) {
            String name = world.getName();
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv entity-spawn-config modify " + name + " monster set spawn false");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv entity-spawn-config modify " + name + " animal set spawn false");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv modify " + name + " set allow-weather false");
        }
    }

    public void forgetArenaWorld(String worldName) {
        managedArenas.remove(worldName);
    }

    public Map<String, ArenaWorldType> managedArenas() {
        return Collections.unmodifiableMap(managedArenas);
    }

    public Location lobbyLocation() {
        String worldName = core.getConfig().getString("lobby.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null && !Bukkit.getWorlds().isEmpty()) {
            world = Bukkit.getWorlds().getFirst();
        }
        double x = core.getConfig().getDouble("lobby.x", -361.0);
        double y = core.getConfig().getDouble("lobby.y", 92.0);
        double z = core.getConfig().getDouble("lobby.z", -307.0);
        float yaw = (float) core.getConfig().getDouble("lobby.yaw", 0.0);
        float pitch = (float) core.getConfig().getDouble("lobby.pitch", 0.0);
        return new Location(world, x, y, z, yaw, pitch);
    }

    public boolean sendToLobby(Player player) {
        Location lobby = lobbyLocation();
        if (lobby.getWorld() == null || player == null || !player.isOnline()) {
            return false;
        }
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        boolean ok = player.teleport(lobby);
        if (ok) {
            player.setRespawnLocation(lobby, true);
        }
        return ok;
    }

    public int evacuateWorld(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return 0;
        }
        int moved = 0;
        for (Player player : List.copyOf(world.getPlayers())) {
            if (sendToLobby(player)) {
                moved++;
            }
        }
        return moved;
    }

    public int evacuateAllArenas() {
        int total = 0;
        for (String worldName : List.copyOf(managedArenas.keySet())) {
            total += evacuateWorld(worldName);
        }
        return total;
    }

    private static final class FixedTemperateBiomeProvider extends BiomeProvider {
        @Override
        public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
            return Biome.PLAINS;
        }

        @Override
        public List<Biome> getBiomes(WorldInfo worldInfo) {
            return List.of(Biome.PLAINS);
        }
    }

    private static final class VoidChunkGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {}

        @Override
        public Location getFixedSpawnLocation(World world, Random random) {
            return new Location(world, 0.5, 65.0, 0.5);
        }
    }

    private static final class OceanBedrockChunkGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            int minY = worldInfo.getMinHeight();
            chunkData.setRegion(0, minY, 0, 16, minY + 1, 16, Material.BEDROCK);
            chunkData.setRegion(0, minY + 1, 0, 16, 64, 16, Material.WATER);
        }

        @Override
        public Location getFixedSpawnLocation(World world, Random random) {
            return new Location(world, 0.5, 66.0, 0.5);
        }
    }
}
