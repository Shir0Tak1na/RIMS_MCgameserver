package cn.rims.pubb;

import cn.rims.loot.RimsLootPlugin;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 隔离的可选 RIMSLoot 桥接类：
 * 严格对齐原数据包规则：
 * - 地面箱（RARE/EPIC/LEGENDARY）不出红字神器，仅按箱有 2.0% 概率出 1 件 LEGACY 遗物
 * - 空投箱（CAREPACKAGE）固定出 1 件神器/遗物
 * - 战术品类低权重可抽到筑墙砖、铺路蛋、救援平台、放大/缩小蘑菇
 */
final class PubbLootBridge {
    private static final List<String> TACTIC_IDS = List.of(
        "wall_brick", "paving_egg", "rescue_platform", "grow_mushroom", "shrink_mushroom"
    );

    private PubbLootBridge() {}

    private static RimsLootPlugin loot() {
        if (!Bukkit.getPluginManager().isPluginEnabled("RIMSLoot")) return null;
        return RimsLootPlugin.get();
    }

    /** 地面箱每箱出现 LEGACY 遗物的概率（原数据包精准为 142857 / 7142857 = 2.0%）。 */
    static double groundLegacyChancePercent() {
        RimsLootPlugin l = loot();
        if (l == null) return 2.0;
        return l.getConfig().getDouble("pubb-ground-legacy-chance-percent", 2.0);
    }

    /** 空投箱固定掉落神器件数（原数据包精准为 1 件）。 */
    static int carePackageArtifactCount() {
        RimsLootPlugin l = loot();
        if (l == null) return 1;
        return Math.max(0, l.getConfig().getInt("pubb-carepackage-artifact-count", 1));
    }

    /** 从空投箱神器池抽取 1 件神器。 */
    static ItemStack rollCarePackageArtifact() {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        ItemStack rolled = l.rollPool("pubb_carepackage");
        return rolled != null ? rolled : l.rollPool("artifacts");
    }

    /** 按 ID 创建 RIMSLoot 特色物品（供原生战利品表桥接调用）。 */
    static ItemStack createArtifact(String id) {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        return l.createItem(id);
    }

    /** 抽取 1 件 LEGACY 锭刀。 */
    static ItemStack rollLegacyIngotSword() {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        return l.createItem("ingot_sword");
    }

    /** 从原版战术特色道具中随机抽取 1 件（筑墙砖 / 铺路蛋 / 救援平台 / 蘑菇）。 */
    static ItemStack rollTacticItem() {
        RimsLootPlugin l = loot();
        if (l == null) return null;
        String id = TACTIC_IDS.get(ThreadLocalRandom.current().nextInt(TACTIC_IDS.size()));
        return l.createItem(id);
    }
}
