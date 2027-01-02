package cn.rims.loot;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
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
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Boat;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * R.I.M.S. 统一非原版物品与机制扩展引擎（归属 RIMSLoot）：
 * - 8 种原版火箭筒（铁拳 / 集束 / 盘丝 / EMT / 冲击 / 净化 / 震爆 / 传送）+ 拦截预装烟花
 * - 4 种原版落地布置式陷阱（地雷 / 陷坑 / 迟滞陷阱 / 显形陷阱）+ 原版工作台配方
 * - 63+ 种异色食物（迅食 fast / 丰食 hearty / 奇食 mystic）
 * - 27 种异色无限方块 + 8 种异色无限工具（水/熔岩/牛奶/细雪桶、梯子、蜘蛛网、风弹、无限船）
 * - 6 种遗物干扰武器（麒麟弓箭矢触发 / 除你武器 / 污染之剑 / 腐化 / 侵蚀 / 整理大师）
 * - 4 把锭刀 / 通缉令 / 阿拉丁神灯 / 时不我待（背包任意格免死）/ 可投掷火焰弹 & TNT / 追踪指针
 * - 基于 custom_data 的原生 LootGenerateEvent & CraftItemEvent 统一桥接
 */
public final class RimsExtendedMechanics implements Listener {
    public enum FoodVariant {
        FAST("迅食", NamedTextColor.AQUA),
        HEARTY("丰食", NamedTextColor.GOLD),
        MYSTIC("奇食", NamedTextColor.LIGHT_PURPLE);

        public final String label;
        public final NamedTextColor color;

        FoodVariant(String label, NamedTextColor color) {
            this.label = label;
            this.color = color;
        }
    }

    public enum RocketType {
        PANZER("铁拳火箭筒 | Panzerfaust", NamedTextColor.RED, "rims:panzerfaust"),
        CLUSTER("集束火箭筒 | Cluster Launcher", NamedTextColor.DARK_RED, "rims:rocket_cluster"),
        COBWEB("盘丝火箭筒 | Cobweb Launcher", NamedTextColor.WHITE, "rims:rocket_cobweb"),
        EMT("EMT 火箭筒 | EMT Launcher", NamedTextColor.BLUE, "rims:rocket_emt"),
        IMPACT("冲击火箭筒 | Impact Launcher", NamedTextColor.GOLD, "rims:rocket_impact"),
        PURIFIER("净化火箭筒 | Purifier Launcher", NamedTextColor.AQUA, "rims:rocket_purifier"),
        SHOCKWAVE("震爆火箭筒 | Shockwave Launcher", NamedTextColor.YELLOW, "rims:rocket_shockwave"),
        WARP("传送火箭筒 | Warp Launcher", NamedTextColor.DARK_PURPLE, "rims:rocket_warp");

        public final String label;
        public final NamedTextColor color;
        public final String nativeId;

        RocketType(String label, NamedTextColor color, String nativeId) {
            this.label = label;
            this.color = color;
            this.nativeId = nativeId;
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
        QILIN("麒麟弓 | Qilin Bow", NamedTextColor.GOLD, Material.BOW),
        DISARM("除你武器 | Disarm", NamedTextColor.AQUA, Material.BREEZE_ROD),
        POLLUTION("污染之剑 | Pollution Blade", NamedTextColor.GRAY, Material.IRON_SWORD),
        CORRUPTION("腐化 | Corruption", NamedTextColor.DARK_PURPLE, Material.GOLDEN_SWORD),
        EROSION("侵蚀 | Erosion", NamedTextColor.DARK_RED, Material.STONE_SWORD),
        SHUFFLER("背包整理大师 | Inventory Shuffler", NamedTextColor.YELLOW, Material.STONE_SWORD);

        public final String label;
        public final NamedTextColor color;
        public final Material baseMaterial;

        InterfereType(String label, NamedTextColor color, Material baseMaterial) {
            this.label = label;
            this.color = color;
            this.baseMaterial = baseMaterial;
        }
    }

    public record InfiniteBlockDef(Material material, String zh, String en, int rgb) {}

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

    private static final class FlyingRocket {
        final RocketType type;
        final UUID shooterId;
        Location lastSafeLoc;

        FlyingRocket(RocketType type, UUID shooterId, Location initialLoc) {
            this.type = type;
            this.shooterId = shooterId;
            this.lastSafeLoc = initialLoc;
        }
    }

    private final RimsLootPlugin plugin;
    private final NamespacedKey itemKindKey;
    private final NamespacedKey itemSubtypeKey;
    private final NamespacedKey qilinArrowKey;
    private final List<DeployedTrap> traps = new ArrayList<>();
    private final Map<UUID, PendingTrapDrop> pendingTrapDrops = new ConcurrentHashMap<>();
    private final Map<UUID, FlyingRocket> flyingRockets = new ConcurrentHashMap<>();
    private int trackerTickCounter = 0;

    public RimsExtendedMechanics(RimsLootPlugin plugin) {
        this.plugin = plugin;
        this.itemKindKey = new NamespacedKey(plugin, "ext_kind");
        this.itemSubtypeKey = new NamespacedKey(plugin, "ext_sub");
        this.qilinArrowKey = new NamespacedKey(plugin, "qilin_arrow");
    }

    private static boolean isCombatAllowed(Player p) {
        if (p == null || !p.isOnline()) return false;
        if (p.getGameMode() == GameMode.SPECTATOR) return false;
        String w = p.getWorld().getName();
        return !w.equals("lobby");
    }

    public void clearWorldTraps(String worldName) {
        Iterator<DeployedTrap> it = traps.iterator();
        while (it.hasNext()) {
            DeployedTrap trap = it.next();
            if (worldName == null || (trap.loc.getWorld() != null && trap.loc.getWorld().getName().equals(worldName))) {
                Player owner = Bukkit.getPlayer(trap.owner);
                if (owner != null) owner.hideBossBar(trap.bossBar);
                it.remove();
            }
        }
        Iterator<Map.Entry<UUID, PendingTrapDrop>> dit = pendingTrapDrops.entrySet().iterator();
        while (dit.hasNext()) {
            PendingTrapDrop drop = dit.next().getValue();
            if (worldName == null || (drop.entity().isValid() && drop.entity().getWorld().getName().equals(worldName))) {
                if (drop.entity().isValid()) drop.entity().remove();
                dit.remove();
            }
        }
    }

    public void clearAllTraps() {
        clearWorldTraps(null);
        flyingRockets.clear();
    }

