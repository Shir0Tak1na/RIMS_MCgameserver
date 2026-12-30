package cn.rims.core.structure;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.plugin.Plugin;
import org.bukkit.structure.Structure;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通用 .nbt 结构模板加载与粘贴服务（基于 Paper 原生 StructureManager API）。
 * 供 rims-bridge (5 结构)、rims-duel (5 结构)、rims-pubb (31 结构) 复用。
 */
public final class StructureService {
    private final Map<String, Structure> cache = new ConcurrentHashMap<>();

    public Structure loadFromResource(Plugin owner, String resourcePath) throws IOException {
        String cacheKey = owner.getName() + ":" + resourcePath;
        Structure cached = cache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try (InputStream in = owner.getResource(resourcePath)) {
            if (in == null) {
                throw new IOException("Structure resource not found: " + resourcePath);
            }
            Structure structure = Bukkit.getStructureManager().loadStructure(in);
            cache.put(cacheKey, structure);
            return structure;
        }
    }

    public boolean place(Plugin owner, String resourcePath, Location origin, StructureRotation rotation, Mirror mirror, boolean includeEntities) {
        if (owner == null || resourcePath == null || origin == null || origin.getWorld() == null) {
            return false;
        }
        try {
            Structure structure = loadFromResource(owner, resourcePath);
            structure.place(origin, includeEntities, rotation, mirror, 0, 1.0f, java.util.concurrent.ThreadLocalRandom.current());
            return true;
        } catch (Exception e) {
            owner.getLogger().severe("Failed to place structure " + resourcePath + ": " + e.getMessage());
            return false;
        }
    }

    public boolean place(Plugin owner, String resourcePath, Location origin) {
        return place(owner, resourcePath, origin, StructureRotation.NONE, Mirror.NONE, true);
    }

    public void clearCache() {
        cache.clear();
    }
}
