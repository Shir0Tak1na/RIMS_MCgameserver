package cn.rims.core.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用背包 Kit 序列化工具：将玩家当前背包/护甲/副手保存到 config.yml 并支持回放。
 */
public final class KitStorage {
    private KitStorage() {}

    public static void saveFromPlayer(FileConfiguration cfg, String basePath, Player player) {
        PlayerInventory inv = player.getInventory();
        cfg.set(basePath + ".enabled", true);
        cfg.set(basePath + ".contents", toList(inv.getStorageContents()));
        cfg.set(basePath + ".armor", toList(inv.getArmorContents()));
        cfg.set(basePath + ".offhand", cloneOrAir(inv.getItemInOffHand()));
    }

    public static boolean hasCustomKit(FileConfiguration cfg, String basePath) {
        return cfg.getBoolean(basePath + ".enabled", false) && cfg.isList(basePath + ".contents");
    }

    public static boolean applyToPlayer(FileConfiguration cfg, String basePath, Player player) {
        if (!hasCustomKit(cfg, basePath)) {
            return false;
        }
        PlayerInventory inv = player.getInventory();
        inv.clear();
        ItemStack[] contents = fromList(cfg.getList(basePath + ".contents"), 36);
        ItemStack[] armor = fromList(cfg.getList(basePath + ".armor"), 4);
        ItemStack offhand = cfg.getItemStack(basePath + ".offhand");

        inv.setStorageContents(contents);
        inv.setArmorContents(armor);
        inv.setItemInOffHand(offhand == null ? new ItemStack(Material.AIR) : offhand.clone());
        return true;
    }

    public static void clearKit(FileConfiguration cfg, String basePath) {
        cfg.set(basePath + ".enabled", false);
        cfg.set(basePath + ".contents", null);
        cfg.set(basePath + ".armor", null);
        cfg.set(basePath + ".offhand", null);
    }

    private static List<ItemStack> toList(ItemStack[] items) {
        List<ItemStack> list = new ArrayList<>(items.length);
        for (ItemStack item : items) {
            list.add(cloneOrAir(item));
        }
        return list;
    }

    private static ItemStack[] fromList(List<?> raw, int expectedSize) {
        ItemStack[] arr = new ItemStack[expectedSize];
        if (raw == null) return arr;
        for (int i = 0; i < Math.min(expectedSize, raw.size()); i++) {
            Object obj = raw.get(i);
            if (obj instanceof ItemStack item && item.getType() != Material.AIR) {
                arr[i] = item.clone();
            }
        }
        return arr;
    }

    private static ItemStack cloneOrAir(ItemStack item) {
        return (item == null || item.getType() == Material.AIR) ? new ItemStack(Material.AIR) : item.clone();
    }
}