    public void registerRecipes() {
        registerRecipe("recipe_panzerfaust", createRocket(RocketType.PANZER),
            new String[]{"IGI", "CTC", "IGI"}, 'I', Material.IRON_INGOT, 'G', Material.GUNPOWDER, 'C', Material.COPPER_INGOT, 'T', Material.TNT);
        registerRecipe("recipe_cluster", createRocket(RocketType.CLUSTER),
            new String[]{"GTG", "TCT", "GTG"}, 'G', Material.GUNPOWDER, 'T', Material.TNT, 'C', Material.CROSSBOW);
        RecipeChoice.MaterialChoice coals = new RecipeChoice.MaterialChoice(Material.COAL, Material.CHARCOAL);
        RecipeChoice.MaterialChoice pickaxes = new RecipeChoice.MaterialChoice(
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
            Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE
        );
        registerRecipe("recipe_trap_mine", createTrap(TrapType.MINE),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.TNT, 'D', coals, 'E', Material.GUNPOWDER);
        registerRecipe("recipe_trap_pitfall", createTrap(TrapType.PITFALL),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.FLINT, 'D', Material.REDSTONE_TORCH, 'E', pickaxes);
        registerRecipe("recipe_trap_dread", createTrap(TrapType.DREAD),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.SLIME_BALL, 'D', Material.REDSTONE_TORCH, 'E', coals);
        registerRecipe("recipe_trap_reveal", createTrap(TrapType.REVEAL),
            new String[]{"DDD", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.REDSTONE_TORCH, 'C', Material.STRING, 'D', Material.QUARTZ);
        registerRecipe("recipe_tracker", createTracker(),
            new String[]{" R ", "RCR", " R "}, 'R', Material.REDSTONE, 'C', Material.COMPASS);
    }

    private void registerRecipe(String keyName, ItemStack result, String[] shape, Object... ingredients) {
        NamespacedKey key = new NamespacedKey(plugin, keyName);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        for (int i = 0; i < ingredients.length; i += 2) {
            char c = (Character) ingredients[i];
            Object val = ingredients[i + 1];
            if (val instanceof RecipeChoice choice) {
                recipe.setIngredient(c, choice);
            } else {
                recipe.setIngredient(c, (Material) val);
            }
        }
        Bukkit.addRecipe(recipe);
    }

    public ItemStack createTintedFood(Material baseFood, FoodVariant variant) {
        ItemStack stack = new ItemStack(baseFood, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(variant.label + " · " + baseFood.name().toLowerCase(Locale.ROOT), variant.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            bindPdc(stack, meta, "food", variant.name());
        }
        return stack;
    }

    public ItemStack createRocket(RocketType type) {
        ItemStack stack = new ItemStack(Material.CROSSBOW, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setUnbreakable(true);
            meta.setEnchantmentGlintOverride(true);
            meta.lore(List.of(
                Component.text("已装填特种弹头：右键发射（一次性消耗）", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Weapon | 武器", TextColor.color(0xFF7A7A)).decoration(TextDecoration.ITALIC, false)
            ));
            if (meta instanceof CrossbowMeta cm) {
                ItemStack fw = new ItemStack(Material.FIREWORK_ROCKET, 1);
                if (fw.getItemMeta() instanceof FireworkMeta fm) {
                    fm.setPower(1);
                    fm.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(Color.RED, Color.ORANGE).trail(true).build());
                    fw.setItemMeta(fm);
                }
                cm.setChargedProjectiles(List.of(fw));
            }
            bindPdc(stack, meta, "rocket", type.name());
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
            bindPdc(stack, meta, "trap", type.name());
        }
        return stack;
    }

    public ItemStack createInterfere(InterfereType type) {
        ItemStack stack = new ItemStack(type.baseMaterial, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(type.label, type.color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setEnchantmentGlintOverride(true);
            if (type == InterfereType.POLLUTION || type == InterfereType.CORRUPTION || type == InterfereType.EROSION || type == InterfereType.SHUFFLER) {
                meta.setUnbreakable(true);
            }
            meta.lore(List.of(
                Component.text("LEGACY | 遗物", TextColor.color(0x00E5C7), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("Weapon | 武器", TextColor.color(0xFF7A7A)).decoration(TextDecoration.ITALIC, false)
            ));
            bindPdc(stack, meta, "interfere", type.name());
        }
        return stack;
    }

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
            bindPdc(stack, meta, "infinite_block", mat.name());
        }
        return stack;
    }

    public ItemStack createInfiniteUtility(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "cobblestone" -> createInfiniteBlock(Material.COBBLESTONE, "无限圆石", "Evercobblestone", 0x9A9A9A);
            case "ladder" -> createInfiniteBlock(Material.LADDER, "无限梯子", "Everladder", 0xC98B4B);
            case "web" -> createInfiniteBlock(Material.COBWEB, "无限蜘蛛网", "Everweb", 0xD9D9D9);
            case "water" -> createInfiniteBucket(Material.WATER_BUCKET, "无限水桶", "Everwater", 0x3AA0FF, "清水不竭，取之不尽。", "Water that never runs dry.");
            case "lava" -> createInfiniteBucket(Material.LAVA_BUCKET, "无限熔岩桶", "Everlava", 0xFF7A1A, "熔流不竭，倾之不尽。", "An endless flow of lava.");
            case "milk" -> createInfiniteBucket(Material.MILK_BUCKET, "无限牛奶桶", "Evermilk", 0xF5F5DC, "喝完还有，永远新鲜。", "Always fresh, never empty.");
            case "snow" -> createInfiniteBucket(Material.POWDER_SNOW_BUCKET, "无限细雪桶", "Eversnow", 0xEAF6FF, "雪落无声，永不消融。", "Snow that stays soft, forever.");
            case "boat" -> {
                ItemStack stack = new ItemStack(Material.OAK_BOAT, 1);
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    TextColor tc = TextColor.color(0xC69A5B);
                    meta.displayName(Component.text("无限船 | Everboat", tc, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
                    meta.setMaxStackSize(1);
                    meta.setEnchantmentGlintOverride(true);
                    meta.lore(List.of(
                        Component.text("右键放置橡木船，不会被消耗。", tc).decoration(TextDecoration.ITALIC, false),
                        Component.text("IRIDESCENT | 异色", TextColor.color(0xED4B86), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false),
                        Component.text("Infinite | 无限", TextColor.color(0xE0FF63)).decoration(TextDecoration.ITALIC, false)
                    ));
                    bindPdc(stack, meta, "infinite_boat", "BOAT");
                }
                yield stack;
            }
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
                    bindPdc(stack, meta, "infinite_wind", "WIND");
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
            bindPdc(stack, meta, "infinite_bucket", mat.name());
        }
        return stack;
    }

    public ItemStack createTracker() {
        ItemStack stack = new ItemStack(Material.COMPASS, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("追踪指针 | Tracking Pointer", TextColor.color(0x6FE7FF), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.setEnchantmentGlintOverride(true);
            bindPdc(stack, meta, "tracker", "TRACKER");
        }
        return stack;
    }

    public String resolveCustomWeaponName(Player attacker, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (kind == null) return null;
        String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return kind;
        try {
            return switch (kind) {
                case "rocket" -> RocketType.valueOf(sub).label;
                case "trap" -> TrapType.valueOf(sub).label;
                case "interfere" -> InterfereType.valueOf(sub).label;
                case "ingot_sword" -> "锭刀 (" + sub + ")";
                default -> null;
            };
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public void tick() {
        // 1. 检测丢出落地的陷阱掉落物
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

        // 2. 陷阱武装（20 tick = 1 秒）与隐蔽触发检测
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

            World w = trap.loc.getWorld();
            if (w == null) {
                it.remove();
                continue;
            }
            double radiusSq = trap.type.radius * trap.type.radius;
            Player nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Player p : w.getPlayers()) {
                if (p.getGameMode() == GameMode.SPECTATOR) continue;
                if (p.getUniqueId().equals(trap.owner)) continue;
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
                if (owner != null) owner.hideBossBar(trap.bossBar);
                it.remove();
            }
        }

        // 3. 追踪指针更新（每 10 tick 刷新，同时更新 CompassMeta 磁石指向）
        trackerTickCounter++;
        if (trackerTickCounter % 10 != 0) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isCombatAllowed(p)) continue;
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (!hand.hasItemMeta()) continue;
            if (!"tracker".equals(hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) continue;
            Player nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Player other : p.getWorld().getPlayers()) {
                if (other.equals(p) || other.getGameMode() == GameMode.SPECTATOR) continue;
                double d2 = other.getLocation().distanceSquared(p.getLocation());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    nearest = other;
                }
            }
            if (nearest != null) {
                p.setCompassTarget(nearest.getLocation());
                if (hand.getItemMeta() instanceof CompassMeta cm) {
                    cm.setLodestone(nearest.getLocation());
                    cm.setLodestoneTracked(false);
                    hand.setItemMeta(cm);
                }
                p.sendActionBar(Component.text(
                    String.format("追踪目标：%s（距离 %.1f 格）", nearest.getName(), Math.sqrt(bestDistSq)),
                    NamedTextColor.AQUA
                ));
            }
        }
    }

