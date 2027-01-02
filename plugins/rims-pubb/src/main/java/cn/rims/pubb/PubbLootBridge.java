package cn.rims.pubb;

import cn.rims.loot.RimsLootPlugin;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 隔离的可选 RIMSLoot 桥接类：当服务端安装 RIMSLoot 时按品质概率从对应神器战利品池抽取特色武器。
 */
final class PubbLootBridge {
    private PubbLootBridge() {}

    static ItemStack tryRollArtifact(PubbLootEngine.Tier tier) {
        if (!Bukkit.getPluginManager().isPluginEnabled("RIMSLoot")) {
            return null;
        }
        RimsLootPlugin loot = RimsLootPlugin.get();
        if (loot == null) return null;

        String tierKey = tier.name().toLowerCase(Locale.ROOT);
        int defaultChance = switch (tier) {
            case RARE -> 8;
            case EPIC -> 18;
            case LEGENDARY -> 35;
            case CAREPACKAGE -> 60;
        };
        int chance = loot.getConfig().getInt("pubb-artifact-chance-percent." + tierKey, defaultChance);
        if (chance <= 0 || ThreadLocalRandom.current().nextInt(100) >= chance) {
            return null;
        }
        return loot.rollPool("pubb_" + tierKey);
    }
}
