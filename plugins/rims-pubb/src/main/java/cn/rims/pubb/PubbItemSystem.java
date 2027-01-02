package cn.rims.pubb;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.PointedDripstone;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * PUBB 扩展物品与异色食物系统：
 * - 63 种异色食物（21 种基础食物 × 迅食 / 丰食 / 奇食）
 * - 7 种火箭筒（铁拳 / 火焰 / 冰霜 / 引力 / 震荡 / 烟雾 / 集束）
 * - 4 种原版掉落布置式陷阱（地雷 / 陷坑 / 迟滞陷阱 / 显形陷阱）
 * - 6 种背包干扰工具（麒麟弓 / 侵蚀 / 整理大师 / 腐化 / EMT / 锁链）
 * - 追踪罗盘（指向最近存活敌人）
 */
public final class PubbItemSystem implements Listener {
    public enum FoodVariant {
        SWIFT("迅食", NamedTextColor.AQUA),
        HEARTY("丰食", NamedTextColor.GOLD),
        CURIOUS("奇食", NamedTextColor.LIGHT_PURPLE);

        public final String label;
        public final NamedTextColor color;

        FoodVariant(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum RocketType {
        PANZER("铁拳火箭筒", NamedTextColor.RED),
        FLAME("火焰火箭筒", NamedTextColor.GOLD),
        FROST("冰霜火箭筒", NamedTextColor.AQUA),
        GRAVITY("引力火箭筒", NamedTextColor.DARK_PURPLE),
        SHOCK("震荡火箭筒", NamedTextColor.YELLOW),
        SMOKE("烟雾火箭筒", NamedTextColor.GRAY),
        CLUSTER("集束火箭筒", NamedTextColor.DARK_RED);

        public final String label;
        public final NamedTextColor color;

        RocketType(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum TrapType {
        MINE(
            "地雷 | Mine", Material.RED_DYE, TextColor.color(0xFF5555), BossBar.Color.RED, 2.0, false,
            "地雷。", "Mine.",
            "其他非旁观玩家进入 2 格内时触发一次末影水晶爆炸。",
            "When another non-spectator player comes within 2 blocks, triggers a single End Crystal explosion."
        ),
        PITFALL(
            "陷坑 | Pitfall", Material.GREEN_DYE, TextColor.color(0x55FF55), BossBar.Color.GREEN, 3.0, false,
            "陷坑。", "Pitfall.",
            "其他非旁观玩家进入 3 格内时触发：以设置方块为顶层，将 7×6×7 区域清为空气，并在底部空气格铺设朝上的尖头滴水石锥。",
            "When another non-spectator player comes within 3 blocks, clears a 7×6×7 area with the placed block at its top and fills the bottom air layer with upward-pointing dripstone tips."
        ),
        DREAD(
            "迟滞陷阱 | Dread Mine", Material.BLACK_DYE, TextColor.color(0x777777), BossBar.Color.WHITE, 3.0, false,
            "迟滞陷阱。", "Dread Mine.",
            "其他非旁观玩家进入 3 格内时触发，使触发者获得 42 秒的黑暗、失明、挖掘疲劳与反胃。",
            "When another non-spectator player comes within 3 blocks, inflicts 42 seconds of Darkness, Blindness, Mining Fatigue and Nausea."
        ),
        REVEAL(
            "显形陷阱 | Reveal Mine", Material.WHITE_DYE, TextColor.color(0xFFFFFF), BossBar.Color.WHITE, 14.0, true,
            "显形陷阱。", "Reveal Mine.",
            "仅有隐身效果的玩家进入 14 格内才会触发；触发者获得 40 秒发光与缓慢 I。",
            "Only players with the Invisibility effect can trigger it within 14 blocks; the triggering player receives 40 seconds of Glowing and Slowness I."
        );

        public final String label;
        public final Material material;
        public final TextColor color;
        public final BossBar.Color barColor;
        public final double radius;
        public final boolean requireInvisible;
        public final String descZh;
        public final String descEn;
        public final String effectZh;
        public final String effectEn;

        TrapType(String label, Material material, TextColor color, BossBar.Color barColor,
                 double radius, boolean requireInvisible,
                 String descZh, String descEn, String effectZh, String effectEn) {
            this.label = label;
            this.material = material;
            this.color = color;
            this.barColor = barColor;
            this.radius = radius;
            this.requireInvisible = requireInvisible;
            this.descZh = descZh;
            this.descEn = descEn;
            this.effectZh = effectZh;
            this.effectEn = effectEn;
        }
    }

    public enum InterfereType {
        QILIN("麒麟弓（夺取装备）", NamedTextColor.GOLD),
        ERODE("侵蚀装置（随机破坏物品）", NamedTextColor.DARK_RED),
        SORTER("整理大师（打乱背包）", NamedTextColor.AQUA),
        CORRUPT("腐化核心（塞入垃圾）", NamedTextColor.DARK_PURPLE),
        EMT("EMT 干扰器（全栏静音锁定）", NamedTextColor.BLUE),
        CHAIN("锁链发射器（强制丢弃手持）", NamedTextColor.GRAY);

        public final String label;
        public final NamedTextColor color;

        InterfereType(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public static final List<Material> BASE_FOODS = List.of(
        Material.APPLE, Material.BREAD, Material.COOKED_BEEF, Material.COOKED_PORKCHOP, Material.COOKED_CHICKEN,
        Material.COOKED_MUTTON, Material.COOKED_RABBIT, Material.COOKED_COD, Material.COOKED_SALMON,
        Material.BAKED_POTATO, Material.CARROT, Material.GOLDEN_CARROT, Material.MELON_SLICE,
        Material.SWEET_BERRIES, Material.GLOW_BERRIES, Material.COOKIE, Material.PUMPKIN_PIE,
        Material.BEETROOT, Material.DRIED_KELP, Material.HONEY_BOTTLE, Material.CHORUS_FRUIT,
        Material.ENCHANTED_GOLDEN_APPLE, Material.BEEF, Material.PORKCHOP, Material.CHICKEN,
        Material.MUTTON, Material.RABBIT, Material.COD, Material.SALMON
    );

    /** 与原数据包 data/pubb/tags/block/trap_pit_protected.json 严格一致的陷坑保护方块表。 */
    private static final Set<Material> PITFALL_PROTECTED = EnumSet.of(
        Material.BEDROCK, Material.BARRIER, Material.LIGHT,
        Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
        Material.JIGSAW, Material.STRUCTURE_BLOCK, Material.STRUCTURE_VOID,
        Material.END_PORTAL, Material.END_PORTAL_FRAME, Material.END_GATEWAY,
        Material.CHEST, Material.ENDER_CHEST, Material.TRAPPED_CHEST, Material.BARREL,
        Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER,
        Material.HOPPER, Material.DISPENSER, Material.DROPPER, Material.BREWING_STAND,
        Material.SPAWNER, Material.TRIAL_SPAWNER, Material.VAULT,
        Material.REINFORCED_DEEPSLATE, Material.BEACON, Material.LODESTONE,
        Material.RESPAWN_ANCHOR, Material.DECORATED_POT, Material.LECTERN,
        Material.SHULKER_BOX, Material.WHITE_SHULKER_BOX, Material.ORANGE_SHULKER_BOX,
        Material.MAGENTA_SHULKER_BOX, Material.LIGHT_BLUE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX,
        Material.LIME_SHULKER_BOX, Material.PINK_SHULKER_BOX, Material.GRAY_SHULKER_BOX,
        Material.LIGHT_GRAY_SHULKER_BOX, Material.CYAN_SHULKER_BOX, Material.PURPLE_SHULKER_BOX,
        Material.BLUE_SHULKER_BOX, Material.BROWN_SHULKER_BOX, Material.GREEN_SHULKER_BOX,
        Material.RED_SHULKER_BOX, Material.BLACK_SHULKER_BOX
    );

    private record PendingTrapDrop(Item entity, UUID owner, TrapType type) {}

    private static final class DeployedTrap {
        final Location loc;
        final UUID owner;
        final TrapType type;
        final BossBar bossBar;
        int ageTicks = 0;

        DeployedTrap(Location loc, UUID owner, TrapType type, BossBar bossBar) {
            this.loc = loc;
            this.owner = owner;
            this.type = type;
            this.bossBar = bossBar;
        }
    }

    private final PubbPlugin plugin;
    private final NamespacedKey itemKindKey;
    private final NamespacedKey itemSubtypeKey;
    private final List<DeployedTrap> traps = new ArrayList<>();
    private final Map<UUID, PendingTrapDrop> pendingTrapDrops = new ConcurrentHashMap<>();
    private final Map<UUID, RocketType> flyingRockets = new ConcurrentHashMap<>();
    private Predicate<Player> activeParticipantGuard = p -> false;
    private BooleanSupplier matchActiveGuard = () -> false;
    private int trackerTickCounter = 0;

    public PubbItemSystem(PubbPlugin plugin) {
        this.plugin = plugin;
        this.itemKindKey = new NamespacedKey(plugin, "pubb_kind");
        this.itemSubtypeKey = new NamespacedKey(plugin, "pubb_sub");
    }

    public void bindGuards(BooleanSupplier matchActiveGuard, Predicate<Player> activeParticipantGuard) {
        this.matchActiveGuard = matchActiveGuard;
        this.activeParticipantGuard = activeParticipantGuard;
    }

    private boolean isAllowedPlayer(Player p) {
        return p != null && matchActiveGuard.getAsBoolean()
            && p.getWorld().getName().equals(PubbMapGenerator.WORLD_NAME)
            && activeParticipantGuard.test(p);
    }

    public void clearAllTraps() {
        for (DeployedTrap trap : traps) {
            Player owner = Bukkit.getPlayer(trap.owner);
            if (owner != null) {
                owner.hideBossBar(trap.bossBar);
            }
        }
        traps.clear();
        for (PendingTrapDrop drop : pendingTrapDrops.values()) {
            if (drop.entity().isValid()) {
                drop.entity().remove();
            }
        }
        pendingTrapDrops.clear();
        flyingRockets.clear();
    }

    public ItemStack createTintedFood(Material baseFood, FoodVariant variant) {
        ItemStack stack = new ItemStack(baseFood, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(variant.label + " · " + baseFood.name().toLowerCase(), variant.color, TextDecoration.BOLD));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "food");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, variant.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createRocket(RocketType type) {
        ItemStack stack = new ItemStack(Material.CROSSBOW, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD));
            meta.lore(List.of(Component.text("右键发射自定义弹头（一次性/高威）", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "rocket");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createTrap(TrapType type) {
        ItemStack stack = new ItemStack(type.material, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setMaxStackSize(1);
            meta.setEnchantmentGlintOverride(true);
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(type.descZh, type.color).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text(type.descEn, type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("作为掉落物落地后自动布置，1 秒后进入待触发状态。", type.color).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Deploys automatically after landing as a dropped item and arms after 1 second.", type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text(type.effectZh, type.color).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text(type.effectEn, type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            if (type == TrapType.PITFALL) {
                lore.add(Component.text("部分受保护的容器与功能方块不会被清除；触发后陷阱消失。", type.color).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.text("Some protected containers and functional blocks are not cleared; the trap is consumed on triggering.", type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.text("设置者不会触发。", type.color).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("The placer cannot trigger it.", type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Tactic | 战术物品", TextColor.color(0xFFD166)).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "trap");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createInterfere(InterfereType type) {
        ItemStack stack = new ItemStack(Material.BLAZE_ROD, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD));
            meta.lore(List.of(Component.text("攻击敌人触发背包干扰效果（消耗 1 次）", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "interfere");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, type.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public record InfiniteBlockDef(Material material, String zh, String en, int rgb) {}

    /** 原数据包全部 27 种无限方块 + 无限梯子 + 无限蜘蛛网（IRIDESCENT | 异色）。 */
    public static final List<InfiniteBlockDef> INFINITE_BLOCKS = List.of(
        new InfiniteBlockDef(Material.COBBLESTONE, "无限圆石", "Evercobblestone", 0x9A9A9A),
        new InfiniteBlockDef(Material.OAK_PLANKS, "无限橡木木板", "Everplanks", 0xC69A5B),
        new InfiniteBlockDef(Material.GLASS, "无限玻璃", "Everglass", 0xD8F2FF),
        new InfiniteBlockDef(Material.DIRT, "无限泥土", "Everdirt", 0x9C6B43),
        new InfiniteBlockDef(Material.SAND, "无限沙子", "Eversand", 0xE6D89A),
        new InfiniteBlockDef(Material.OAK_LOG, "无限橡木原木", "Everlog", 0x8F683D),
        new InfiniteBlockDef(Material.WHITE_WOOL, "无限白色羊毛", "Everwool", 0xF2F2F2),
        new InfiniteBlockDef(Material.TORCH, "无限火把", "Evertorch", 0xFFD257),
        new InfiniteBlockDef(Material.CRAFTING_TABLE, "无限工作台", "Everbench", 0xBA7E48),
        new InfiniteBlockDef(Material.ANVIL, "无限铁砧", "Everanvil", 0x7A7A7A),
        new InfiniteBlockDef(Material.END_STONE, "无限末地石", "Everendstone", 0xE5E8A8),
        new InfiniteBlockDef(Material.ENCHANTING_TABLE, "无限附魔台", "Everenchanter", 0x9C55E8),
        new InfiniteBlockDef(Material.CRYING_OBSIDIAN, "无限哭泣的黑曜石", "Evercrying", 0x7D42C7),
        new InfiniteBlockDef(Material.OAK_STAIRS, "无限橡木楼梯", "Everoakstairs", 0xC69A5B),
        new InfiniteBlockDef(Material.COBBLESTONE_STAIRS, "无限圆石楼梯", "Evercobblestairs", 0x9A9A9A),
        new InfiniteBlockDef(Material.OAK_SLAB, "无限橡木台阶", "Everoakslab", 0xC69A5B),
        new InfiniteBlockDef(Material.COBBLESTONE_SLAB, "无限圆石台阶", "Evercobbleslab", 0x9A9A9A),
        new InfiniteBlockDef(Material.OAK_FENCE, "无限橡木栅栏", "Everfence", 0xC69A5B),
        new InfiniteBlockDef(Material.COBBLESTONE_WALL, "无限圆石墙", "Everwall", 0x9A9A9A),
        new InfiniteBlockDef(Material.OAK_DOOR, "无限橡木门", "Everdoor", 0xC69A5B),
        new InfiniteBlockDef(Material.OAK_TRAPDOOR, "无限橡木活板门", "Evertrapdoor", 0xC69A5B),
        new InfiniteBlockDef(Material.REDSTONE_BLOCK, "无限红石块", "Everredstone", 0xE63939),
        new InfiniteBlockDef(Material.SOUL_SAND, "无限灵魂沙", "Eversoulsand", 0x6B5444),
        new InfiniteBlockDef(Material.MAGMA_BLOCK, "无限岩浆块", "Evermagma", 0xE86A2C),
        new InfiniteBlockDef(Material.GRAVEL, "无限沙砾", "Evergravel", 0xA8A3A3),
        new InfiniteBlockDef(Material.WHITE_CONCRETE_POWDER, "无限白色混凝土粉末", "Everpowder", 0xECECEC),
        new InfiniteBlockDef(Material.TNT, "无限 TNT", "Evertnt", 0xFF4D4D)
    );

    public ItemStack createRandomInfiniteBlock() {
        InfiniteBlockDef def = INFINITE_BLOCKS.get(ThreadLocalRandom.current().nextInt(INFINITE_BLOCKS.size()));
        return createInfiniteBlock(def.material(), def.zh(), def.en(), def.rgb());
    }

    public ItemStack createInfiniteBlock(Material mat, String zh, String en, int rgb) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            TextColor tc = TextColor.color(rgb);
            meta.displayName(Component.text(zh + " | " + en, tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setMaxStackSize(1);
            meta.setEnchantmentGlintOverride(true);
            meta.lore(List.of(
                Component.text("放置后不会被消耗。", tc).decoration(TextDecoration.ITALIC, false),
                Component.text("Not consumed when placed.", tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("IRIDESCENT | 异色", TextColor.color(0xED4B86), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("Infinite | 无限", TextColor.color(0xE0FF63)).decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "infinite_block");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, mat.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createRandomInfiniteUtility() {
        String[] keys = {"water", "lava", "milk", "snow", "ladder", "web", "wind"};
        return createInfiniteUtility(keys[ThreadLocalRandom.current().nextInt(keys.length)]);
    }

    public ItemStack createInfiniteUtility(String key) {
        return switch (key.toLowerCase()) {
            case "cobblestone" -> createInfiniteBlock(Material.COBBLESTONE, "无限圆石", "Evercobblestone", 0x9A9A9A);
            case "ladder" -> createInfiniteBlock(Material.LADDER, "无限梯子", "Everladder", 0xC98B4B);
            case "web" -> createInfiniteBlock(Material.COBWEB, "无限蜘蛛网", "Everweb", 0xD9D9D9);
            case "water" -> createInfiniteBucket(Material.WATER_BUCKET, "无限水桶", "Everwater", 0x3AA0FF, "清水不竭，取之不尽。", "Water that never runs dry.");
            case "lava" -> createInfiniteBucket(Material.LAVA_BUCKET, "无限熔岩桶", "Everlava", 0xFF7A1A, "熔流不竭，倾之不尽。", "An endless flow of lava.");
            case "milk" -> createInfiniteBucket(Material.MILK_BUCKET, "无限牛奶桶", "Evermilk", 0xF5F5DC, "喝完还有，永远新鲜。", "Always fresh, never empty.");
            case "snow" -> createInfiniteBucket(Material.POWDER_SNOW_BUCKET, "无限细雪桶", "Eversnow", 0xEAF6FF, "雪落无声，永不消融。", "Snow that stays soft, forever.");
            case "wind" -> {
                ItemStack stack = new ItemStack(Material.WIND_CHARGE, 1);
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    TextColor tc = TextColor.color(0xBFE6FF);
                    meta.displayName(Component.text("无限风弹 | Everwind", tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
                    meta.setMaxStackSize(1);
                    meta.setEnchantmentGlintOverride(true);
                    meta.lore(List.of(
                        Component.text("掷之不尽的风。", tc).decoration(TextDecoration.ITALIC, false),
                        Component.text("Wind without end.", tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                        Component.text("使用后不会被消耗（0.35s 冷却）。", tc).decoration(TextDecoration.ITALIC, false),
                        Component.text("IRIDESCENT | 异色", TextColor.color(0xED4B86), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                        Component.text("Infinite | 无限", TextColor.color(0xE0FF63)).decoration(TextDecoration.ITALIC, false)
                    ));
                    meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "infinite_wind");
                    meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, "WIND");
                    stack.setItemMeta(meta);
                }
                yield stack;
            }
            default -> createRandomInfiniteBlock();
        };
    }

    private ItemStack createInfiniteBucket(Material mat, String zh, String en, int rgb, String flavorZh, String flavorEn) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            TextColor tc = TextColor.color(rgb);
            meta.displayName(Component.text(zh + " | " + en, tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setMaxStackSize(1);
            meta.setEnchantmentGlintOverride(true);
            meta.lore(List.of(
                Component.text(flavorZh, tc).decoration(TextDecoration.ITALIC, false),
                Component.text(flavorEn, tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("使用后不会被消耗。", tc).decoration(TextDecoration.ITALIC, false),
                Component.text("Not consumed when used.", tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("IRIDESCENT | 异色", TextColor.color(0xED4B86), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("Infinite | 无限", TextColor.color(0xE0FF63)).decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "infinite_bucket");
            meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, mat.name());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack createTracker() {
        ItemStack stack = new ItemStack(Material.COMPASS, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("敌人追踪指针", NamedTextColor.AQUA, TextDecoration.BOLD));
            meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, "tracker");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public String resolveCustomWeaponName(Player attacker, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (kind == null) return null;
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return kind;
        return switch (kind) {
            case "rocket" -> RocketType.valueOf(sub).label;
            case "trap" -> TrapType.valueOf(sub).label;
            case "interfere" -> InterfereType.valueOf(sub).label;
            default -> null;
        };
    }

    public void tick(List<Player> alivePlayers) {
        // 1. 检测丢出后落地的陷阱掉落物（原版 scan_item 逻辑：OnGround=1b 时布置为隐形标记并移除掉落物）
        Iterator<Map.Entry<UUID, PendingTrapDrop>> dropIt = pendingTrapDrops.entrySet().iterator();
        while (dropIt.hasNext()) {
            PendingTrapDrop drop = dropIt.next().getValue();
            Item entity = drop.entity();
            if (!entity.isValid() || entity.isDead()) {
                dropIt.remove();
                continue;
            }
            if (!entity.isOnGround()) continue;

            Location deployLoc = entity.getLocation().clone();
            entity.remove();
            dropIt.remove();

            BossBar bar = BossBar.bossBar(
                Component.text(drop.type().label, drop.type().color, TextDecoration.BOLD),
                0.0f,
                drop.type().barColor,
                BossBar.Overlay.PROGRESS
            );
            Player owner = Bukkit.getPlayer(drop.owner());
            if (owner != null) {
                owner.showBossBar(bar);
                owner.playSound(deployLoc, Sound.BLOCK_STONE_PRESSURE_PLATE_CLICK_ON, 0.8f, 1.2f);
            }
            traps.add(new DeployedTrap(deployLoc, drop.owner(), drop.type(), bar));
        }

        // 2. 陷阱武装（20 tick = 1 秒）与触发检测（隐蔽，不冒烟暴露位置）
        Iterator<DeployedTrap> it = traps.iterator();
        while (it.hasNext()) {
            DeployedTrap trap = it.next();
            trap.ageTicks++;
            if (trap.ageTicks < 20) {
                trap.bossBar.progress(Math.min(1.0f, trap.ageTicks / 20.0f));
                continue;
            }
            if (trap.ageTicks == 20) {
                trap.bossBar.progress(1.0f);
            }

            double radiusSq = trap.type.radius * trap.type.radius;
            Player nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Player p : alivePlayers) {
                if (p.getGameMode() == GameMode.SPECTATOR) continue;
                if (p.getUniqueId().equals(trap.owner)) continue;
                if (!p.getWorld().equals(trap.loc.getWorld())) continue;
                if (trap.type.requireInvisible && !p.hasPotionEffect(PotionEffectType.INVISIBILITY)) continue;
                double d2 = p.getLocation().distanceSquared(trap.loc);
                if (d2 <= radiusSq && d2 < bestDistSq) {
                    bestDistSq = d2;
                    nearest = p;
                }
            }
            if (nearest != null) {
                triggerTrap(trap, nearest);
                Player owner = Bukkit.getPlayer(trap.owner);
                if (owner != null) {
                    owner.hideBossBar(trap.bossBar);
                }
                it.remove();
            }
        }

        // 2. 追踪指针更新（每 10 tick 刷新一次，避免覆盖 RIMSTrace ActionBar）
        trackerTickCounter++;
        if (trackerTickCounter % 10 != 0) return;
        for (Player p : alivePlayers) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (!hand.hasItemMeta()) continue;
            if (!"tracker".equals(hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) continue;
            Player nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Player other : alivePlayers) {
                if (other.equals(p) || !other.getWorld().equals(p.getWorld())) continue;
                double d2 = other.getLocation().distanceSquared(p.getLocation());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    nearest = other;
                }
            }
            if (nearest != null) {
                p.setCompassTarget(nearest.getLocation());
                p.sendActionBar(Component.text(
                    String.format("追踪目标：%s（距离 %.1f 格）", nearest.getName(), Math.sqrt(bestDistSq)),
                    NamedTextColor.AQUA
                ));
            }
        }
    }

    /**
     * 原生 1:1 战利品表桥接：当玩家打开挂载了 pubb:draw/* 的潜影盒或预埋箱时，
     * 自动将原版 JSON 生成的自定义物品（4 种陷阱、无限方块/桶/风弹、追踪指针、干扰武器、连弩/筑墙砖等）
     * 绑定到插件的运行时 PDC 标签，使其开箱即用且 100% 保留原版外观与属性。
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNativeLootGenerate(LootGenerateEvent event) {
        if (!"pubb".equals(event.getLootTable().getKey().getNamespace())) return;
        List<ItemStack> loot = event.getLoot();
        for (int i = 0; i < loot.size(); i++) {
            ItemStack item = loot.get(i);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            ItemMeta meta = item.getItemMeta();
            String name = plainName(meta);
            if (name.isEmpty()) continue;

            // 1. 原版 4 种落地式陷阱
            if (name.contains("地雷 | Mine")) {
                bindPdc(item, meta, "trap", TrapType.MINE.name());
            } else if (name.contains("陷坑 | Pitfall")) {
                bindPdc(item, meta, "trap", TrapType.PITFALL.name());
            } else if (name.contains("迟滞陷阱 | Dread Mine")) {
                bindPdc(item, meta, "trap", TrapType.DREAD.name());
            } else if (name.contains("显形陷阱 | Reveal Mine")) {
                bindPdc(item, meta, "trap", TrapType.REVEAL.name());
            }
            // 2. 追踪指针
            else if (name.contains("追踪指针 | Tracking Pointer")) {
                bindPdc(item, meta, "tracker", "TRACKER");
            }
            // 3. 异色无限物品（无限桶 / 无限风弹 / 27 种无限方块 + 梯子 + 蜘蛛网）
            else if (name.contains("无限水桶") || name.contains("无限熔岩桶") || name.contains("无限牛奶桶") || name.contains("无限细雪桶")) {
                bindPdc(item, meta, "infinite_bucket", item.getType().name());
            } else if (name.contains("无限风弹")) {
                bindPdc(item, meta, "infinite_wind", "WIND");
            } else if (hasLoreText(meta, "Infinite | 无限") && item.getType().isBlock()) {
                bindPdc(item, meta, "infinite_block", item.getType().name());
            }
            // 4. 6 种 LEGACY 干扰武器
            else if (name.contains("腐化 | Corruption")) {
                bindPdc(item, meta, "interfere", InterfereType.CORRUPT.name());
            } else if (name.contains("除你武器 | Disarm")) {
                bindPdc(item, meta, "interfere", InterfereType.CHAIN.name());
            } else if (name.contains("侵蚀 | Erosion")) {
                bindPdc(item, meta, "interfere", InterfereType.ERODE.name());
            } else if (name.contains("污染之剑 | Pollution Blade")) {
                bindPdc(item, meta, "interfere", InterfereType.CORRUPT.name());
            } else if (name.contains("麒麟弓 | Qilin Bow")) {
                bindPdc(item, meta, "interfere", InterfereType.QILIN.name());
            } else if (name.contains("背包整理大师 | Inventory Shuffler")) {
                bindPdc(item, meta, "interfere", InterfereType.SORTER.name());
            }
            // 5. RIMSLoot 运行时特色武器桥接（诸葛连弩 / 筑墙砖 / 铺路鸡蛋 / 救援平台 / 蘑菇 / 回见 / C4）
            else if (name.contains("诸葛连弩")) {
                ItemStack bridged = PubbLootBridge.createArtifact("repeater_crossbow");
                if (bridged != null) loot.set(i, bridged);
            } else if (name.contains("筑墙砖")) {
                ItemStack bridged = PubbLootBridge.createArtifact("wall_brick");
                if (bridged != null) { bridged.setAmount(item.getAmount()); loot.set(i, bridged); }
            } else if (name.contains("铺路鸡蛋")) {
                ItemStack bridged = PubbLootBridge.createArtifact("paving_egg");
                if (bridged != null) { bridged.setAmount(item.getAmount()); loot.set(i, bridged); }
            } else if (name.contains("救援平台")) {
                ItemStack bridged = PubbLootBridge.createArtifact("rescue_platform");
                if (bridged != null) { bridged.setAmount(item.getAmount()); loot.set(i, bridged); }
            } else if (name.contains("膨大菇")) {
                ItemStack bridged = PubbLootBridge.createArtifact("grow_mushroom");
                if (bridged != null) loot.set(i, bridged);
            } else if (name.contains("缩小菇")) {
                ItemStack bridged = PubbLootBridge.createArtifact("shrink_mushroom");
                if (bridged != null) loot.set(i, bridged);
            } else if (name.contains("回见！")) {
                ItemStack bridged = PubbLootBridge.createArtifact("got_to_go");
                if (bridged != null) loot.set(i, bridged);
            } else if (name.contains("C4")) {
                ItemStack bridged = PubbLootBridge.createArtifact("c4");
                if (bridged != null) { bridged.setAmount(item.getAmount()); loot.set(i, bridged); }
            }
        }
    }

    private void bindPdc(ItemStack item, ItemMeta meta, String kind, String sub) {
        meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, kind);
        meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, sub);
        item.setItemMeta(meta);
    }

    private static String plainName(ItemMeta meta) {
        Component c = meta.hasDisplayName() ? meta.displayName() : (meta.hasItemName() ? meta.itemName() : null);
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static boolean hasLoreText(ItemMeta meta, String needle) {
        if (!meta.hasLore() || meta.lore() == null) return false;
        for (Component line : meta.lore()) {
            if (PlainTextComponentSerializer.plainText().serialize(line).contains(needle)) return true;
        }
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if ("infinite_bucket".equals(kind)) {
            event.setReplacement(item.clone());
            return;
        }
        if (!"food".equals(kind)) return;
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;
        FoodVariant variant;
        try {
            variant = FoodVariant.valueOf(sub);
        } catch (IllegalArgumentException ex) {
            return;
        }
        switch (variant) {
            case SWIFT -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1, false, false));
            case HEARTY -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120, 1, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 400, 0, false, false));
            }
            case CURIOUS -> {
                PotionEffectType[] pool = {PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST, PotionEffectType.RESISTANCE, PotionEffectType.INVISIBILITY};
                PotionEffectType chosen = pool[ThreadLocalRandom.current().nextInt(pool.length)];
                p.addPotionEffect(new PotionEffect(chosen, 200, 0, false, false));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDropItem(PlayerDropItemEvent event) {
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack stack = event.getItemDrop().getItemStack();
        if (!stack.hasItemMeta()) return;
        String kind = stack.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"trap".equals(kind)) return;
        String sub = stack.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;
        TrapType type;
        try {
            type = TrapType.valueOf(sub);
        } catch (IllegalArgumentException ex) {
            return;
        }
        Item dropped = event.getItemDrop();
        dropped.setPickupDelay(20);
        pendingTrapDrops.put(dropped.getUniqueId(), new PendingTrapDrop(dropped, p.getUniqueId(), type));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceInfiniteBlock(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack used = event.getItemInHand();
        if (!used.hasItemMeta()) return;
        String kind = used.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"infinite_block".equals(kind)) return;
        ItemStack restored = used.clone();
        restored.setAmount(1);
        EquipmentSlot hand = event.getHand();
        int slot = p.getInventory().getHeldItemSlot();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || !isAllowedPlayer(p)) return;
            if (hand == EquipmentSlot.OFF_HAND) {
                p.getInventory().setItemInOffHand(restored);
            } else {
                p.getInventory().setItem(slot, restored);
            }
            p.updateInventory();
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEmptyInfiniteBucket(PlayerBucketEmptyEvent event) {
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        EquipmentSlot hand = event.getHand();
        ItemStack used = hand == EquipmentSlot.OFF_HAND
            ? p.getInventory().getItemInOffHand()
            : p.getInventory().getItemInMainHand();
        if (!used.hasItemMeta()) return;
        String kind = used.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"infinite_bucket".equals(kind)) return;
        ItemStack kept = used.clone();
        kept.setAmount(1);
        event.setItemStack(kept);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        Player p = event.getPlayer();
        if (!isAllowedPlayer(p)) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (kind == null || sub == null) return;

        if ("infinite_wind".equals(kind)) {
            event.setCancelled(true);
            if (p.hasCooldown(Material.WIND_CHARGE)) return;
            p.setCooldown(Material.WIND_CHARGE, 7);
            WindCharge wc = p.launchProjectile(WindCharge.class, p.getEyeLocation().getDirection().normalize().multiply(1.5));
            wc.setShooter(p);
            p.playSound(p.getLocation(), Sound.ENTITY_WIND_CHARGE_THROW, 1.0f, 1.0f);
            return;
        }

        if ("rocket".equals(kind)) {
            event.setCancelled(true);
            RocketType type;
            try { type = RocketType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
            Fireball fb = p.launchProjectile(Fireball.class, p.getLocation().getDirection().multiply(1.8));
            fb.setYield(0.0f);
            flyingRockets.put(fb.getUniqueId(), type);
            p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f);
            item.setAmount(item.getAmount() - 1);
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        UUID id = event.getEntity().getUniqueId();
        RocketType rType = flyingRockets.remove(id);
        if (rType != null) {
            if (!matchActiveGuard.getAsBoolean() || !event.getEntity().getWorld().getName().equals(PubbMapGenerator.WORLD_NAME)) {
                return;
            }
            Location hit = event.getEntity().getLocation();
            World w = hit.getWorld();
            switch (rType) {
                case PANZER -> w.createExplosion(hit, 3.5f, false, true);
                case FLAME -> w.createExplosion(hit, 2.5f, true, false);
                case FROST -> {
                    w.spawnParticle(Particle.SNOWFLAKE, hit, 40, 2.5, 1.0, 2.5, 0.05);
                    for (Player p : hit.getNearbyPlayers(4.5)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3));
                        p.damage(4.0);
                    }
                }
                case GRAVITY -> {
                    w.spawnParticle(Particle.PORTAL, hit, 40, 2.0, 2.0, 2.0, 0.2);
                    for (Player p : hit.getNearbyPlayers(6.0)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        Vector delta = hit.toVector().subtract(p.getLocation().toVector());
                        if (delta.lengthSquared() < 1e-6) continue;
                        p.setVelocity(delta.normalize().multiply(1.1));
                    }
                }
                case SHOCK -> {
                    w.spawnParticle(Particle.EXPLOSION, hit, 3);
                    for (Player p : hit.getNearbyPlayers(5.0)) {
                        if (!activeParticipantGuard.test(p)) continue;
                        Vector delta = p.getLocation().toVector().subtract(hit.toVector());
                        Vector dir = delta.lengthSquared() < 1e-6 ? new Vector(0, 1, 0) : delta.normalize();
                        p.setVelocity(dir.multiply(1.5).setY(0.8));
                    }
                }
                case SMOKE -> w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, hit, 80, 3.0, 2.0, 3.0, 0.02);
                case CLUSTER -> {
                    w.createExplosion(hit, 2.0f, false, false);
                    for (int i = 0; i < 4; i++) {
                        Location subLoc = hit.clone().add(ThreadLocalRandom.current().nextDouble(-3, 3), 0.5, ThreadLocalRandom.current().nextDouble(-3, 3));
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            if (matchActiveGuard.getAsBoolean()) {
                                w.createExplosion(subLoc, 1.8f, false, false);
                            }
                        }, 10L);
                    }
                }
            }
            return;
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInterfereHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || !(event.getEntity() instanceof Player victim)) return;
        if (!isAllowedPlayer(attacker) || !isAllowedPlayer(victim)) return;
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (!hand.hasItemMeta()) return;
        String kind = hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"interfere".equals(kind)) return;
        String sub = hand.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;

        InterfereType type;
        try { type = InterfereType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
        if (applyInterfere(type, attacker, victim)) {
            hand.setAmount(hand.getAmount() - 1);
        }
    }

    private void triggerTrap(DeployedTrap trap, Player victim) {
        World w = trap.loc.getWorld();
        victim.sendMessage(Component.text("[陷阱] 你触发了 " + trap.type.label + "！", trap.type.color, TextDecoration.BOLD));
        Player owner = Bukkit.getPlayer(trap.owner);
        if (owner != null) {
            owner.sendMessage(Component.text("[陷阱] 你的 " + trap.type.label + " 已被 " + victim.getName() + " 触发！", trap.type.color));
        }
        switch (trap.type) {
            case MINE -> {
                EnderCrystal crystal = w.spawn(trap.loc, EnderCrystal.class, c -> c.setShowingBottom(false));
                crystal.remove();
                // 原版末影水晶爆炸威力为 6.0F（破坏方块、不引燃），归因给布置者以便 RIMSTrace 计入击杀
                if (owner != null) {
                    w.createExplosion(owner, trap.loc, 6.0f, false, true);
                } else {
                    w.createExplosion(trap.loc, 6.0f, false, true);
                }
            }
            case PITFALL -> {
                int bx = trap.loc.getBlockX();
                int by = trap.loc.getBlockY();
                int bz = trap.loc.getBlockZ();
                for (int dy = -5; dy <= 0; dy++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        for (int dz = -3; dz <= 3; dz++) {
                            Block b = w.getBlockAt(bx + dx, by + dy, bz + dz);
                            if (!PITFALL_PROTECTED.contains(b.getType())) {
                                b.setType(Material.AIR, false);
                            }
                        }
                    }
                }
                PointedDripstone tip = (PointedDripstone) Material.POINTED_DRIPSTONE.createBlockData();
                tip.setVerticalDirection(BlockFace.UP);
                tip.setThickness(PointedDripstone.Thickness.TIP);
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        Block bottom = w.getBlockAt(bx + dx, by - 5, bz + dz);
                        if (bottom.getType().isAir()) {
                            bottom.setBlockData(tip, false);
                        }
                    }
                }
                w.playSound(trap.loc, Sound.BLOCK_STONE_BREAK, 1.4f, 0.7f);
            }
            case DREAD -> {
                int ticks = 42 * 20;
                victim.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, ticks, 0, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, ticks, 0, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, ticks, 0, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, ticks, 0, false, false));
                w.playSound(trap.loc, Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.9f, 0.8f);
            }
            case REVEAL -> {
                int ticks = 40 * 20;
                victim.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ticks, 0, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 0, false, false));
                w.playSound(trap.loc, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
            }
        }
    }

    private boolean applyInterfere(InterfereType type, Player attacker, Player victim) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        switch (type) {
            case SORTER -> {
                List<ItemStack> bag = new ArrayList<>();
                for (int i = 9; i < 36; i++) bag.add(victim.getInventory().getItem(i));
                Collections.shuffle(bag);
                for (int i = 9; i < 36; i++) victim.getInventory().setItem(i, bag.get(i - 9));
                victim.sendMessage(Component.text("[干扰] 你的背包被整理大师打乱了！", NamedTextColor.AQUA));
                return true;
            }
            case ERODE -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 9; i < 36; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s != null && s.getType() != Material.AIR) occupied.add(i);
                }
                if (occupied.isEmpty()) return false;
                victim.getInventory().setItem(occupied.get(rng.nextInt(occupied.size())), null);
                victim.sendMessage(Component.text("[干扰] 侵蚀装置摧毁了你背包中的一个物品！", NamedTextColor.RED));
                return true;
            }
            case CORRUPT -> {
                int added = 0;
                for (int i = 9; i < 36 && added < 3; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s == null || s.getType() == Material.AIR) {
                        victim.getInventory().setItem(i, new ItemStack(Material.DEAD_BUSH, 1));
                        added++;
                    }
                }
                if (added > 0) {
                    victim.sendMessage(Component.text("[干扰] 腐化核心向你的背包塞入了杂物！", NamedTextColor.DARK_PURPLE));
                }
                return added > 0;
            }
            case CHAIN -> {
                ItemStack held = victim.getInventory().getItemInMainHand();
                if (held.getType() == Material.AIR) return false;
                victim.getWorld().dropItemNaturally(victim.getLocation(), held.clone());
                victim.getInventory().setItemInMainHand(null);
                victim.sendMessage(Component.text("[干扰] 锁链震飞了你的主手物品！", NamedTextColor.GRAY));
                return true;
            }
            case QILIN -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 0; i < 36; i++) {
                    ItemStack s = victim.getInventory().getItem(i);
                    if (s != null && s.getType() != Material.AIR) occupied.add(i);
                }
                if (occupied.isEmpty()) return false;
                int slot = occupied.get(rng.nextInt(occupied.size()));
                ItemStack stolen = victim.getInventory().getItem(slot);
                victim.getInventory().setItem(slot, null);
                var overflow = attacker.getInventory().addItem(stolen);
                for (ItemStack drop : overflow.values()) {
                    attacker.getWorld().dropItemNaturally(attacker.getLocation(), drop);
                }
                attacker.sendMessage(Component.text("[麒麟弓] 成功夺取了对方一件物品！", NamedTextColor.GOLD));
                return true;
            }
            case EMT -> {
                victim.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 120, 2));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 120, 1));
                victim.sendMessage(Component.text("[干扰] 受到 EMT 电磁干扰！", NamedTextColor.BLUE));
                return true;
            }
        }
        return false;
    }
}