    // =========================================================================
    // 原生 1:1 战利品表 & 工作台配方统一桥接（优先基于 custom_data 精确识别）
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNativeLootGenerate(LootGenerateEvent event) {
        if (!"pubb".equals(event.getLootTable().getKey().getNamespace())) return;
        List<ItemStack> loot = event.getLoot();
        for (int i = 0; i < loot.size(); i++) {
            ItemStack item = loot.get(i);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            ItemStack bridged = bridgeNativeItem(item);
            if (bridged != item) {
                loot.set(i, bridged);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraftNativeItem(CraftItemEvent event) {
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir() || !result.hasItemMeta()) return;
        ItemStack bridged = bridgeNativeItem(result);
        if (bridged != result) {
            event.setCurrentItem(bridged);
        }
    }

    /**
     * 读取原生 JSON 生成物品的 custom_data（通过 getAsComponentString() 零反射安全解析），
     * 仅附加 PDC 标记，保留原版物品的全部外观、附魔、item_model、charged_projectiles 等组件。
     */
    public ItemStack bridgeNativeItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return item;
        ItemMeta meta = item.getItemMeta();
        String comp = safeComponentString(meta);
        String name = plainName(meta);

        // 1. 铁拳 & 全部 7 种扩展火箭筒（保留原版已装填烟花弩外观，射出时由 EntityShootBowEvent 拦截替换弹头）
        RocketType rocket = detectNativeRocket(comp, name);
        if (rocket != null) {
            bindPdc(item, meta, "rocket", rocket.name());
            return item;
        }

        // 2. 异色食物（rims_food: "fast" | "hearty" | "mystic"）
        if (comp.contains("rims_food:\"fast\"") || comp.contains("rims_food: \"fast\"")) {
            bindPdc(item, meta, "food", FoodVariant.FAST.name());
            return item;
        }
        if (comp.contains("rims_food:\"hearty\"") || comp.contains("rims_food: \"hearty\"")) {
            bindPdc(item, meta, "food", FoodVariant.HEARTY.name());
            return item;
        }
        if (comp.contains("rims_food:\"mystic\"") || comp.contains("rims_food: \"mystic\"")) {
            bindPdc(item, meta, "food", FoodVariant.MYSTIC.name());
            return item;
        }

        // 3. 4 种原版落地陷阱
        if (name.contains("地雷 | Mine") || comp.contains("rims:trap_mine")) {
            bindPdc(item, meta, "trap", TrapType.MINE.name());
            return item;
        }
        if (name.contains("陷坑 | Pitfall") || comp.contains("rims:trap_pitfall")) {
            bindPdc(item, meta, "trap", TrapType.PITFALL.name());
            return item;
        }
        if (name.contains("迟滞陷阱 | Dread Mine") || comp.contains("rims:trap_dread")) {
            bindPdc(item, meta, "trap", TrapType.DREAD.name());
            return item;
        }
        if (name.contains("显形陷阱 | Reveal Mine") || comp.contains("rims:trap_reveal")) {
            bindPdc(item, meta, "trap", TrapType.REVEAL.name());
            return item;
        }

        // 4. 追踪指针 / 通缉令 / 阿拉丁神灯 / 可投掷火焰弹 / 可投掷 TNT / 时不我待 / 四把锭刀
        if (comp.contains("rims_tracker") || name.contains("追踪指针 | Tracking Pointer")) {
            bindPdc(item, meta, "tracker", "TRACKER");
            return item;
        }
        if (comp.contains("rims_wanted") || name.contains("通缉令 | Wanted Poster")) {
            bindPdc(item, meta, "wanted", "WANTED");
            return item;
        }
        if (comp.contains("rims_lamp") || name.contains("阿拉丁神灯")) {
            bindPdc(item, meta, "lamp", "LAMP");
            return item;
        }
        if (comp.contains("rims:throwable_fire_charge") || comp.contains("consume_trigger_fire_charge")) {
            bindPdc(item, meta, "throwable_fire", "FIRE");
            return item;
        }
        if (comp.contains("rims:throwable_tnt") || comp.contains("consume_trigger_throwable_tnt")) {
            bindPdc(item, meta, "throwable_tnt", "TNT");
            return item;
        }
        if (comp.contains("rims_not_today") || name.contains("时不我待 | Not Today")) {
            bindPdc(item, meta, "not_today", "TOTEM");
            return item;
        }
        if (comp.contains("rims_ingot_sword:\"copper\"")) {
            bindPdc(item, meta, "ingot_sword", "COPPER");
            return item;
        }
        if (comp.contains("rims_ingot_sword:\"iron\"")) {
            bindPdc(item, meta, "ingot_sword", "IRON");
            return item;
        }
        if (comp.contains("rims_ingot_sword:\"gold\"")) {
            bindPdc(item, meta, "ingot_sword", "GOLD");
            return item;
        }
        if (comp.contains("rims_ingot_sword:\"diamond\"")) {
            bindPdc(item, meta, "ingot_sword", "DIAMOND");
            return item;
        }

        // 5. 无限船 / 无限风弹 / 无限桶 / 27+2 种无限方块
        if (comp.contains("rims_infinite:\"boat\"") || name.contains("无限船 | Everboat")) {
            bindPdc(item, meta, "infinite_boat", "BOAT");
            return item;
        }
        if (comp.contains("rims_infinite:\"wind_charge\"") || name.contains("无限风弹")) {
            bindPdc(item, meta, "infinite_wind", "WIND");
            return item;
        }
        if (name.contains("无限水桶") || name.contains("无限熔岩桶") || name.contains("无限牛奶桶") || name.contains("无限细雪桶")) {
            bindPdc(item, meta, "infinite_bucket", item.getType().name());
            return item;
        }
        if ((comp.contains("rims_infinite") || hasLoreText(meta, "Infinite | 无限")) && item.getType().isBlock()) {
            bindPdc(item, meta, "infinite_block", item.getType().name());
            return item;
        }

        // 6. 6 种原版遗物干扰武器（一一对应，绝不混用）
        if (name.contains("麒麟弓 | Qilin Bow") || comp.contains("interfere_qilin")) {
            bindPdc(item, meta, "interfere", InterfereType.QILIN.name());
            return item;
        }
        if (name.contains("除你武器 | Disarm") || comp.contains("interfere_disarm")) {
            bindPdc(item, meta, "interfere", InterfereType.DISARM.name());
            return item;
        }
        if (name.contains("污染之剑 | Pollution Blade") || comp.contains("interfere_pollution")) {
            bindPdc(item, meta, "interfere", InterfereType.POLLUTION.name());
            return item;
        }
        if (name.contains("腐化 | Corruption") || comp.contains("interfere_corruption")) {
            bindPdc(item, meta, "interfere", InterfereType.CORRUPTION.name());
            return item;
        }
        if (name.contains("侵蚀 | Erosion") || comp.contains("interfere_erosion")) {
            bindPdc(item, meta, "interfere", InterfereType.EROSION.name());
            return item;
        }
        if (name.contains("背包整理大师 | Inventory Shuffler") || comp.contains("interfere_shuffler")) {
            bindPdc(item, meta, "interfere", InterfereType.SHUFFLER.name());
            return item;
        }

        // 7. 需要插件事件驱动的特色神器（仅附加 loot_id PDC，不覆盖原版材质/附魔；不触碰 C4 重生锚与 Got to Go 击退X烈焰棒）
        if (name.contains("诸葛连弩")) {
            ItemStack bridged = plugin.createItem("repeater_crossbow");
            return bridged != null ? bridged : item;
        }
        if (name.contains("筑墙砖") || comp.contains("rims:wall_brick")) {
            bindArtifactId(item, meta, "wall_brick");
            return item;
        }
        if (name.contains("铺路鸡蛋") || comp.contains("rims:paving_egg")) {
            bindArtifactId(item, meta, "paving_egg");
            return item;
        }
        if (name.contains("救援平台") || comp.contains("rims:rescue_platform")) {
            bindArtifactId(item, meta, "rescue_platform");
            return item;
        }
        if (comp.contains("rims_mushroom:\"grow\"") || name.contains("膨大菇") || name.contains("放大蘑菇")) {
            bindArtifactId(item, meta, "grow_mushroom");
            return item;
        }
        if (comp.contains("rims_mushroom:\"shrink\"") || name.contains("缩小菇") || name.contains("缩小蘑菇")) {
            bindArtifactId(item, meta, "shrink_mushroom");
            return item;
        }

        return item;
    }

    private void bindArtifactId(ItemStack item, ItemMeta meta, String artifactId) {
        meta.getPersistentDataContainer().set(plugin.registry().itemIdKey(), PersistentDataType.STRING, artifactId);
        item.setItemMeta(meta);
    }

    private RocketType detectNativeRocket(String comp, String name) {
        if (comp.contains("rims:panzerfaust") || name.contains("铁拳火箭筒") || name.contains("Panzerfaust")) {
            return RocketType.PANZER;
        }
        if (comp.contains("rims:rocket_cluster") || name.contains("集束火箭筒") || name.contains("Cluster Launcher")) {
            return RocketType.CLUSTER;
        }
        if (comp.contains("rims:rocket_cobweb") || name.contains("盘丝火箭筒") || name.contains("Cobweb Launcher")) {
            return RocketType.COBWEB;
        }
        if (comp.contains("rims:rocket_emt") || name.contains("EMT火箭筒") || name.contains("EMT 火箭筒") || name.contains("EMT Launcher")) {
            return RocketType.EMT;
        }
        if (comp.contains("rims:rocket_impact") || name.contains("冲击火箭筒") || name.contains("Impact Launcher")) {
            return RocketType.IMPACT;
        }
        if (comp.contains("rims:rocket_purifier") || name.contains("净化火箭筒") || name.contains("Purifier Launcher")) {
            return RocketType.PURIFIER;
        }
        if (comp.contains("rims:rocket_shockwave") || name.contains("震爆火箭筒") || name.contains("Shockwave Launcher")) {
            return RocketType.SHOCKWAVE;
        }
        if (comp.contains("rims:rocket_warp") || name.contains("传送火箭筒") || name.contains("Warp Launcher")) {
            return RocketType.WARP;
        }
        return null;
    }

    private RocketType resolveRocketFromItem(ItemStack item) {
        if (item == null || item.getType() != Material.CROSSBOW || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if ("rocket".equals(meta.getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) {
            String sub = meta.getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
            if (sub != null) {
                try { return RocketType.valueOf(sub); } catch (IllegalArgumentException ignored) {}
            }
        }
        return detectNativeRocket(safeComponentString(meta), plainName(meta));
    }

    // =========================================================================
    // 弩发射拦截：彻底解决“铁拳发射出去是一般烟花” & 支持全部 8 种原版火箭筒 + 麒麟弓箭矢标记
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShootCrossbowOrQilin(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        if (!isCombatAllowed(p)) return;
        ItemStack bow = event.getBow();
        if (bow == null || !bow.hasItemMeta()) return;

        // 1. 铁拳 / 7 种扩展火箭筒：立即销毁原版预装烟花并射出真正的特种弹头
        RocketType rType = resolveRocketFromItem(bow);
        if (rType != null) {
            event.getProjectile().remove();
            event.setConsumeItem(false);
            launchRocketProjectile(p, rType);

            EquipmentSlot hand = event.getHand();
            int heldSlot = p.getInventory().getHeldItemSlot();
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!p.isOnline()) return;
                ItemStack cur = hand == EquipmentSlot.OFF_HAND
                    ? p.getInventory().getItemInOffHand()
                    : p.getInventory().getItem(heldSlot);
                if (resolveRocketFromItem(cur) == rType) {
                    if (cur.getAmount() > 1) {
                        cur.setAmount(cur.getAmount() - 1);
                    } else if (hand == EquipmentSlot.OFF_HAND) {
                        p.getInventory().setItemInOffHand(null);
                    } else {
                        p.getInventory().setItem(heldSlot, null);
                    }
                    p.updateInventory();
                }
            });
            return;
        }

        // 2. 麒麟弓：给射出的箭矢打上 PDC 标记
        if (bow.getType() == Material.BOW && isInterfereOf(bow, InterfereType.QILIN)) {
            if (event.getProjectile() instanceof Arrow arrow) {
                arrow.getPersistentDataContainer().set(qilinArrowKey, PersistentDataType.BYTE, (byte) 1);
            }
        }
    }

