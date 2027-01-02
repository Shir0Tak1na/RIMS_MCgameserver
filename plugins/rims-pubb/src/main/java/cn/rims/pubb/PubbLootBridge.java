package cn.rims.pubb;

import cn.rims.loot.RimsExtendedMechanics;
import cn.rims.loot.RimsLootPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

/**
 * 隔离的可选 RIMSLoot 桥接类：
 * 当服务端安装 RIMSLoot 时，将非原版物品（陷阱/无限物品/异色食物/干扰武器/火箭筒/追踪指针/神器）全部交由 RIMSLoot 统一托管；
 * 未安装 RIMSLoot 时，PUBB 仍可作为纯原版大逃杀独立运行。
 */
final class PubbLootBridge {
    private PubbLootBridge() {}

    private static RimsLootPlugin loot() {
        if (!Bukkit.getPluginManager().isPluginEnabled("RIMSLoot")) return null;
        return RimsLootPlugin.get();
    }

    static boolean isAvailable() {
        return loot() != null;
    }

    static void clearArenaTraps(String worldName) {
        RimsLootPlugin l = loot();
        if (l != null && l.extended() != null) {
            l.extended().clearWorldTraps(worldName);
        }
    }

    static String resolveCustomWeaponName(Player attacker, ItemStack item) {
        RimsLootPlugin l = loot();
        if (l == null || l.extended() == null) return null;
        return l.extended().resolveCustomWeaponName(attacker, item);
    }

    static ItemStack createRocket(String key) {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        try {
            return l.extended().createRocket(RimsExtendedMechanics.RocketType.valueOf(key.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static ItemStack createTrap(String key) {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        try {
            return l.extended().createTrap(RimsExtendedMechanics.TrapType.valueOf(key.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static ItemStack createInterfere(String key) {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        try {
            return l.extended().createInterfere(RimsExtendedMechanics.InterfereType.valueOf(key.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static ItemStack createInfinite(String key) {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        return l.extended().createInfiniteUtility(key);
    }

    static ItemStack createTracker() {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        return l.extended().createTracker();
    }

    static ItemStack rollCarePackageArtifact() {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        ItemStack rolled = l.rollPool("pubb_carepackage");
        return rolled != null ? rolled : l.rollPool("artifacts");
    }

    static int carePackageArtifactCount() {
        RimsLootPlugin l = loot();
        if (l == null) return 1;
        return Math.max(0, l.getConfig().getInt("pubb-carepackage-artifact-count", 1));
    }
}
