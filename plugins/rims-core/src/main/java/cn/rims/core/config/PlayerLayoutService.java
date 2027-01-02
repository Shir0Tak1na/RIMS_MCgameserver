package cn.rims.core.config;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家个人物品栏顺序布局服务（对应 rims:layout）：
 * 持久化保存到 plugins/RIMSCore/layouts.yml，支持 Duel 各模式与 FBO 的个人快捷栏排布。
 */
public final class PlayerLayoutService {
    private final RimsCorePlugin core;
    private final File file;
    // UUID -> layoutKey -> (itemKey -> slot 0..8)
    private final Map<UUID, Map<String, Map<String, Integer>>> cache = new ConcurrentHashMap<>();

    public PlayerLayoutService(RimsCorePlugin core) {
        this.core = core;
        this.file = new File(core.getDataFolder(), "layouts.yml");
        load();
    }

    public int slotOf(UUID playerId, String layoutKey, String itemKey, int defaultSlot) {
        Map<String, Map<String, Integer>> byLayout = cache.get(playerId);
        if (byLayout == null) return defaultSlot;
        Map<String, Integer> slots = byLayout.get(layoutKey.toLowerCase(Locale.ROOT));
        if (slots == null) return defaultSlot;
        return slots.getOrDefault(itemKey.toLowerCase(Locale.ROOT), defaultSlot);
    }

    public void setLayout(UUID playerId, String layoutKey, Map<String, Integer> itemSlots) {
        Map<String, Integer> clean = new HashMap<>();
        for (var e : itemSlots.entrySet()) {
            int s = Math.clamp(e.getValue(), 0, 8);
            clean.put(e.getKey().toLowerCase(Locale.ROOT), s);
        }
        cache.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
            .put(layoutKey.toLowerCase(Locale.ROOT), clean);
        save();
    }

    public void resetLayout(UUID playerId, String layoutKey) {
        Map<String, Map<String, Integer>> byLayout = cache.get(playerId);
        if (byLayout != null) {
            byLayout.remove(layoutKey.toLowerCase(Locale.ROOT));
            save();
        }
    }

    /**
     * 按玩家个人布局放置物品到快捷栏（若目标槽位已被占用则自动退化为 addItem，绝不吞物品）。
     */
    public void placeItem(Player player, String layoutKey, String itemKey, int defaultSlot, ItemStack item) {
        if (player == null || item == null) return;
        int slot = Math.clamp(slotOf(player.getUniqueId(), layoutKey, itemKey, defaultSlot), 0, 8);
        PlayerInventory inv = player.getInventory();
        ItemStack existing = inv.getItem(slot);
        if (existing == null || existing.getType().isAir()) {
            inv.setItem(slot, item);
        } else {
            inv.addItem(item);
        }
    }

    public void load() {
        cache.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String uuidStr : yml.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(uuidStr);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            ConfigurationSection pSec = yml.getConfigurationSection(uuidStr);
            if (pSec == null) continue;
            Map<String, Map<String, Integer>> byLayout = new ConcurrentHashMap<>();
            for (String layoutKey : pSec.getKeys(false)) {
                ConfigurationSection lSec = pSec.getConfigurationSection(layoutKey);
                if (lSec == null) continue;
                Map<String, Integer> slots = new HashMap<>();
                for (String itemKey : lSec.getKeys(false)) {
                    slots.put(itemKey.toLowerCase(Locale.ROOT), Math.clamp(lSec.getInt(itemKey, 0), 0, 8));
                }
                byLayout.put(layoutKey.toLowerCase(Locale.ROOT), slots);
            }
            cache.put(uuid, byLayout);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (var pe : cache.entrySet()) {
            String u = pe.getKey().toString();
            for (var le : pe.getValue().entrySet()) {
                for (var ie : le.getValue().entrySet()) {
                    yml.set(u + "." + le.getKey() + "." + ie.getKey(), ie.getValue());
                }
            }
        }
        try {
            core.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            core.getLogger().warning("保存 layouts.yml 失败: " + ex.getMessage());
        }
    }
}