    private void launchRocketProjectile(Player p, RocketType type) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Projectile proj;
        if (type == RocketType.WARP || type == RocketType.PURIFIER || type == RocketType.COBWEB || type == RocketType.EMT) {
            Snowball sb = p.launchProjectile(Snowball.class, dir.clone().multiply(type == RocketType.WARP ? 2.4 : 1.9));
            sb.setGravity(false);
            sb.setShooter(p);
            proj = sb;
        } else {
            Fireball fb = p.launchProjectile(Fireball.class, dir.clone().multiply(2.0));
            fb.setYield(0.0f);
            fb.setIsIncendiary(false);
            fb.setShooter(p);
            proj = fb;
        }

        FlyingRocket state = new FlyingRocket(type, p.getUniqueId(), p.getLocation().clone());
        flyingRockets.put(proj.getUniqueId(), state);
        p.playSound(eye, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.2f, type == RocketType.PANZER ? 0.75f : 1.15f);

        // 飞行尾迹与安全落点追踪（供 WARP 传送使用，同时防止无重力弹体永飞）
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                ticks++;
                if (proj.isDead() || !proj.isValid() || ticks > 120) {
                    if (ticks > 120 && proj.isValid()) {
                        flyingRockets.remove(proj.getUniqueId());
                        proj.remove();
                    }
                    cancel();
                    return;
                }
                Location cur = proj.getLocation();
                if (cur.getBlock().isPassable() && cur.clone().add(0, 1, 0).getBlock().isPassable()) {
                    state.lastSafeLoc = cur.clone();
                }
                Particle trail = switch (type) {
                    case PANZER -> Particle.LARGE_SMOKE;
                    case CLUSTER -> Particle.FLAME;
                    case COBWEB -> Particle.CLOUD;
                    case EMT -> Particle.ELECTRIC_SPARK;
                    case IMPACT -> Particle.GUST;
                    case PURIFIER -> Particle.END_ROD;
                    case SHOCKWAVE -> Particle.SONIC_BOOM;
                    case WARP -> Particle.PORTAL;
                };
                cur.getWorld().spawnParticle(trail, cur, type == RocketType.SHOCKWAVE ? 1 : 4, 0.08, 0.08, 0.08, 0.01);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        FlyingRocket fr = flyingRockets.remove(event.getEntity().getUniqueId());
        if (fr == null) return;
        Location hit = event.getEntity().getLocation();
        World w = hit.getWorld();
        if (w == null || w.getName().equals("lobby")) return;
        Player shooter = Bukkit.getPlayer(fr.shooterId);

