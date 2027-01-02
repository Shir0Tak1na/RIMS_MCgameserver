package cn.rims.duel;

import cn.rims.loot.RimsLootPlugin;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

/**
 * 隔离的可选 RIMSLoot 桥接类：当服务端安装 RIMSLoot 时为 Duel Crossbow 提供诸葛连弩与筑墙砖。
 */
final class DuelLootBridge {
    private DuelLootBridge() {}

    static ItemStack createArtifact(String id) {
        if (!Bukkit.getPluginManager().isPluginEnabled("RIMSLoot")) {
            return null;
        }
        RimsLootPlugin loot = RimsLootPlugin.get();
        return loot == null ? null : loot.createItem(id);
    }
}
