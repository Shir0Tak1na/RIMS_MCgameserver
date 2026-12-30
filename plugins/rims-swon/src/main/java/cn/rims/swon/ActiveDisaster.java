package cn.rims.swon;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 正在运行的一条灾害实例及其运行时状态。
 */
public final class ActiveDisaster {
    public final SwonDisasterType type;
    public final int tier; // 1..3
    public final int expiresStage;
    public int elapsedTicks = 0;

    // 灾害专属运行时数据
    public int currentY = 100;
    public double eyeX = 120.0;
    public double eyeZ = 120.0;
    public double eyeVx = 0.1;
    public double eyeVz = 0.1;
    public UUID targetHolder; // 烫手山芋 / 猎杀者 / 预知者
    public final Set<UUID> infected = new HashSet<>(); // 瘟疫 / 兴奋剂已受伤名单
    public final Map<UUID, UUID> allies = new HashMap<>(); // 联盟双向绑定
    public final Set<UUID> revenants = new HashSet<>(); // 死灵契约返场玩家

    public ActiveDisaster(SwonDisasterType type, int tier, int expiresStage) {
        this.type = type;
        this.tier = Math.clamp(tier, 1, 3);
        this.expiresStage = expiresStage;
    }

    public String displayTitle() {
        return type.zhName() + " " + SwonDisasterType.tierRoman(tier);
    }
}