        switch (fr.type) {
            case PANZER -> {
                if (shooter != null) {
                    w.createExplosion(shooter, hit, 5.0f, false, true);
                } else {
                    w.createExplosion(hit, 5.0f, false, true);
                }
            }
            case CLUSTER -> {
                w.spawnParticle(Particle.EXPLOSION, hit, 2);
                w.playSound(hit, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.1f);
                double[][] dirs = {{0.30, 0.30}, {-0.30, 0.30}, {0.30, -0.30}, {-0.30, -0.30}};
                for (double[] d : dirs) {
                    TNTPrimed tnt = (TNTPrimed) w.spawnEntity(hit.clone().add(0, 0.5, 0), EntityType.TNT);
                    tnt.setFuseTicks(60);
                    tnt.setVelocity(new Vector(d[0], 0.35, d[1]));
                    if (shooter != null) tnt.setSource(shooter);
                }
            }
            case COBWEB -> {
                w.playSound(hit, Sound.BLOCK_COBWEB_PLACE, 1.4f, 0.8f);
                int r = 4;
                int bx = hit.getBlockX(), by = hit.getBlockY(), bz = hit.getBlockZ();
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -r; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx * dx + dy * dy + dz * dz > r * r) continue;
                            if (rng.nextDouble() >= 0.30) continue;
                            Block b = w.getBlockAt(bx + dx, by + dy, bz + dz);
                            if ((b.isPassable() || b.getType().isAir()) && !PITFALL_PROTECTED.contains(b.getType())) {
                                b.setType(Material.COBWEB, false);
                            }
                        }
                    }
                }
            }
            case EMT -> {
                w.spawnParticle(Particle.ELECTRIC_SPARK, hit, 60, 3.0, 2.0, 3.0, 0.2);
                w.playSound(hit, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.6f);
                for (Player victim : hit.getNearbyPlayers(7.0)) {
                    if (victim.getGameMode() == GameMode.SPECTATOR) continue;
                    Vector delta = victim.getLocation().toVector().subtract(hit.toVector());
                    Vector knock = delta.lengthSquared() < 1e-6 ? new Vector(0, 0.8, 0) : delta.normalize().multiply(1.4).setY(0.6);
                    victim.setVelocity(knock);
                    PlayerInventory inv = victim.getInventory();
                    for (int i = 0; i < inv.getSize(); i++) {
                        ItemStack s = inv.getItem(i);
                        if (s != null && !s.getType().isAir()) {
                            w.dropItemNaturally(victim.getLocation(), s.clone());
                            inv.setItem(i, null);
                        }
                    }
                    victim.updateInventory();
                    victim.sendMessage(Component.text("[EMT 火箭筒] 强电磁脉冲震落了你的全部物品！", NamedTextColor.BLUE, TextDecoration.BOLD));
                }
            }
            case IMPACT -> {
                w.spawnParticle(Particle.EXPLOSION_EMITTER, hit, 1);
                w.playSound(hit, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 2.0f, 0.6f);
                for (LivingEntity ent : hit.getNearbyLivingEntities(8.0)) {
                    if (ent instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) continue;
                    double dist = ent.getLocation().distance(hit);
                    if (dist <= 6.0) {
                        if (shooter != null) ent.damage(12.0, shooter);
                        else ent.damage(12.0);
                    }
                    Vector delta = ent.getLocation().toVector().subtract(hit.toVector());
                    Vector knock = delta.lengthSquared() < 1e-6 ? new Vector(0, 1.2, 0) : delta.normalize().multiply(2.0).setY(0.9);
                    ent.setVelocity(knock);
                }
            }
            case PURIFIER -> {
                w.spawnParticle(Particle.END_ROD, hit, 60, 2.5, 1.5, 2.5, 0.1);
                w.playSound(hit, Sound.BLOCK_BEACON_ACTIVATE, 1.2f, 1.5f);
                for (LivingEntity ent : hit.getNearbyLivingEntities(6.0)) {
                    if (ent instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) continue;
                    for (PotionEffect ef : new ArrayList<>(ent.getActivePotionEffects())) {
                        ent.removePotionEffect(ef.getType());
                    }
                    if (ent instanceof Player p) {
                        p.sendMessage(Component.text("[净化火箭筒] 你的所有状态效果已被清除！", NamedTextColor.AQUA));
                    }
                }
            }
            case SHOCKWAVE -> {
                w.spawnParticle(Particle.SONIC_BOOM, hit, 3, 1.0, 1.0, 1.0, 0.0);
                w.playSound(hit, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.4f, 1.0f);
                for (LivingEntity ent : hit.getNearbyLivingEntities(5.0)) {
                    if (ent instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) continue;
                    if (shooter != null) ent.damage(6.0, shooter);
                    else ent.damage(6.0);
                    Vector delta = ent.getLocation().toVector().subtract(hit.toVector());
                    Vector knock = delta.lengthSquared() < 1e-6 ? new Vector(0, 0.8, 0) : delta.normalize().multiply(1.4).setY(0.7);
                    ent.setVelocity(knock);
                    ent.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 280, 9, false, false));
                    ent.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 280, 0, false, false));
                    ent.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 280, 0, false, false));
                }
            }
            case WARP -> {
                if (shooter != null && shooter.isOnline() && shooter.getWorld().equals(w)) {
                    Location dest = fr.lastSafeLoc != null ? fr.lastSafeLoc.clone() : hit.clone().add(0, 1.0, 0);
                    dest.setYaw(shooter.getLocation().getYaw());
                    dest.setPitch(shooter.getLocation().getPitch());
                    shooter.teleport(dest);
                    shooter.setFallDistance(0f);
                    w.spawnParticle(Particle.PORTAL, dest, 40, 0.5, 1.0, 0.5, 0.2);
                    w.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1.2f, 1.0f);
                }
            }
        }
    }

    // =========================================================================
    // 消耗品：异色食物 / 无限牛奶桶 / 通缉令 / 阿拉丁神灯 / 可投掷火球&TNT
    // =========================================================================

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player p = event.getPlayer();
        if (!isCombatAllowed(p)) return;
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (kind == null) return;

        switch (kind) {
            case "infinite_bucket" -> event.setReplacement(item.clone());
            case "wanted" -> triggerWantedPoster(p);
            case "lamp" -> triggerAladdinsLamp(p);
            case "throwable_fire" -> launchThrowableFireCharge(p);
            case "throwable_tnt" -> launchThrowableTnt(p);
            case "food" -> {
                String sub = item.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
                if (sub == null) return;
                FoodVariant variant;
                try { variant = FoodVariant.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
                switch (variant) {
                    case FAST -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, false, false));
                    case HEARTY -> p.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, 20, 1, false, false));
                    case MYSTIC -> {
                        PotionEffectType[] pool = {
                            PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST,
                            PotionEffectType.REGENERATION, PotionEffectType.RESISTANCE, PotionEffectType.INVISIBILITY
                        };
                        int dur = ThreadLocalRandom.current().nextInt(10, 31) * 20;
                        p.addPotionEffect(new PotionEffect(pool[ThreadLocalRandom.current().nextInt(pool.length)], dur, 0, false, false));
                    }
                }
            }
            default -> {}
        }
    }

    private void triggerWantedPoster(Player p) {
        int count = 0;
        for (Player other : p.getWorld().getPlayers()) {
            if (other.equals(p) || other.getGameMode() == GameMode.SPECTATOR) continue;
            other.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, false, false));
            count++;
        }
        p.playSound(p.getLocation(), Sound.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0f, 1.0f);
        p.sendActionBar(Component.text("通缉令：已高亮全图 " + count + " 名对手（5 秒）！", NamedTextColor.GOLD, TextDecoration.BOLD));
    }

    private void triggerAladdinsLamp(Player p) {
        PlayerInventory inv = p.getInventory();
        if (inv.getHelmet() == null) inv.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
        if (inv.getChestplate() == null) inv.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
        if (inv.getLeggings() == null) inv.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
        if (inv.getBoots() == null) inv.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
        inv.addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
        p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 30, 0.5, 0.8, 0.5, 0.15);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
        p.sendActionBar(Component.text("阿拉丁神灯：已为你补齐缺失护甲并赐予金苹果！", NamedTextColor.GOLD, TextDecoration.BOLD));
    }

    private void launchThrowableFireCharge(Player p) {
        Location eye = p.getEyeLocation();
        Fireball fb = p.launchProjectile(Fireball.class, eye.getDirection().normalize().multiply(1.5));
        fb.setYield(2.0f);
        fb.setIsIncendiary(true);
        fb.setShooter(p);
        p.playSound(eye, Sound.ITEM_FIRECHARGE_USE, 1.0f, 1.0f);
    }

    private void launchThrowableTnt(Player p) {
        Location eye = p.getEyeLocation();
        TNTPrimed tnt = (TNTPrimed) p.getWorld().spawnEntity(eye, EntityType.TNT);
        tnt.setFuseTicks(45);
        tnt.setVelocity(eye.getDirection().normalize().multiply(1.1));
        tnt.setSource(p);
        p.playSound(eye, Sound.ENTITY_TNT_PRIMED, 1.0f, 1.1f);
    }

    // =========================================================================
    // 陷阱丢出布置 / 无限方块 / 无限桶 / 无限风弹 / 无限船
    // =========================================================================

    @EventHandler(ignoreCancelled = true)
    public void onDropItem(PlayerDropItemEvent event) {
        Player p = event.getPlayer();
        if (!isCombatAllowed(p)) return;
        ItemStack stack = event.getItemDrop().getItemStack();
        if (!stack.hasItemMeta()) return;
        String kind = stack.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (!"trap".equals(kind)) return;
        String sub = stack.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (sub == null) return;
        TrapType type;
        try { type = TrapType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
        Item dropped = event.getItemDrop();
        dropped.setPickupDelay(20);
        pendingTrapDrops.put(dropped.getUniqueId(), new PendingTrapDrop(dropped, p.getUniqueId(), type));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceInfiniteBlock(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (!isCombatAllowed(p)) return;
        ItemStack used = event.getItemInHand();
        if (!used.hasItemMeta()) return;
        if (!"infinite_block".equals(used.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) return;
        ItemStack restored = used.clone();
        restored.setAmount(1);
        EquipmentSlot hand = event.getHand();
        int slot = p.getInventory().getHeldItemSlot();
        Material expectedMat = used.getType();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            if (hand == EquipmentSlot.OFF_HAND) {
                ItemStack cur = p.getInventory().getItemInOffHand();
                if (cur.getType().isAir() || cur.getType() == expectedMat) {
                    p.getInventory().setItemInOffHand(restored);
                }
            } else {
                ItemStack cur = p.getInventory().getItem(slot);
                if (cur == null || cur.getType().isAir() || cur.getType() == expectedMat) {
                    p.getInventory().setItem(slot, restored);
                }
            }
            p.updateInventory();
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEmptyInfiniteBucket(PlayerBucketEmptyEvent event) {
        Player p = event.getPlayer();
        if (!isCombatAllowed(p)) return;
        ItemStack used = event.getHand() == EquipmentSlot.OFF_HAND
            ? p.getInventory().getItemInOffHand()
            : p.getInventory().getItemInMainHand();
        if (!used.hasItemMeta()) return;
        if (!"infinite_bucket".equals(used.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) return;
        ItemStack kept = used.clone();
        kept.setAmount(1);
        event.setItemStack(kept);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        Player p = event.getPlayer();
        if (!isCombatAllowed(p)) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        if (kind == null) return;

        if ("infinite_wind".equals(kind)) {
            event.setCancelled(true);
            Material cdMat = item.getType();
            if (p.hasCooldown(cdMat)) return;
            p.setCooldown(cdMat, 7);
            WindCharge wc = p.launchProjectile(WindCharge.class, p.getEyeLocation().getDirection().normalize().multiply(1.5));
            wc.setShooter(p);
            p.playSound(p.getLocation(), Sound.ENTITY_WIND_CHARGE_THROW, 1.0f, 1.0f);
            return;
        }

        if ("infinite_boat".equals(kind)) {
            event.setCancelled(true);
            Material cdMat = item.getType();
            if (p.hasCooldown(cdMat)) return;
            Block clicked = event.getClickedBlock();
            Location spawnLoc = clicked != null
                ? clicked.getRelative(event.getBlockFace()).getLocation().add(0.5, 0.1, 0.5)
                : p.getLocation().add(p.getLocation().getDirection().multiply(2.0));
            spawnLoc.setYaw(p.getLocation().getYaw());
            p.getWorld().spawn(spawnLoc, Boat.class);
            p.setCooldown(cdMat, 10);
            p.playSound(spawnLoc, Sound.BLOCK_WOOD_PLACE, 1.0f, 1.0f);
        }
    }

    // =========================================================================
    // 6 种遗物干扰武器（含麒麟弓箭矢触发）+ 四把锭刀动态加攻 + 时不我待背包免死
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCombatHit(EntityDamageByEntityEvent event) {
        // 1. 麒麟弓：箭矢命中玩家，从 40 格销毁 1 件非手持装备/武器/工具
        if (event.getDamager() instanceof Arrow arrow
            && arrow.getPersistentDataContainer().has(qilinArrowKey, PersistentDataType.BYTE)
            && event.getEntity() instanceof Player victim
            && isCombatAllowed(victim)) {
            Player attacker = arrow.getShooter() instanceof Player p ? p : null;
            applyQilinArrow(attacker, victim);
            return;
        }

        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!isCombatAllowed(attacker)) return;
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (!hand.hasItemMeta()) return;
        String kind = hand.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING);
        String sub = hand.getItemMeta().getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING);
        if (kind == null || sub == null) return;

        // 2. 四把锭刀：按背包中对应金属锭数量附加伤害（上限 +20）
        if ("ingot_sword".equals(kind)) {
            Material ingotMat = switch (sub) {
                case "COPPER" -> Material.COPPER_INGOT;
                case "IRON" -> Material.IRON_INGOT;
                case "GOLD" -> Material.GOLD_INGOT;
                case "DIAMOND" -> Material.DIAMOND;
                default -> null;
            };
            if (ingotMat != null) {
                int ingots = 0;
                for (ItemStack s : attacker.getInventory().getContents()) {
                    if (s != null && s.getType() == ingotMat) ingots += s.getAmount();
                }
                double bonus = Math.min(20.0, ingots * 0.5);
                if (bonus > 0) {
                    event.setDamage(event.getDamage() + bonus);
                }
            }
            return;
        }

        // 3. 近战干扰武器（除你武器 / 污染之剑 / 腐化 / 侵蚀 / 整理大师）
        if ("interfere".equals(kind) && event.getEntity() instanceof Player victim && isCombatAllowed(victim)) {
            InterfereType type;
            try { type = InterfereType.valueOf(sub); } catch (IllegalArgumentException ex) { return; }
            if (type == InterfereType.QILIN) return; // 麒麟弓仅箭矢触发
            boolean triggered = applyMeleeInterfere(type, attacker, victim);
            // 仅「除你武器」命中后消耗本体，其余 4 把干扰剑均为不可破坏无限次
            if (triggered && type == InterfereType.DISARM) {
                hand.setAmount(hand.getAmount() - 1);
            }
        }
    }

    /**
     * 时不我待 | Not Today：放在背包任意格子即可免死一次。
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLethalNotToday(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        if (!isCombatAllowed(p)) return;
        if (p.getHealth() - event.getFinalDamage() > 0.0) return;

        PlayerInventory inv = p.getInventory();
        int foundSlot = -1;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s != null && s.hasItemMeta()
                && "not_today".equals(s.getItemMeta().getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))) {
                foundSlot = i;
                break;
            }
        }
        if (foundSlot < 0) return;

        event.setCancelled(true);
        ItemStack totem = inv.getItem(foundSlot);
        if (totem != null) {
            if (totem.getAmount() > 1) totem.setAmount(totem.getAmount() - 1);
            else inv.setItem(foundSlot, null);
        }
        p.setHealth(Math.min(p.getMaxHealth(), 4.0));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 160, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 400, 0));
        p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.25);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 1.2f, 1.0f);
        p.sendActionBar(Component.text("时不我待！触发背包免死！", NamedTextColor.GOLD, TextDecoration.BOLD));
    }

    private void applyQilinArrow(Player attacker, Player victim) {
        PlayerInventory inv = victim.getInventory();
        int held = inv.getHeldItemSlot();
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            if (i == held) continue;
            ItemStack s = inv.getItem(i);
            if (s == null || s.getType().isAir()) continue;
            String n = s.getType().name();
            if (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS")
                || n.endsWith("_SWORD") || n.endsWith("_AXE") || n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL")
                || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("SHIELD") || n.equals("TRIDENT") || n.equals("MACE")) {
                candidates.add(i);
            }
        }
        if (candidates.isEmpty()) return;
        int targetSlot = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        inv.setItem(targetSlot, null);
        victim.updateInventory();
        victim.sendMessage(Component.text("[麒麟弓] 你的 1 件装备/武器被箭矢摧毁了！", NamedTextColor.GOLD));
        if (attacker != null) {
            attacker.sendMessage(Component.text("[麒麟弓] 成功摧毁了对方 1 件非手持装备！", NamedTextColor.GOLD));
        }
    }

    private boolean applyMeleeInterfere(InterfereType type, Player attacker, Player victim) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        PlayerInventory inv = victim.getInventory();
        switch (type) {
            case SHUFFLER -> {
                List<ItemStack> bag = new ArrayList<>(36);
                for (int i = 0; i < 36; i++) bag.add(inv.getItem(i));
                Collections.shuffle(bag, rng);
                for (int i = 0; i < 36; i++) inv.setItem(i, bag.get(i));
                victim.updateInventory();
                victim.sendMessage(Component.text("[干扰] 你的全部 36 格背包已被整理大师打乱！", NamedTextColor.YELLOW));
                return true;
            }
            case EROSION -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 0; i < 36; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s != null && !s.getType().isAir()) occupied.add(i);
                }
                if (occupied.isEmpty()) return false;
                int slot = occupied.get(rng.nextInt(occupied.size()));
                ItemStack s = inv.getItem(slot);
                if (s != null) {
                    if (s.getAmount() > 1) s.setAmount(s.getAmount() - 1);
                    else inv.setItem(slot, null);
                }
                victim.updateInventory();
                victim.sendMessage(Component.text("[干扰] 侵蚀摧毁了你背包中的 1 个物品！", NamedTextColor.RED));
                return true;
            }
            case CORRUPTION -> {
                List<Integer> occupied = new ArrayList<>();
                for (int i = 0; i < 36; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s != null && !s.getType().isAir() && s.getType() != Material.SOUL_SAND && s.getType() != Material.SOUL_SOIL) {
                        occupied.add(i);
                    }
                }
                if (occupied.isEmpty()) return false;
                int slot = occupied.get(rng.nextInt(occupied.size()));
                ItemStack s = inv.getItem(slot);
                Material soul = rng.nextBoolean() ? Material.SOUL_SAND : Material.SOUL_SOIL;
                if (s != null) {
                    if (s.getAmount() > 1) {
                        s.setAmount(s.getAmount() - 1);
                        inv.addItem(new ItemStack(soul, 1));
                    } else {
                        inv.setItem(slot, new ItemStack(soul, 1));
                    }
                }
                victim.updateInventory();
                victim.sendMessage(Component.text("[干扰] 腐化将你背包中的 1 件物品转化为了灵魂方块！", NamedTextColor.DARK_PURPLE));
                return true;
            }
            case POLLUTION -> {
                ItemStack junk = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE, 1);
                ItemMeta jm = junk.getItemMeta();
                if (jm != null) {
                    jm.displayName(Component.text("污染物", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
                    jm.setMaxStackSize(1);
                    junk.setItemMeta(jm);
                }
                for (int i = 0; i < 36; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s == null || s.getType().isAir()) {
                        inv.setItem(i, junk);
                        victim.updateInventory();
                        victim.sendMessage(Component.text("[干扰] 污染之剑向你的背包塞入了不可堆叠污染物！", NamedTextColor.GRAY));
                        return true;
                    }
                }
                return false;
            }
            case DISARM -> {
                boolean hadMain = !inv.getItemInMainHand().getType().isAir();
                boolean hadOff = !inv.getItemInOffHand().getType().isAir();
                if (!hadMain && !hadOff) return false;
                inv.setItemInMainHand(null);
                inv.setItemInOffHand(null);
                victim.updateInventory();
                victim.sendMessage(Component.text("[除你武器] 你的主手与副手物品已被彻底清除！", NamedTextColor.AQUA, TextDecoration.BOLD));
                return true;
            }
            default -> { return false; }
        }
    }

    private void triggerTrap(DeployedTrap trap, Player victim) {
        World w = trap.loc.getWorld();
        if (w == null) return;
        victim.sendMessage(Component.text("[陷阱] 你触发了 " + trap.type.label + "！", trap.type.color, TextDecoration.BOLD));
        Player owner = Bukkit.getPlayer(trap.owner);
        if (owner != null) {
            owner.sendMessage(Component.text("[陷阱] 你的 " + trap.type.label + " 已被 " + victim.getName() + " 触发！", trap.type.color));
        }
        switch (trap.type) {
            case MINE -> {
                EnderCrystal crystal = w.spawn(trap.loc, EnderCrystal.class, c -> c.setShowingBottom(false));
                crystal.remove();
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

    private boolean isInterfereOf(ItemStack item, InterfereType type) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if ("interfere".equals(meta.getPersistentDataContainer().get(itemKindKey, PersistentDataType.STRING))
            && type.name().equals(meta.getPersistentDataContainer().get(itemSubtypeKey, PersistentDataType.STRING))) {
            return true;
        }
        String comp = safeComponentString(meta);
        String name = plainName(meta);
        return type == InterfereType.QILIN && (name.contains("麒麟弓") || comp.contains("interfere_qilin"));
    }

    private void bindPdc(ItemStack item, ItemMeta meta, String kind, String sub) {
        meta.getPersistentDataContainer().set(itemKindKey, PersistentDataType.STRING, kind);
        meta.getPersistentDataContainer().set(itemSubtypeKey, PersistentDataType.STRING, sub);
        item.setItemMeta(meta);
    }

    private static String safeComponentString(ItemMeta meta) {
        try {
            return meta.getAsComponentString();
        } catch (Throwable t) {
            return "";
        }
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
}
