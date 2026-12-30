package cn.rims.swon;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * 天弃之子全部 40 种灾害（12 主刑 + 20 附加刑 + 8 条款）。
 */
public enum SwonDisasterType {
    // 12 主刑 (MAJOR)
    FLOOD("洪水", "Flood", Category.MAJOR, null),
    LAVA("熔岩", "Lava Rise", Category.MAJOR, null),
    METEOR_SHOWER("陨石雨", "Meteor Shower", Category.MAJOR, null),
    HURRICANE("飓风", "Hurricane", Category.MAJOR, null),
    EARTHQUAKE("地震", "Earthquake", Category.MAJOR, null),
    ZOMBIE_HORDE("尸潮", "Zombie Horde", Category.MAJOR, null),
    DAY_OF_DEAD("死灵节", "Day of the Dead", Category.MAJOR, null),
    ACID_RAIN("酸雨", "Acid Rain", Category.MAJOR, null),
    HAILSTORM("冰雹", "Hailstorm", Category.MAJOR, null),
    DROUGHT("干旱", "Drought", Category.MAJOR, null),
    ARTIFACT_CARNIVAL("人造物狂欢节", "Artifact Carnival", Category.MAJOR, null),
    DEATH_STAR_LASER("死星镭射", "Death Star Laser", Category.MAJOR, null),

    // 20 附加刑 (MINOR)
    HOT_POTATO("烫手山芋", "Hot Potato", Category.MINOR, null),
    FAMINE("饥荒", "Famine", Category.MINOR, null),
    THUNDERSTORM("雷暴", "Thunderstorm", Category.MINOR, null),
    FRAILTY("羸弱", "Frailty", Category.MINOR, null),
    BLINDNESS("失明", "Blindness", Category.MINOR, null),
    CLAUSTROPHOBIA("幽闭恐惧症", "Claustrophobia", Category.MINOR, null),
    SOCIAL_PHOBIA("社交恐惧症", "Social Phobia", Category.MINOR, "SOCIAL"),
    SUSPENSION_BRIDGE("吊桥效应", "Suspension Bridge", Category.MINOR, "SOCIAL"),
    PLAGUE("瘟疫", "Plague", Category.MINOR, null),
    LOW_GRAVITY("重力异常", "Gravity Anomaly", Category.MINOR, null),
    PRESSURE_DISORDER("气压紊乱", "Pressure Disorder", Category.MINOR, null),
    HUNTER("猎杀者", "Hunter", Category.MINOR, null),
    SOUL_LINK("换心链接", "Heart Link", Category.MINOR, null),
    NECROMANCY_PACT("死灵契约", "Necromancy Pact", Category.MINOR, null),
    ALLIANCE_ARRAY("联盟阵列", "Alliance Array", Category.MINOR, null),
    LIGHTLESS("无光地", "Lightless", Category.MINOR, "LIGHT"),
    NYCTOPHOBIA("黑暗恐惧症", "Nyctophobia", Category.MINOR, "LIGHT"),
    ADHD("多动症", "Hyperactivity", Category.MINOR, null),
    BRITTLE_BONES("脆骨症", "Brittle Bones", Category.MINOR, null),
    ITERATION("迭代", "Iteration", Category.MINOR, null),

    // 8 条款 (CLAUSE)
    CANNIBALISM("食人", "Cannibalism", Category.CLAUSE, null),
    WATER_OF_LIFE("生命之水", "Water of Life", Category.CLAUSE, null),
    STIMULANT("兴奋剂", "Stimulant", Category.CLAUSE, null),
    THORNS("荆棘", "Thorns", Category.CLAUSE, null),
    PEACE_TREATY("和平协议", "Peace Treaty", Category.CLAUSE, null),
    SEER("预知者", "Seer", Category.CLAUSE, null),
    HARDENED("坚硬", "Hardened", Category.CLAUSE, null),
    EXTINCTION("灭绝", "Extinction", Category.CLAUSE, null);

    public enum Category {
        MAJOR("主刑", NamedTextColor.RED),
        MINOR("附加刑", NamedTextColor.GOLD),
        CLAUSE("条款", NamedTextColor.YELLOW);

        public final String label;
        public final NamedTextColor color;

        Category(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    private final String zhName;
    private final String enName;
    private final Category category;
    private final String mutexGroup;

    SwonDisasterType(String zhName, String enName, Category category, String mutexGroup) {
        this.zhName = zhName;
        this.enName = enName;
        this.category = category;
        this.mutexGroup = mutexGroup;
    }

    public String zhName() { return zhName; }
    public String enName() { return enName; }
    public Category category() { return category; }
    public String mutexGroup() { return mutexGroup; }

    public static String tierRoman(int tier) {
        return switch (Math.clamp(tier, 1, 3)) {
            case 2 -> "II";
            case 3 -> "III";
            default -> "I";
        };
    }
}
