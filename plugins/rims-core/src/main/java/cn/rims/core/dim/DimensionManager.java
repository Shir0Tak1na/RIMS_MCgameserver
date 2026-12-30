package cn.rims.core.dim;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.Bukkit;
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
import java.util.Map;
import java.util.Random;

/**
 * 维度/世界管理器与撤离服务（已固定温带群系防海洋结冰、修复 autoSave 时机与 teleport 返回值）。
 */
public final class DimensionManager {
    private final RimsCorePlugin core;
    private final Map<String, ArenaWorldType> managedArenas = new LinkedHashMap<>();

    public DimensionManager(RimsCorePlugin core) {
        this.core = core;
    }

    public World ensureArenaWorld(String worldName, ArenaWorldType type) {
        World existing = Bukkit.getWorld(worldName);
        if (existing != null) {
            existing.setAutoSave(false);
            managedArenas.put(worldName, type);
            return existing;
        }
        WorldCreator creator = new WorldCreator(worldName)
            .environment(World.Environment.NORMAL)
            .generateStructures(false)
            .biomeProvider(new FixedTemperateBiomeProvider())
            .generator(type == ArenaWorldType.VOID ? new VoidChunkGenerator() : new OceanBedrockChunkGenerator());
        World created = creator.createWorld();
        if (created != null) {
            created.setAutoSave(false);
            managedArenas.put(worldName, type);
        }
        return created;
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
