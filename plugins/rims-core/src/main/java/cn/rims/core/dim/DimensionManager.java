package cn.rims.core.dim;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * 维度/世界管理器与撤离服务（对应 rims:dim）。
 */
public final class DimensionManager {
    private final RimsCorePlugin core;
    private final Map<String, ArenaWorldType> managedArenas = new LinkedHashMap<>();

    public DimensionManager(RimsCorePlugin core) {
        this.core = core;
    }

    /**
     * 确保指定名称的独立场地世界存在并已加载。
     */
    public World ensureArenaWorld(String worldName, ArenaWorldType type) {
        managedArenas.put(worldName, type);
        World existing = Bukkit.getWorld(worldName);
        if (existing != null) {
            return existing;
        }
        WorldCreator creator = new WorldCreator(worldName)
            .environment(World.Environment.NORMAL)
            .generateStructures(false)
            .generator(type == ArenaWorldType.VOID ? new VoidChunkGenerator() : new OceanBedrockChunkGenerator());
        World created = creator.createWorld();
        if (created != null) {
            created.setAutoSave(false);
        }
        return created;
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

    /**
     * 将玩家送回主世界等待区并同步重置个人重生点（对应 rims:dim/to_overworld）。
     */
    public void sendToLobby(Player player) {
        Location lobby = lobbyLocation();
        if (lobby.getWorld() == null) {
            return;
        }
        player.teleport(lobby);
        player.setRespawnLocation(lobby, true);
    }

    /**
     * 撤离指定场地世界中的所有在线玩家。
     */
    public int evacuateWorld(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return 0;
        }
        int moved = 0;
        for (Player player : world.getPlayers()) {
            sendToLobby(player);
            moved++;
        }
        return moved;
    }

    /**
     * 兜底撤离所有已注册场地世界里的玩家（对应 rims:dim/evacuate）。
     */
    public int evacuateAllArenas() {
        int total = 0;
        for (String worldName : managedArenas.keySet()) {
            total += evacuateWorld(worldName);
        }
        return total;
    }

    private static final class VoidChunkGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            // 纯虚空，不生成任何方块
        }
    }

    private static final class OceanBedrockChunkGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            int minY = worldInfo.getMinHeight(); // 通常为 -64
            chunkData.setRegion(0, minY, 0, 16, minY + 1, 16, Material.BEDROCK);
            chunkData.setRegion(0, minY + 1, 0, 16, 64, 16, Material.WATER);
        }
    }
}
