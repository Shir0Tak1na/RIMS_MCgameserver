package cn.rims.gui;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.config.KitStorage;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * R.I.M.S. 综合 GUI 配置与控制面板 v2：
 * 1. 总控仪表盘（系统探针 / 音乐 / 调度 / 运维工具 / 全部 10 个 RIMS 插件卡片）
 * 2. 通用 YAML 可视化配置编辑器（实时热重载、Boolean/Int/Double/Enum、列表子菜单入口）
 * 3. 数组/列表可视化子菜单（逐项增删改）
 * 4. SWON 40 种灾害独立开关与抽签权重矩阵
 * 5. 背包 Kit 录制与回放器（Pit / Bridge / Duel 5 模式）
 * 6. 一键点位采集（Lobby / Pit 中心）
 * 7. 服务器运维快捷页（Multiverse / MiniMOTD / TAB / PAPI / LuckPerms / 白名单）
 */
public final class RimsGuiManager implements Listener {
    private record PluginCard(String pluginName, String displayName, Material icon, GameId gameId, int slot) {}
    private record ActionButton(int slot, Material icon, String title, NamedTextColor color, String command, String desc) {}
    private record KitTarget(int slot, String label, String configPath, Material icon) {}
    private record LayoutSlotItem(String itemKey, int defaultSlot, Material icon, String label, int amount) {}

    private enum ChatEditMode {
        SCALAR,
        LIST_EDIT_INDEX,
        LIST_ADD,
        SWON_WEIGHT
    }

    private record ChatEditRequest(
        ChatEditMode mode,
        String pluginName,
        String configPath,
        int returnPage,
        int listIndex
    ) {}

    private static final List<PluginCard> CARDS = List.of(
        new PluginCard("RIMSCore", "核心框架 (RIMSCore)", Material.NETHER_STAR, null, 19),
        new PluginCard("RIMSTrace", "伤害追溯 (RIMSTrace)", Material.ANVIL, null, 20),
        new PluginCard("RIMSPubb", "PUBB 大逃杀", Material.ELYTRA, GameId.PUBB, 21),
        new PluginCard("RIMSSwon", "天弃之子 (SWON)", Material.TNT, GameId.SWON, 22),
        new PluginCard("RIMSBridge", "战桥 (Bridge)", Material.RED_WOOL, GameId.BRIDGE, 23),
        new PluginCard("RIMSColorParty", "色盲派对 (ColorParty)", Material.MAGENTA_CONCRETE, GameId.COLORPARTY, 24),
        new PluginCard("RIMSDuel", "1v1 单挑 (Duel)", Material.IRON_SWORD, GameId.DUEL, 25),
        new PluginCard("RIMSFbo", "击退小游戏 (FBO)", Material.STICK, GameId.FBO, 29),
        new PluginCard("RIMSLoot", "特色武器与战利品库 (RIMSLoot)", Material.CROSSBOW, null, 30),
        new PluginCard("RIMSPit", "天坑 (The Pit)", Material.GOLDEN_APPLE, null, 32),
        new PluginCard("RIMSGui", "面板设置 (RIMSGui)", Material.COMMAND_BLOCK, null, 33)
    );

    private static final double[] WEIGHT_STEPS = {0.5, 1.0, 1.5, 2.0, 3.0};
    private static final int PAGE_SIZE = 36;

    private final RimsGuiPlugin plugin;
    private final RimsCorePlugin core;
    private final NamespacedKey menuItemKey;
    private final NamespacedKey gameMenuKey;
    private final NamespacedKey configPathKey;
    private final NamespacedKey actionCmdKey;
    private final NamespacedKey metaIndexKey;
    private final Map<UUID, ChatEditRequest> chatEdits = new ConcurrentHashMap<>();

    public RimsGuiManager(RimsGuiPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
        this.menuItemKey = new NamespacedKey(plugin, "gui_opener");
        this.gameMenuKey = new NamespacedKey(plugin, "game_menu_clock");
        this.configPathKey = new NamespacedKey(plugin, "cfg_path");
        this.actionCmdKey = new NamespacedKey(plugin, "action_cmd");
        this.metaIndexKey = new NamespacedKey(plugin, "meta_idx");
    }

    public ItemStack createMenuOpenerItem() {
        String matName = plugin.getConfig().getString("opener-item.material", "COMMAND_BLOCK").toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(matName);
        if (mat == null || mat == Material.AIR) mat = Material.COMMAND_BLOCK;
        String display = plugin.getConfig().getString("opener-item.name", "R.I.M.S. 综合配置终端");

        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(display, NamedTextColor.AQUA, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("右键打开 R.I.M.S. 综合配置与控制面板", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("无法放置 ｜ 需要权限：rims.admin", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false)
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(menuItemKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createGameMenuClock() {
        ItemStack item = new ItemStack(Material.CLOCK, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("R.I.M.S. 游戏菜单", NamedTextColor.GOLD, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("右键打开小游戏大厅菜单，快速开始/报名！", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(gameMenuKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void giveLobbyItemsIfInLobby(Player player) {
        if (player == null || !player.isOnline()) return;
        if (!plugin.getConfig().getBoolean("lobby-items.enabled", true)) return;
        if (player.getGameMode() == GameMode.CREATIVE) return;
        String lobbyWorld = core.getConfig().getString("lobby.world", "lobby");
        if (!player.getWorld().getName().equals(lobbyWorld)) return;

        FileConfiguration cfg = plugin.getConfig();
        boolean isAdmin = player.hasPermission("rims.admin");

        // 优先使用通过 Kit 录制器保存的大厅 Kit（管理员优先匹配 lobby-kit.admin，否则匹配 lobby-kit.player）
        if (isAdmin && KitStorage.applyToPlayer(cfg, "lobby-kit.admin", player)) {
            player.updateInventory();
            return;
        }
        if (KitStorage.applyToPlayer(cfg, "lobby-kit.player", player)) {
            if (isAdmin) {
                int adminSlot = Math.clamp(cfg.getInt("lobby-items.admin-panel-slot", 8), 0, 8);
                if (!isAdminOpener(player.getInventory().getItem(adminSlot))) {
                    player.getInventory().setItem(adminSlot, createMenuOpenerItem());
                }
            }
            player.updateInventory();
            return;
        }

        // 未录制自定义大厅 Kit 时，回退发放默认 1 号位钟表 + 管理员 9 号位附魔命令方块
        int clockSlot = Math.clamp(cfg.getInt("lobby-items.game-menu-slot", 0), 0, 8);
        int adminSlot = Math.clamp(cfg.getInt("lobby-items.admin-panel-slot", 8), 0, 8);

        if (!isGameMenuClock(player.getInventory().getItem(clockSlot))) {
            player.getInventory().setItem(clockSlot, createGameMenuClock());
        }
        if (isAdmin && !isAdminOpener(player.getInventory().getItem(adminSlot))) {
            player.getInventory().setItem(adminSlot, createMenuOpenerItem());
        }
        player.updateInventory();
    }

    private boolean isAdminOpener(ItemStack item) {
        return item != null && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(menuItemKey, PersistentDataType.BYTE);
    }

    private boolean isGameMenuClock(ItemStack item) {
        return item != null && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(gameMenuKey, PersistentDataType.BYTE);
    }

    private boolean isLobbyTool(ItemStack item) {
        return isAdminOpener(item) || isGameMenuClock(item);
    }

    // ==================== 0. 全员玩家小游戏快速开始菜单 ====================

    public void openGameMenu(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.GAME_MENU, null, 0);
        Inventory inv = Bukkit.createInventory(holder, 27, Component.text("R.I.M.S. 小游戏快速开始菜单", NamedTextColor.GOLD, TextDecoration.BOLD));
        holder.bind(inv);

        for (int i = 0; i < 27; i++) inv.setItem(i, fillerGlass());

        putGameMenuBtn(inv, 10, Material.ELYTRA, "PUBB 大逃杀", NamedTextColor.GOLD, GameId.PUBB, "pubb", "240×240 战术大逃杀 · 跳伞 / 缩圈 / 神器空投");
        putGameMenuBtn(inv, 11, Material.TNT, "天弃之子 (SWON)", NamedTextColor.RED, GameId.SWON, "swon", "40 种随机灾害生存 · 10 阶段 + 死斗");
        putGameMenuBtn(inv, 12, Material.RED_WOOL, "战桥 (The Bridge)", NamedTextColor.AQUA, GameId.BRIDGE, "bridge", "红蓝团队对抗 · 率先 5 球获胜");
        putGameMenuBtn(inv, 13, Material.MAGENTA_CONCRETE, "色盲派对 (ColorParty)", NamedTextColor.LIGHT_PURPLE, GameId.COLORPARTY, "colorparty", "60×60 动态色块棋盘 · 极限寻色生存");
        putGameMenuBtn(inv, 14, Material.IRON_SWORD, "1v1 单挑 (Duel)", NamedTextColor.WHITE, GameId.DUEL, "duel", "Classic / Sumo / BuildUHC / Archer / 诸葛连弩");
        putGameMenuBtn(inv, 15, Material.STICK, "击退小游戏 (FBO)", NamedTextColor.YELLOW, GameId.FBO, "fbo", "击退棒与弓箭高空擂台混战");
        putGameMenuBtn(inv, 16, Material.GOLDEN_APPLE, "天坑 (The Pit)", NamedTextColor.GREEN, null, "pit", "随时直入 · 升级 / 商店 / 转生");

        inv.setItem(8, makeItem(Material.ANVIL, "编辑默认 Kit 物品栏顺序", NamedTextColor.AQUA, List.of(
            Component.text("自定义 Duel 各模式与 FBO 的个人快捷栏排布", NamedTextColor.GRAY),
            Component.text("所有玩家均可自由拖拽排序并永久保存", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 点击打开个人布局编辑器", NamedTextColor.GREEN)
        )));

        inv.setItem(22, makeItem(Material.BARRIER, "退出当前报名 / 关闭", NamedTextColor.RED, List.of(
            Component.text("▸ 左键：退出当前候场报名", NamedTextColor.YELLOW),
            Component.text("▸ 右键：关闭菜单", NamedTextColor.GRAY)
        )));

        player.openInventory(inv);
    }

    // ==================== 0.5 个人 Kit 物品栏顺序编辑器（面向所有玩家） ====================

    public void openLayoutSelect(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.LAYOUT_SELECT, null, 0);
        Inventory inv = Bukkit.createInventory(holder, 27, Component.text("选择要编辑的 Kit 物品栏顺序", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        holder.bind(inv);

        for (int i = 0; i < 27; i++) inv.setItem(i, fillerGlass());

        putLayoutSelectBtn(inv, 10, Material.IRON_SWORD, "Duel: Classic 布局", NamedTextColor.WHITE, "duel_classic", "铁剑 / 铁斧 / 牛排");
        putLayoutSelectBtn(inv, 11, Material.DIAMOND_SWORD, "Duel: BuildUHC 布局", NamedTextColor.AQUA, "duel_builduhc", "钻剑 / 弓 / 镐 / 圆石 / 水岩浆 / 金苹果 / 箭");
        putLayoutSelectBtn(inv, 12, Material.BOW, "Duel: Archer 布局", NamedTextColor.GOLD, "duel_archer", "无限弓 / 牛排 / 箭");
        putLayoutSelectBtn(inv, 13, Material.CROSSBOW, "Duel: Crossbow 诸葛连弩布局", NamedTextColor.LIGHT_PURPLE, "duel_crossbow", "诸葛连弩 / 石剑 / 石镐 / 金苹果 / 珍珠 / 筑墙砖 / 箭");
        putLayoutSelectBtn(inv, 15, Material.STICK, "FBO 击退小游戏布局", NamedTextColor.YELLOW, "fbo", "击退棒 / 冲击弓 / 剪刀 / 羊毛");

        inv.setItem(22, makeItem(Material.ARROW, "返回游戏菜单", NamedTextColor.AQUA, List.of()));
        player.openInventory(inv);
    }

    private void putLayoutSelectBtn(Inventory inv, int slot, Material icon, String title, NamedTextColor color, String layoutKey, String desc) {
        ItemStack item = makeItem(icon, title, color, List.of(
            Component.text("包含物品：" + desc, NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 点击拖拽编辑 1~9 号快捷栏顺序", NamedTextColor.GREEN)
        ));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(configPathKey, PersistentDataType.STRING, layoutKey);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    public void openLayoutEditor(Player player, String layoutKey) {
        List<LayoutSlotItem> defs = layoutItemsFor(layoutKey);
        if (defs.isEmpty()) {
            openLayoutSelect(player);
            return;
        }
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.LAYOUT_EDITOR, null, layoutKey, 0);
        Inventory inv = Bukkit.createInventory(holder, 18, Component.text(
            "拖拽排序 (1~9 号栏) · " + layoutKey, NamedTextColor.DARK_GREEN, TextDecoration.BOLD
        ));
        holder.bind(inv);

        // 下排 9~17 为锁定工具栏
        for (int s = 9; s < 18; s++) inv.setItem(s, fillerGlass());

        // 上排 0~8 对应玩家 1~9 号快捷栏，按当前已保存顺序摆入预览物品
        for (LayoutSlotItem def : defs) {
            int slot = Math.clamp(core.layouts().slotOf(player.getUniqueId(), layoutKey, def.itemKey(), def.defaultSlot()), 0, 8);
            while (inv.getItem(slot) != null) {
                slot = (slot + 1) % 9;
            }
            ItemStack preview = new ItemStack(def.icon(), def.amount());
            ItemMeta meta = preview.getItemMeta();
            if (meta != null) {
                meta.displayName(Component.text(def.label(), NamedTextColor.AQUA, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
                meta.lore(List.of(
                    Component.text("直接在上排 1~9 格自由拖拽调整顺序", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("调整完请点击下方「保存布局」", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
                ));
                meta.getPersistentDataContainer().set(configPathKey, PersistentDataType.STRING, def.itemKey());
                preview.setItemMeta(meta);
            }
            inv.setItem(slot, preview);
        }

        inv.setItem(11, makeItem(Material.EMERALD, "保存当前布局", NamedTextColor.GREEN, List.of(
            Component.text("将上排 1~9 格顺序保存为你的个人专属布局", NamedTextColor.GRAY)
        )));
        inv.setItem(13, makeItem(Material.BARRIER, "恢复默认顺序", NamedTextColor.RED, List.of(
            Component.text("重置该模式为系统默认快捷栏顺序", NamedTextColor.GRAY)
        )));
        inv.setItem(15, makeItem(Material.ARROW, "返回布局选择", NamedTextColor.AQUA, List.of()));

        player.openInventory(inv);
    }

    private static List<LayoutSlotItem> layoutItemsFor(String layoutKey) {
        return switch (layoutKey) {
            case "duel_classic" -> List.of(
                new LayoutSlotItem("sword", 0, Material.IRON_SWORD, "铁剑", 1),
                new LayoutSlotItem("axe", 1, Material.IRON_AXE, "铁斧", 1),
                new LayoutSlotItem("steak", 2, Material.COOKED_BEEF, "牛排 ×16", 16)
            );
            case "duel_builduhc" -> List.of(
                new LayoutSlotItem("sword", 0, Material.DIAMOND_SWORD, "钻石剑", 1),
                new LayoutSlotItem("bow", 1, Material.BOW, "弓", 1),
                new LayoutSlotItem("pickaxe", 2, Material.DIAMOND_PICKAXE, "钻石镐", 1),
                new LayoutSlotItem("blocks", 3, Material.COBBLESTONE, "圆石 ×64", 64),
                new LayoutSlotItem("water", 4, Material.WATER_BUCKET, "水桶", 1),
                new LayoutSlotItem("lava", 5, Material.LAVA_BUCKET, "岩浆桶", 1),
                new LayoutSlotItem("gapple", 6, Material.GOLDEN_APPLE, "金苹果 ×6", 6),
                new LayoutSlotItem("arrows", 7, Material.ARROW, "箭 ×32", 32)
            );
            case "duel_archer" -> List.of(
                new LayoutSlotItem("bow", 0, Material.BOW, "力量无限弓", 1),
                new LayoutSlotItem("steak", 1, Material.COOKED_BEEF, "牛排 ×16", 16),
                new LayoutSlotItem("arrows", 8, Material.ARROW, "箭 ×1", 1)
            );
            case "duel_crossbow" -> List.of(
                new LayoutSlotItem("crossbow", 0, Material.CROSSBOW, "诸葛连弩 (32发)", 1),
                new LayoutSlotItem("sword", 1, Material.STONE_SWORD, "锋利石剑", 1),
                new LayoutSlotItem("pickaxe", 2, Material.STONE_PICKAXE, "效率 V 石镐", 1),
                new LayoutSlotItem("gapple", 3, Material.GOLDEN_APPLE, "金苹果 ×3", 3),
                new LayoutSlotItem("pearl", 4, Material.ENDER_PEARL, "末影珍珠 ×3", 3),
                new LayoutSlotItem("wall_brick", 5, Material.NETHER_BRICK, "筑墙砖 ×5", 5),
                new LayoutSlotItem("arrow1", 6, Material.ARROW, "普通箭 #1 (×64)", 64),
                new LayoutSlotItem("arrow2", 7, Material.ARROW, "普通箭 #2 (×64)", 64),
                new LayoutSlotItem("arrow3", 8, Material.ARROW, "普通箭 #3 (×64)", 64)
            );
            case "fbo" -> List.of(
                new LayoutSlotItem("stick", 0, Material.STICK, "击退棒", 1),
                new LayoutSlotItem("bow", 1, Material.BOW, "冲击弓", 1),
                new LayoutSlotItem("shears", 2, Material.SHEARS, "效率剪刀", 1),
                new LayoutSlotItem("wool", 3, Material.WHITE_WOOL, "白色羊毛 ×64", 64)
            );
            default -> List.of();
        };
    }

    private void putGameMenuBtn(Inventory inv, int slot, Material icon, String title, NamedTextColor color, GameId gameId, String actionTag, String desc) {
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(desc, NamedTextColor.GRAY));
        if (gameId != null) {
            RimsGame game = core.games().get(gameId).orElse(null);
            int pending = core.signup().countOnlinePending(gameId);
            String stateText = (game != null && game.isRunning()) ? "进行中" : (pending > 0 ? "报名中 (" + pending + " 人)" : "空闲可开局");
            lore.add(Component.text("状态：" + stateText, (game != null && game.isRunning()) ? NamedTextColor.YELLOW : NamedTextColor.GREEN));
        } else {
            lore.add(Component.text("状态：随时直入", NamedTextColor.GREEN));
        }
        lore.add(Component.empty());
        lore.add(Component.text("▸ 点击快速开启并加入！", NamedTextColor.AQUA));

        ItemStack item = makeItem(icon, title, color, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(actionCmdKey, PersistentDataType.STRING, actionTag);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    // ==================== 1. 总控仪表盘 ====================

    public void openDashboard(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.DASHBOARD, null, 0);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text("R.I.M.S. 综合配置与控制中心 v2", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        holder.bind(inv);

        fillBorder(inv);

        inv.setItem(1, makeItem(Material.COMPASS, "系统探针与状态", NamedTextColor.GOLD, List.of(
            Component.text(core.plan().statusSummary(), NamedTextColor.AQUA),
            Component.text(core.music().statusSummary(), NamedTextColor.GRAY),
            Component.text("已注册场地世界：" + core.dimensions().managedArenas().size() + " 个", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 左键：在聊天栏输出 /rims probe all", NamedTextColor.GREEN)
        )));

        inv.setItem(3, makeItem(Material.JUKEBOX, "音乐控制台", NamedTextColor.LIGHT_PURPLE, List.of(
            Component.text(core.music().statusSummary(), NamedTextColor.WHITE),
            Component.empty(),
            Component.text("▸ 左键：播放随机大厅曲", NamedTextColor.GREEN),
            Component.text("▸ 右键：停止全服 RIMS 音乐", NamedTextColor.RED)
        )));

        inv.setItem(5, makeItem(Material.ENDER_PEARL, "全局紧急调度", NamedTextColor.RED, List.of(
            Component.text("用于快速取消卡住的开场计划或撤离全员", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 左键：撤离所有场地玩家回大厅", NamedTextColor.YELLOW),
            Component.text("▸ 右键：取消当前开场计划", NamedTextColor.RED)
        )));

        inv.setItem(7, makeItem(Material.REPEATER, "服务器运维快捷页", NamedTextColor.AQUA, List.of(
            Component.text("直达 Multiverse / MiniMOTD / TAB / PAPI / LuckPerms", NamedTextColor.GRAY),
            Component.text("以及白名单开关、全量 RIMS 热重载", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 点击打开运维工具面板", NamedTextColor.GREEN)
        )));

        for (PluginCard card : CARDS) {
            Plugin target = Bukkit.getPluginManager().getPlugin(card.pluginName());
            boolean enabled = target != null && target.isEnabled();
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("状态：" + (enabled ? "✔ 已启用" : "✘ 未安装/未启用"), enabled ? NamedTextColor.GREEN : NamedTextColor.RED));
            if (enabled) {
                lore.add(Component.text("版本：" + target.getPluginMeta().getVersion(), NamedTextColor.GRAY));
                if (card.gameId() != null) {
                    RimsGame game = core.games().get(card.gameId()).orElse(null);
                    if (game != null) {
                        lore.add(Component.text(game.probeSummary(), NamedTextColor.AQUA));
                    }
                }
                int keyCount = countEditableKeys(card.pluginName(), target);
                lore.add(Component.text("可配置项：" + keyCount + " 项", NamedTextColor.YELLOW));
                lore.add(Component.empty());
                lore.add(Component.text("▸ 左键：打开可视化配置编辑器", NamedTextColor.GREEN));
                if (!actionsFor(card.pluginName()).isEmpty()) {
                    lore.add(Component.text("▸ 右键：打开快捷控制面板", NamedTextColor.AQUA));
                }
                lore.add(Component.text("▸ Shift+左键：热重载该插件配置", NamedTextColor.GOLD));
            }
            inv.setItem(card.slot(), makeItem(
                enabled ? card.icon() : Material.BARRIER,
                card.displayName(),
                enabled ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY,
                lore
            ));
        }

        inv.setItem(45, makeItem(Material.BOOK, "保存全部配置", NamedTextColor.GREEN, List.of(
            Component.text("将所有已加载 RIMS 插件配置写入磁盘", NamedTextColor.GRAY)
        )));
        inv.setItem(47, makeItem(Material.REDSTONE_TORCH, "热重载全部 RIMS 插件", NamedTextColor.GOLD, List.of(
            Component.text("从磁盘重读并刷新全部插件内存配置", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.BARRIER, "关闭面板", NamedTextColor.RED, List.of()));
        inv.setItem(53, makeItem(Material.CLOCK, "刷新状态", NamedTextColor.AQUA, List.of(
            Component.text("重新拉取所有插件运行状态", NamedTextColor.GRAY)
        )));

        player.openInventory(inv);
    }

    // ==================== 2. 通用配置编辑器 ====================

    public void openConfigEditor(Player player, String pluginName, int page) {
        Plugin raw = Bukkit.getPluginManager().getPlugin(pluginName);
        if (!(raw instanceof JavaPlugin target) || !target.isEnabled()) {
            player.sendMessage(Component.text("[RIMS-GUI] 插件 " + pluginName + " 未启用。", NamedTextColor.RED));
            return;
        }
        FileConfiguration cfg = target.getConfig();
        List<String> leafKeys = collectEditableKeys(pluginName, cfg);
        int totalPages = Math.max(1, (leafKeys.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.CONFIG_EDITOR, pluginName, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "配置编辑 · " + pluginName + " (" + (safePage + 1) + "/" + totalPages + ")",
            NamedTextColor.DARK_BLUE, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int s = 36; s < 54; s++) inv.setItem(s, fillerGlass());

        if (leafKeys.isEmpty()) {
            inv.setItem(13, makeItem(Material.PAPER, "该插件暂无可编辑配置项", NamedTextColor.GRAY, List.of(
                Component.text("该插件未使用 config.yml 或配置为空", NamedTextColor.DARK_GRAY)
            )));
        } else {
            int start = safePage * PAGE_SIZE;
            int end = Math.min(leafKeys.size(), start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                String path = leafKeys.get(i);
                inv.setItem(i - start, buildConfigItem(path, cfg.get(path)));
            }
        }

        if (safePage > 0) {
            inv.setItem(45, makeItem(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        }

        // 插件专属高级编辑入口（点位采集 / Kit 录制 / 40 灾害矩阵）
        if ("RIMSCore".equals(pluginName)) {
            inv.setItem(46, makeItem(Material.LODESTONE, "设当前位置为大厅出生点", NamedTextColor.GREEN, List.of(
                Component.text("自动写入 lobby.world / x / y / z / yaw / pitch", NamedTextColor.GRAY),
                Component.text("▸ 点击立即采集并生效", NamedTextColor.YELLOW)
            )));
        } else if ("RIMSPit".equals(pluginName)) {
            inv.setItem(46, makeItem(Material.LODESTONE, "设当前位置为天坑中心", NamedTextColor.GREEN, List.of(
                Component.text("自动写入 arena.world / center-x / y / z", NamedTextColor.GRAY),
                Component.text("▸ 点击立即采集并生效", NamedTextColor.YELLOW)
            )));
            inv.setItem(47, makeItem(Material.CHEST, "天坑装备 Kit 录制器", NamedTextColor.GOLD, List.of(
                Component.text("把你当前背包保存为天坑默认入场装备", NamedTextColor.GRAY),
                Component.text("▸ 点击打开 Kit 录制面板", NamedTextColor.GREEN)
            )));
        } else if ("RIMSBridge".equals(pluginName) || "RIMSDuel".equals(pluginName) || "RIMSGui".equals(pluginName)) {
            inv.setItem(47, makeItem(Material.CHEST, "RIMSGui".equals(pluginName) ? "大厅默认 Kit 录制器" : "装备 Kit 录制器", NamedTextColor.GOLD, List.of(
                Component.text("RIMSGui".equals(pluginName) ? "把你当前背包保存为玩家/管理员的大厅默认 Kit" : "把你当前背包保存为玩法预设装备", NamedTextColor.GRAY),
                Component.text("▸ 点击打开 Kit 录制面板", NamedTextColor.GREEN)
            )));
        } else if ("RIMSSwon".equals(pluginName)) {
            inv.setItem(47, makeItem(Material.TNT, "40 种灾害开关与权重矩阵", NamedTextColor.RED, List.of(
                Component.text("可视化启用/禁用任意灾害并调节抽签权重", NamedTextColor.GRAY),
                Component.text("▸ 点击打开灾害矩阵面板", NamedTextColor.GREEN)
            )));
        }

        inv.setItem(48, makeItem(Material.REDSTONE_TORCH, "热重载 config.yml", NamedTextColor.GOLD, List.of(
            Component.text("从磁盘重读并刷新 " + pluginName + " 内存配置", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.ARROW, "返回总控台", NamedTextColor.AQUA, List.of()));
        inv.setItem(50, makeItem(Material.EMERALD, "立即保存并通知生效", NamedTextColor.GREEN, List.of(
            Component.text("强制落盘并触发热重载回调", NamedTextColor.GRAY)
        )));
        if (safePage + 1 < totalPages) {
            inv.setItem(53, makeItem(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));
        }

        player.openInventory(inv);
    }

    // ==================== 3. 数组 / 列表子菜单 ====================

    public void openListEditor(Player player, String pluginName, String listPath, int page) {
        JavaPlugin target = getEnabledPlugin(pluginName);
        if (target == null) {
            openDashboard(player);
            return;
        }
        List<?> list = target.getConfig().getList(listPath);
        if (list == null) list = List.of();
        int totalPages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.LIST_EDITOR, pluginName, listPath, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "列表编辑 · " + listPath + " (" + list.size() + " 项)",
            NamedTextColor.DARK_PURPLE, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int s = 36; s < 54; s++) inv.setItem(s, fillerGlass());

        if (list.isEmpty()) {
            inv.setItem(13, makeItem(Material.PAPER, "列表为空", NamedTextColor.GRAY, List.of(
                Component.text("点击下方「+ 新增元素」添加第一条内容", NamedTextColor.YELLOW)
            )));
        } else {
            int start = safePage * PAGE_SIZE;
            int end = Math.min(list.size(), start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                Object elem = list.get(i);
                ItemStack item = makeItem(Material.PAPER, "[" + i + "] " + elem, NamedTextColor.AQUA, List.of(
                    Component.text("类型：" + (elem == null ? "null" : elem.getClass().getSimpleName()), NamedTextColor.DARK_GRAY),
                    Component.empty(),
                    Component.text("▸ 左键：聊天框修改此项", NamedTextColor.GREEN),
                    Component.text("▸ 右键：删除此项", NamedTextColor.RED)
                ));
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(metaIndexKey, PersistentDataType.INTEGER, i);
                    item.setItemMeta(meta);
                }
                inv.setItem(i - start, item);
            }
        }

        if (safePage > 0) inv.setItem(45, makeItem(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        inv.setItem(47, makeItem(Material.LIME_DYE, "+ 新增元素", NamedTextColor.GREEN, List.of(
            Component.text("在聊天框输入新元素并追加到列表末尾", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.ARROW, "返回配置页", NamedTextColor.AQUA, List.of()));
        if (safePage + 1 < totalPages) inv.setItem(53, makeItem(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));

        player.openInventory(inv);
    }

    // ==================== 4. SWON 40 种灾害开关矩阵 ====================

    public void openSwonDisasters(Player player, int page) {
        JavaPlugin swon = getEnabledPlugin("RIMSSwon");
        if (swon == null) {
            player.sendMessage(Component.text("[RIMS-GUI] RIMSSwon 未启用。", NamedTextColor.RED));
            return;
        }
        ConfigurationSection sec = swon.getConfig().getConfigurationSection("disasters");
        List<String> keys = sec == null ? List.of() : new ArrayList<>(sec.getKeys(false));
        int totalPages = Math.max(1, (keys.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.SWON_DISASTERS, "RIMSSwon", safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "SWON 灾害矩阵 (" + (safePage + 1) + "/" + totalPages + ")",
            NamedTextColor.DARK_RED, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int s = 36; s < 54; s++) inv.setItem(s, fillerGlass());

        int start = safePage * PAGE_SIZE;
        int end = Math.min(keys.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            String key = keys.get(i);
            boolean on = swon.getConfig().getBoolean("disasters." + key + ".enabled", true);
            double weight = swon.getConfig().getDouble("disasters." + key + ".weight", 1.0);
            ItemStack item = makeItem(
                on ? Material.LIME_WOOL : Material.RED_WOOL,
                key.toUpperCase(Locale.ROOT),
                on ? NamedTextColor.GREEN : NamedTextColor.RED,
                List.of(
                    Component.text("状态：" + (on ? "✔ 已启用" : "✘ 已禁用"), on ? NamedTextColor.GREEN : NamedTextColor.RED),
                    Component.text("抽签权重：" + weight, NamedTextColor.GOLD),
                    Component.empty(),
                    Component.text("▸ 左键：切换启用/禁用", NamedTextColor.YELLOW),
                    Component.text("▸ 右键：循环切换权重 (0.5~3.0)", NamedTextColor.AQUA),
                    Component.text("▸ Shift+左键：聊天框输入精确权重", NamedTextColor.GRAY)
                )
            );
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(configPathKey, PersistentDataType.STRING, key);
                item.setItemMeta(meta);
            }
            inv.setItem(i - start, item);
        }

        if (safePage > 0) inv.setItem(45, makeItem(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        inv.setItem(46, makeItem(Material.EMERALD_BLOCK, "全部启用", NamedTextColor.GREEN, List.of(
            Component.text("将全部灾害恢复为启用状态", NamedTextColor.GRAY)
        )));
        inv.setItem(47, makeItem(Material.GOLD_INGOT, "重置全部权重为 1.0", NamedTextColor.GOLD, List.of(
            Component.text("将全部灾害抽签权重归 1.0", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.ARROW, "返回 SWON 配置", NamedTextColor.AQUA, List.of()));
        if (safePage + 1 < totalPages) inv.setItem(53, makeItem(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));

        player.openInventory(inv);
    }

    // ==================== 5. 背包 Kit 录制与回放器 ====================

    public void openKitEditor(Player player, String pluginName) {
        JavaPlugin target = getEnabledPlugin(pluginName);
        if (target == null) {
            openDashboard(player);
            return;
        }
        List<KitTarget> kits = kitTargetsFor(pluginName);
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.KIT_EDITOR, pluginName, 0);
        Inventory inv = Bukkit.createInventory(holder, 36, Component.text(
            "装备 Kit 录制器 · " + pluginName, NamedTextColor.GOLD, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int i = 0; i < 36; i++) inv.setItem(i, fillerGlass());
        FileConfiguration cfg = target.getConfig();
        for (KitTarget kt : kits) {
            boolean custom = KitStorage.hasCustomKit(cfg, kt.configPath());
            ItemStack item = makeItem(kt.icon(), kt.label(), custom ? NamedTextColor.GREEN : NamedTextColor.YELLOW, List.of(
                Component.text("当前状态：" + (custom ? "✔ 使用自定义录制 Kit" : "○ 使用插件内置默认装备"),
                    custom ? NamedTextColor.GREEN : NamedTextColor.GRAY),
                Component.empty(),
                Component.text("▸ 左键：将我当前背包+护甲+副手保存为此 Kit", NamedTextColor.GREEN),
                Component.text("▸ 右键：把当前已保存的 Kit 发给我预览", NamedTextColor.AQUA),
                Component.text("▸ Shift+右键：清除自定义 Kit，恢复内置默认", NamedTextColor.RED)
            ));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(configPathKey, PersistentDataType.STRING, kt.configPath());
                item.setItemMeta(meta);
            }
            inv.setItem(kt.slot(), item);
        }

        inv.setItem(31, makeItem(Material.ARROW, "返回配置页", NamedTextColor.AQUA, List.of()));
        player.openInventory(inv);
    }

    // ==================== 6. 服务器运维快捷页 ====================

    public void openServerOps(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.SERVER_OPS, "SERVER_OPS", 0);
        Inventory inv = Bukkit.createInventory(holder, 36, Component.text(
            "服务器运维快捷控制台", NamedTextColor.DARK_AQUA, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int i = 0; i < 36; i++) inv.setItem(i, fillerGlass());

        putOpButton(inv, 10, Material.GRASS_BLOCK, "Multiverse 世界列表", NamedTextColor.GREEN, "mv list", "查看全部已纳管世界");
        putOpButton(inv, 11, Material.OAK_SIGN, "重载 MiniMOTD", NamedTextColor.GOLD, "minimotd reload", "重新加载服务器 MOTD 配置");
        putOpButton(inv, 12, Material.NAME_TAG, "重载 TAB", NamedTextColor.AQUA, "tab reload", "重新加载大厅 Tab 与计分板");
        putOpButton(inv, 13, Material.BOOK, "重载 PlaceholderAPI", NamedTextColor.LIGHT_PURPLE, "papi reload", "刷新全部 %rims_*% 与第三方变量");
        putOpButton(inv, 14, Material.NETHER_STAR, "LuckPerms 网页权限编辑", NamedTextColor.YELLOW, "lp editor", "生成 LuckPerms Web Editor 链接");
        putOpButton(inv, 15, Material.REDSTONE_TORCH, "热重载全部 RIMS 插件", NamedTextColor.GREEN, "rims reload", "执行 /rims reload 刷新全部 RIMS 配置");

        boolean wl = Bukkit.hasWhitelist();
        inv.setItem(16, makeItem(
            wl ? Material.LIME_WOOL : Material.RED_WOOL,
            "服务器白名单：" + (wl ? "已开启" : "已关闭"),
            wl ? NamedTextColor.GREEN : NamedTextColor.RED,
            List.of(
                Component.text("▸ 点击切换服务器白名单开关", NamedTextColor.YELLOW)
            )
        ));

        inv.setItem(31, makeItem(Material.ARROW, "返回总控台", NamedTextColor.AQUA, List.of()));
        player.openInventory(inv);
    }

    private void putOpButton(Inventory inv, int slot, Material icon, String title, NamedTextColor color, String cmd, String desc) {
        ItemStack item = makeItem(icon, title, color, List.of(
            Component.text(desc, NamedTextColor.GRAY),
            Component.text("命令：/" + cmd, NamedTextColor.DARK_GRAY),
            Component.empty(),
            Component.text("▸ 点击执行", NamedTextColor.GREEN)
        ));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(actionCmdKey, PersistentDataType.STRING, cmd);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    // ==================== 7. 玩法快捷控制页 ====================

    public void openGameActions(Player player, String pluginName) {
        List<ActionButton> buttons = actionsFor(pluginName);
        if (buttons.isEmpty()) {
            openConfigEditor(player, pluginName, 0);
            return;
        }
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.GAME_ACTIONS, pluginName, 0);
        Inventory inv = Bukkit.createInventory(holder, 36, Component.text(
            "快捷控制 · " + pluginName, NamedTextColor.DARK_GREEN, TextDecoration.BOLD
        ));
        holder.bind(inv);

        for (int i = 0; i < 36; i++) inv.setItem(i, fillerGlass());
        for (ActionButton btn : buttons) {
            putOpButton(inv, btn.slot(), btn.icon(), btn.title(), btn.color(), btn.command(), btn.desc());
        }

        inv.setItem(27, makeItem(Material.COMPARATOR, "进入配置编辑器", NamedTextColor.GOLD, List.of(
            Component.text("编辑 " + pluginName + " 的 config.yml", NamedTextColor.GRAY)
        )));
        inv.setItem(31, makeItem(Material.ARROW, "返回总控台", NamedTextColor.AQUA, List.of()));

        player.openInventory(inv);
    }

    // ==================== 事件分发 ====================

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GuiHolder holder)) return;
        if (holder.viewType() != GuiHolder.ViewType.LAYOUT_EDITOR) {
            event.setCancelled(true);
            return;
        }
        // 布局编辑器仅允许在上排 0..8 拖拽
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < 0 || rawSlot >= 9) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) return;

        // 布局编辑器允许在上排 0..8 自由左键拖拽排序（严禁 Shift 转移或跨到玩家背包）
        if (holder.viewType() == GuiHolder.ViewType.LAYOUT_EDITOR) {
            int rawSlot = event.getRawSlot();
            if (rawSlot >= 0 && rawSlot < 9) {
                if (event.isShiftClick() || event.getClick() == ClickType.NUMBER_KEY || event.getClick() == ClickType.SWAP_OFFHAND
                    || event.getClick() == ClickType.DROP || event.getClick() == ClickType.CONTROL_DROP) {
                    event.setCancelled(true);
                }
                return;
            }
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;
            handleLayoutEditorToolbar(player, holder, top, rawSlot);
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != top) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return;
        }

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        int slot = event.getRawSlot();
        ClickType click = event.getClick();

        switch (holder.viewType()) {
            case DASHBOARD -> handleDashboardClick(player, slot, click);
            case GAME_MENU -> handleGameMenuClick(player, slot, clicked, click);
            case LAYOUT_SELECT -> handleLayoutSelectClick(player, slot, clicked);
            case CONFIG_EDITOR -> handleConfigClick(player, holder, slot, clicked, click);
            case GAME_ACTIONS -> handleActionsClick(player, holder, slot, clicked);
            case LIST_EDITOR -> handleListClick(player, holder, slot, clicked, click);
            case SWON_DISASTERS -> handleSwonClick(player, holder, slot, clicked, click);
            case KIT_EDITOR -> handleKitClick(player, holder, slot, clicked, click);
            case SERVER_OPS -> handleOpsClick(player, slot, clicked);
        }
    }

    private void handleLayoutSelectClick(Player player, int slot, ItemStack clicked) {
        if (slot == 22) {
            openGameMenu(player);
            return;
        }
        if (!clicked.hasItemMeta()) return;
        String layoutKey = clicked.getItemMeta().getPersistentDataContainer().get(configPathKey, PersistentDataType.STRING);
        if (layoutKey != null) {
            openLayoutEditor(player, layoutKey);
        }
    }

    private void handleLayoutEditorToolbar(Player player, GuiHolder holder, Inventory top, int slot) {
        String layoutKey = holder.extraPath();
        if (layoutKey == null) return;
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        if (slot == 11) {
            Map<String, Integer> map = new java.util.HashMap<>();
            for (int i = 0; i < 9; i++) {
                ItemStack st = top.getItem(i);
                if (st != null && st.hasItemMeta()) {
                    String k = st.getItemMeta().getPersistentDataContainer().get(configPathKey, PersistentDataType.STRING);
                    if (k != null) {
                        map.put(k, i);
                    }
                }
            }
            core.layouts().setLayout(player.getUniqueId(), layoutKey, map);
            player.sendMessage(Component.text("[RIMS] 已保存你的个人布局：" + layoutKey + "（下次开局自动生效）！", NamedTextColor.GREEN));
            openLayoutSelect(player);
        } else if (slot == 13) {
            core.layouts().resetLayout(player.getUniqueId(), layoutKey);
            player.sendMessage(Component.text("[RIMS] 已将 " + layoutKey + " 恢复为默认快捷栏顺序。", NamedTextColor.YELLOW));
            openLayoutEditor(player, layoutKey);
        } else if (slot == 15) {
            openLayoutSelect(player);
        }
    }

    private void handleGameMenuClick(Player player, int slot, ItemStack clicked, ClickType click) {
        if (slot == 8) {
            openLayoutSelect(player);
            return;
        }
        if (slot == 22) {
            player.closeInventory();
            if (!click.isRightClick()) {
                Bukkit.dispatchCommand(player, "rims signup leave");
            }
            return;
        }
        if (!clicked.hasItemMeta()) return;
        String tag = clicked.getItemMeta().getPersistentDataContainer().get(actionCmdKey, PersistentDataType.STRING);
        if (tag == null) return;
        if ("duel".equals(tag)) {
            // 不先 closeInventory，直接下一 tick 切换界面避免菜单闪烁回主画面
            Bukkit.getScheduler().runTask(plugin, () -> Bukkit.dispatchCommand(player, "duel mode"));
            return;
        }
        player.closeInventory();
        var console = Bukkit.getConsoleSender();
        switch (tag) {
            case "pubb" -> {
                Bukkit.dispatchCommand(console, "pubb start");
                Bukkit.dispatchCommand(player, "pubb join");
            }
            case "swon" -> {
                Bukkit.dispatchCommand(console, "swon lobby");
                Bukkit.dispatchCommand(player, "swon join");
            }
            case "bridge" -> {
                Bukkit.dispatchCommand(console, "bridge start");
                Bukkit.dispatchCommand(player, "bridge join");
            }
            case "colorparty" -> {
                Bukkit.dispatchCommand(console, "colorparty start");
                Bukkit.dispatchCommand(player, "colorparty join");
            }
            case "fbo" -> {
                Bukkit.dispatchCommand(console, "fbo start random");
                Bukkit.dispatchCommand(player, "fbo join");
            }
            case "pit" -> Bukkit.dispatchCommand(player, "pit join");
            default -> {}
        }
    }

    private void handleDashboardClick(Player player, int slot, ClickType click) {
        if (slot == 1) {
            player.closeInventory();
            Bukkit.dispatchCommand(player, "rims probe all");
            return;
        }
        if (slot == 3) {
            if (click.isRightClick()) {
                core.music().stopAll();
                player.sendMessage(Component.text("[RIMS-GUI] 已停止所有 RIMS 音乐。", NamedTextColor.YELLOW));
            } else {
                core.music().playLobby();
                player.sendMessage(Component.text("[RIMS-GUI] 已播放随机大厅曲。", NamedTextColor.GREEN));
            }
            openDashboard(player);
            return;
        }
        if (slot == 5) {
            if (click.isRightClick()) {
                boolean ok = core.plan().cancel(null);
                player.sendMessage(Component.text(ok ? "[RIMS-GUI] 已取消当前开场计划。" : "[RIMS-GUI] 当前无在途计划。", NamedTextColor.YELLOW));
            } else {
                int moved = core.dimensions().evacuateAllArenas();
                player.sendMessage(Component.text("[RIMS-GUI] 已撤离 " + moved + " 名玩家回主世界大厅。", NamedTextColor.GREEN));
            }
            openDashboard(player);
            return;
        }
        if (slot == 7) {
            openServerOps(player);
            return;
        }
        if (slot == 45) {
            int saved = 0;
            for (PluginCard card : CARDS) {
                JavaPlugin jp = getEnabledPlugin(card.pluginName());
                if (jp != null) {
                    jp.saveConfig();
                    saved++;
                }
            }
            player.sendMessage(Component.text("[RIMS-GUI] 已保存 " + saved + " 个 RIMS 插件的配置。", NamedTextColor.GREEN));
            return;
        }
        if (slot == 47) {
            int n = core.reloads().reloadAll();
            core.plan().reloadConfig();
            player.sendMessage(Component.text("[RIMS-GUI] 已热重载全部已注册 RIMS 插件（共 " + n + " 个）。", NamedTextColor.GOLD));
            openDashboard(player);
            return;
        }
        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 53) {
            openDashboard(player);
            return;
        }

        for (PluginCard card : CARDS) {
            if (card.slot() == slot) {
                JavaPlugin jp = getEnabledPlugin(card.pluginName());
                if (jp == null) {
                    player.sendMessage(Component.text("[RIMS-GUI] 插件 " + card.pluginName() + " 未安装或未启用。", NamedTextColor.RED));
                    return;
                }
                if (click == ClickType.SHIFT_LEFT) {
                    core.reloads().reload(card.pluginName());
                    if (jp == core) core.plan().reloadConfig();
                    player.sendMessage(Component.text("[RIMS-GUI] 已热重载 " + card.pluginName() + " 的配置。", NamedTextColor.GREEN));
                    openDashboard(player);
                } else if (click.isRightClick() && !actionsFor(card.pluginName()).isEmpty()) {
                    openGameActions(player, card.pluginName());
                } else {
                    openConfigEditor(player, card.pluginName(), 0);
                }
                return;
            }
        }
    }

    private void handleConfigClick(Player player, GuiHolder holder, int slot, ItemStack clicked, ClickType click) {
        String pluginName = holder.targetPlugin();
        int page = holder.page();
        JavaPlugin target = getEnabledPlugin(pluginName);
        if (target == null) {
            openDashboard(player);
            return;
        }

        if (slot == 45 && page > 0) {
            openConfigEditor(player, pluginName, page - 1);
            return;
        }
        if (slot == 46) {
            if ("RIMSCore".equals(pluginName)) {
                captureLocation(player, target, "lobby", true);
                openConfigEditor(player, pluginName, page);
                return;
            }
            if ("RIMSPit".equals(pluginName)) {
                Location loc = player.getLocation();
                FileConfiguration cfg = target.getConfig();
                cfg.set("arena.world", loc.getWorld().getName());
                cfg.set("arena.center-x", round2(loc.getX()));
                cfg.set("arena.center-y", round2(loc.getY()));
                cfg.set("arena.center-z", round2(loc.getZ()));
                saveAndNotify(target);
                player.sendMessage(Component.text("[RIMS-GUI] 已将天坑中心更新为你当前脚下位置。", NamedTextColor.GREEN));
                openConfigEditor(player, pluginName, page);
                return;
            }
        }
        if (slot == 47) {
            if ("RIMSSwon".equals(pluginName)) {
                openSwonDisasters(player, 0);
                return;
            }
            if ("RIMSPit".equals(pluginName) || "RIMSBridge".equals(pluginName) || "RIMSDuel".equals(pluginName) || "RIMSGui".equals(pluginName)) {
                openKitEditor(player, pluginName);
                return;
            }
        }
        if (slot == 48) {
            core.reloads().reload(pluginName);
            if (target == core) core.plan().reloadConfig();
            player.sendMessage(Component.text("[RIMS-GUI] 已热重载 " + pluginName + " 配置。", NamedTextColor.GOLD));
            openConfigEditor(player, pluginName, page);
            return;
        }
        if (slot == 49) {
            openDashboard(player);
            return;
        }
        if (slot == 50) {
            saveAndNotify(target);
            player.sendMessage(Component.text("[RIMS-GUI] 已保存并通知 " + pluginName + " 刷新配置。", NamedTextColor.GREEN));
            return;
        }
        if (slot == 53) {
            openConfigEditor(player, pluginName, page + 1);
            return;
        }

        if (!clicked.hasItemMeta()) return;
        String path = clicked.getItemMeta().getPersistentDataContainer().get(configPathKey, PersistentDataType.STRING);
        if (path == null) return;

        FileConfiguration cfg = target.getConfig();
        Object val = cfg.get(path);

        if (val instanceof List<?>) {
            openListEditor(player, pluginName, path, 0);
            return;
        }

        if (click == ClickType.MIDDLE || click == ClickType.DROP) {
            startChatInput(player, new ChatEditRequest(ChatEditMode.SCALAR, pluginName, path, page, -1), val);
            return;
        }

        if (val instanceof Boolean b) {
            cfg.set(path, !b);
            saveAndNotify(target);
            openConfigEditor(player, pluginName, page);
        } else if (val instanceof Integer n) {
            int delta = switch (click) {
                case LEFT -> 1;
                case RIGHT -> -1;
                case SHIFT_LEFT -> 10;
                case SHIFT_RIGHT -> -10;
                default -> 0;
            };
            if (delta != 0) {
                cfg.set(path, n + delta);
                saveAndNotify(target);
                openConfigEditor(player, pluginName, page);
            }
        } else if (val instanceof Double d) {
            double delta = switch (click) {
                case LEFT -> 0.5;
                case RIGHT -> -0.5;
                case SHIFT_LEFT -> 5.0;
                case SHIFT_RIGHT -> -5.0;
                default -> 0.0;
            };
            if (delta != 0.0) {
                cfg.set(path, round2(d + delta));
                saveAndNotify(target);
                openConfigEditor(player, pluginName, page);
            }
        } else if (val instanceof String s) {
            List<String> presets = stringEnumPresets(path);
            if (presets != null && !click.isShiftClick()) {
                int idx = presets.indexOf(s.toUpperCase(Locale.ROOT));
                cfg.set(path, presets.get((idx + 1) % presets.size()));
                saveAndNotify(target);
                openConfigEditor(player, pluginName, page);
            } else {
                startChatInput(player, new ChatEditRequest(ChatEditMode.SCALAR, pluginName, path, page, -1), val);
            }
        } else {
            startChatInput(player, new ChatEditRequest(ChatEditMode.SCALAR, pluginName, path, page, -1), val);
        }
    }

    private void handleListClick(Player player, GuiHolder holder, int slot, ItemStack clicked, ClickType click) {
        String pluginName = holder.targetPlugin();
        String listPath = holder.extraPath();
        int page = holder.page();
        JavaPlugin target = getEnabledPlugin(pluginName);
        if (target == null || listPath == null) {
            openDashboard(player);
            return;
        }

        if (slot == 45 && page > 0) {
            openListEditor(player, pluginName, listPath, page - 1);
            return;
        }
        if (slot == 47) {
            startChatInput(player, new ChatEditRequest(ChatEditMode.LIST_ADD, pluginName, listPath, page, -1), "追加新元素");
            return;
        }
        if (slot == 49) {
            openConfigEditor(player, pluginName, 0);
            return;
        }
        if (slot == 53) {
            openListEditor(player, pluginName, listPath, page + 1);
            return;
        }

        if (!clicked.hasItemMeta()) return;
        Integer idx = clicked.getItemMeta().getPersistentDataContainer().get(metaIndexKey, PersistentDataType.INTEGER);
        if (idx == null) return;

        List<Object> mutable = new ArrayList<>();
        List<?> rawList = target.getConfig().getList(listPath);
        if (rawList != null) mutable.addAll(rawList);
        if (idx < 0 || idx >= mutable.size()) return;

        if (click.isRightClick()) {
            Object removed = mutable.remove(idx.intValue());
            target.getConfig().set(listPath, mutable);
            saveAndNotify(target);
            player.sendMessage(Component.text("[RIMS-GUI] 已删除列表项 [" + idx + "] = " + removed, NamedTextColor.YELLOW));
            openListEditor(player, pluginName, listPath, page);
        } else {
            startChatInput(player, new ChatEditRequest(ChatEditMode.LIST_EDIT_INDEX, pluginName, listPath, page, idx), mutable.get(idx));
        }
    }

    private void handleSwonClick(Player player, GuiHolder holder, int slot, ItemStack clicked, ClickType click) {
        JavaPlugin swon = getEnabledPlugin("RIMSSwon");
        if (swon == null) {
            openDashboard(player);
            return;
        }
        int page = holder.page();

        if (slot == 45 && page > 0) {
            openSwonDisasters(player, page - 1);
            return;
        }
        if (slot == 46) {
            ConfigurationSection sec = swon.getConfig().getConfigurationSection("disasters");
            if (sec != null) {
                for (String k : sec.getKeys(false)) {
                    swon.getConfig().set("disasters." + k + ".enabled", true);
                }
                saveAndNotify(swon);
                player.sendMessage(Component.text("[RIMS-GUI] 已启用全部 40 种 SWON 灾害。", NamedTextColor.GREEN));
            }
            openSwonDisasters(player, page);
            return;
        }
        if (slot == 47) {
            ConfigurationSection sec = swon.getConfig().getConfigurationSection("disasters");
            if (sec != null) {
                for (String k : sec.getKeys(false)) {
                    swon.getConfig().set("disasters." + k + ".weight", 1.0);
                }
                saveAndNotify(swon);
                player.sendMessage(Component.text("[RIMS-GUI] 已重置全部 SWON 灾害权重为 1.0。", NamedTextColor.GOLD));
            }
            openSwonDisasters(player, page);
            return;
        }
        if (slot == 49) {
            openConfigEditor(player, "RIMSSwon", 0);
            return;
        }
        if (slot == 53) {
            openSwonDisasters(player, page + 1);
            return;
        }

        if (!clicked.hasItemMeta()) return;
        String key = clicked.getItemMeta().getPersistentDataContainer().get(configPathKey, PersistentDataType.STRING);
        if (key == null) return;

        if (click == ClickType.SHIFT_LEFT) {
            double cur = swon.getConfig().getDouble("disasters." + key + ".weight", 1.0);
            startChatInput(player, new ChatEditRequest(ChatEditMode.SWON_WEIGHT, "RIMSSwon", "disasters." + key + ".weight", page, -1), cur);
        } else if (click.isRightClick()) {
            double cur = swon.getConfig().getDouble("disasters." + key + ".weight", 1.0);
            double next = WEIGHT_STEPS[0];
            for (int i = 0; i < WEIGHT_STEPS.length; i++) {
                if (Math.abs(cur - WEIGHT_STEPS[i]) < 0.05) {
                    next = WEIGHT_STEPS[(i + 1) % WEIGHT_STEPS.length];
                    break;
                }
            }
            swon.getConfig().set("disasters." + key + ".weight", next);
            saveAndNotify(swon);
            openSwonDisasters(player, page);
        } else {
            boolean cur = swon.getConfig().getBoolean("disasters." + key + ".enabled", true);
            swon.getConfig().set("disasters." + key + ".enabled", !cur);
            saveAndNotify(swon);
            openSwonDisasters(player, page);
        }
    }

    private void handleKitClick(Player player, GuiHolder holder, int slot, ItemStack clicked, ClickType click) {
        String pluginName = holder.targetPlugin();
        JavaPlugin target = getEnabledPlugin(pluginName);
        if (target == null) {
            openDashboard(player);
            return;
        }
        if (slot == 31) {
            openConfigEditor(player, pluginName, 0);
            return;
        }
        if (!clicked.hasItemMeta()) return;
        String basePath = clicked.getItemMeta().getPersistentDataContainer().get(configPathKey, PersistentDataType.STRING);
        if (basePath == null) return;

        if (click == ClickType.SHIFT_RIGHT) {
            KitStorage.clearKit(target.getConfig(), basePath);
            saveAndNotify(target);
            player.sendMessage(Component.text("[RIMS-GUI] 已清除自定义 Kit（" + pluginName + " · " + basePath + "），恢复默认装备。", NamedTextColor.YELLOW));
            openKitEditor(player, pluginName);
        } else if (click.isRightClick()) {
            boolean ok = KitStorage.applyToPlayer(target.getConfig(), basePath, player);
            player.sendMessage(Component.text(
                ok ? "[RIMS-GUI] 已将已保存的自定义 Kit 发放到你的背包。" : "[RIMS-GUI] 当前尚未录制自定义 Kit，仍使用插件默认装备。",
                ok ? NamedTextColor.AQUA : NamedTextColor.GRAY
            ));
        } else {
            KitStorage.saveFromPlayer(target.getConfig(), basePath, player);
            saveAndNotify(target);
            player.sendMessage(Component.text("[RIMS-GUI] 已将你当前背包+护甲+副手保存为 " + pluginName + " 的预设 Kit！", NamedTextColor.GREEN));
            openKitEditor(player, pluginName);
        }
    }

    private void handleOpsClick(Player player, int slot, ItemStack clicked) {
        if (slot == 31) {
            openDashboard(player);
            return;
        }
        if (slot == 16) {
            boolean next = !Bukkit.hasWhitelist();
            Bukkit.setWhitelist(next);
            player.sendMessage(Component.text("[RIMS-GUI] 服务器白名单已" + (next ? "开启" : "关闭") + "。", next ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
            openServerOps(player);
            return;
        }
        if (!clicked.hasItemMeta()) return;
        String cmd = clicked.getItemMeta().getPersistentDataContainer().get(actionCmdKey, PersistentDataType.STRING);
        if (cmd != null && !cmd.isBlank()) {
            player.closeInventory();
            Bukkit.dispatchCommand(player, cmd);
        }
    }

    private void handleActionsClick(Player player, GuiHolder holder, int slot, ItemStack clicked) {
        if (slot == 27) {
            openConfigEditor(player, holder.targetPlugin(), 0);
            return;
        }
        if (slot == 31) {
            openDashboard(player);
            return;
        }
        if (!clicked.hasItemMeta()) return;
        String cmd = clicked.getItemMeta().getPersistentDataContainer().get(actionCmdKey, PersistentDataType.STRING);
        if (cmd != null && !cmd.isBlank()) {
            player.closeInventory();
            Bukkit.dispatchCommand(player, cmd);
        }
    }

    private void startChatInput(Player player, ChatEditRequest req, Object currentVal) {
        chatEdits.put(player.getUniqueId(), req);
        player.closeInventory();
        player.sendMessage(Component.text("[RIMS-GUI] 请在聊天框输入 ", NamedTextColor.GOLD)
            .append(Component.text(req.pluginName() + " -> " + req.configPath(), NamedTextColor.AQUA))
            .append(Component.text(" 的新值（当前：" + currentVal + "），输入 cancel 取消：", NamedTextColor.GOLD)));
    }

    @EventHandler
    public void onChatEdit(AsyncChatEvent event) {
        Player player = event.getPlayer();
        ChatEditRequest req = chatEdits.remove(player.getUniqueId());
        if (req == null) return;
        event.setCancelled(true);

        String input = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (input.equalsIgnoreCase("cancel")) {
                player.sendMessage(Component.text("[RIMS-GUI] 已取消修改。", NamedTextColor.GRAY));
                reopenAfterChat(player, req);
                return;
            }
            JavaPlugin target = getEnabledPlugin(req.pluginName());
            if (target == null) return;
            FileConfiguration cfg = target.getConfig();
            try {
                switch (req.mode()) {
                    case SCALAR -> {
                        Object old = cfg.get(req.configPath());
                        if (old instanceof Integer) cfg.set(req.configPath(), Integer.parseInt(input));
                        else if (old instanceof Double) cfg.set(req.configPath(), Double.parseDouble(input));
                        else if (old instanceof Boolean) cfg.set(req.configPath(), Boolean.parseBoolean(input));
                        else cfg.set(req.configPath(), input);
                    }
                    case SWON_WEIGHT -> cfg.set(req.configPath(), Math.max(0.0, round2(Double.parseDouble(input))));
                    case LIST_ADD -> {
                        List<Object> list = new ArrayList<>();
                        List<?> raw = cfg.getList(req.configPath());
                        if (raw != null) list.addAll(raw);
                        list.add(parseAutoType(input));
                        cfg.set(req.configPath(), list);
                    }
                    case LIST_EDIT_INDEX -> {
                        List<Object> list = new ArrayList<>();
                        List<?> raw = cfg.getList(req.configPath());
                        if (raw != null) list.addAll(raw);
                        if (req.listIndex() >= 0 && req.listIndex() < list.size()) {
                            list.set(req.listIndex(), parseAutoType(input));
                            cfg.set(req.configPath(), list);
                        }
                    }
                }
                saveAndNotify(target);
                player.sendMessage(Component.text("[RIMS-GUI] 已更新 " + req.configPath() + " → " + input, NamedTextColor.GREEN));
            } catch (Exception ex) {
                player.sendMessage(Component.text("[RIMS-GUI] 输入格式无效：" + ex.getMessage(), NamedTextColor.RED));
            }
            reopenAfterChat(player, req);
        });
    }

    private void reopenAfterChat(Player player, ChatEditRequest req) {
        switch (req.mode()) {
            case SCALAR -> openConfigEditor(player, req.pluginName(), req.returnPage());
            case LIST_ADD, LIST_EDIT_INDEX -> openListEditor(player, req.pluginName(), req.configPath(), req.returnPage());
            case SWON_WEIGHT -> openSwonDisasters(player, req.returnPage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> giveLobbyItemsIfInLobby(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> giveLobbyItemsIfInLobby(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> giveLobbyItemsIfInLobby(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isLobbyTool(event.getItemInHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isLobbyTool(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        Player p = event.getPlayer();
        if (isGameMenuClock(item)) {
            event.setCancelled(true);
            openGameMenu(p);
            return;
        }
        if (isAdminOpener(item)) {
            event.setCancelled(true);
            if (!p.hasPermission("rims.admin")) {
                p.sendMessage(Component.text("[RIMS-GUI] 需要 rims.admin 权限才能打开综合配置面板。", NamedTextColor.RED));
                return;
            }
            openDashboard(p);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        chatEdits.remove(event.getPlayer().getUniqueId());
    }

    // ==================== 辅助方法 ====================

    private void captureLocation(Player player, JavaPlugin target, String basePath, boolean withRotation) {
        Location loc = player.getLocation();
        FileConfiguration cfg = target.getConfig();
        cfg.set(basePath + ".world", loc.getWorld().getName());
        cfg.set(basePath + ".x", round2(loc.getX()));
        cfg.set(basePath + ".y", round2(loc.getY()));
        cfg.set(basePath + ".z", round2(loc.getZ()));
        if (withRotation) {
            cfg.set(basePath + ".yaw", round2(loc.getYaw()));
            cfg.set(basePath + ".pitch", round2(loc.getPitch()));
        }
        saveAndNotify(target);
        player.sendMessage(Component.text("[RIMS-GUI] 已将 " + basePath + " 坐标更新为你当前脚下位置。", NamedTextColor.GREEN));
    }

    private void saveAndNotify(JavaPlugin target) {
        target.saveConfig();
        core.reloads().notifyUpdated(target.getName());
        if (target == core) {
            core.plan().reloadConfig();
        }
    }

    private static JavaPlugin getEnabledPlugin(String name) {
        Plugin raw = Bukkit.getPluginManager().getPlugin(name);
        return (raw instanceof JavaPlugin jp && jp.isEnabled()) ? jp : null;
    }

    private static Object parseAutoType(String s) {
        if (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false")) return Boolean.parseBoolean(s);
        try { return Integer.parseInt(s); } catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(s); } catch (NumberFormatException ignored) {}
        return s;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private ItemStack buildConfigItem(String path, Object val) {
        Material icon;
        NamedTextColor color;
        List<Component> lore = new ArrayList<>();
        String desc = describeConfigKey(path);
        if (desc != null && !desc.isEmpty()) {
            lore.add(Component.text(desc, NamedTextColor.GRAY));
        }
        lore.add(Component.text("当前值：" + val, NamedTextColor.WHITE));
        lore.add(Component.empty());

        if (val instanceof Boolean b) {
            icon = b ? Material.LIME_WOOL : Material.RED_WOOL;
            color = b ? NamedTextColor.GREEN : NamedTextColor.RED;
            lore.add(Component.text("▸ 点击切换：true ↔ false", NamedTextColor.YELLOW));
        } else if (val instanceof Integer) {
            icon = Material.CLOCK;
            color = NamedTextColor.AQUA;
            lore.add(Component.text("▸ 左键 +1 ｜ 右键 -1", NamedTextColor.GREEN));
            lore.add(Component.text("▸ Shift+左键 +10 ｜ Shift+右键 -10", NamedTextColor.GOLD));
            lore.add(Component.text("▸ 按 Q / 中键：聊天框精确输入", NamedTextColor.GRAY));
        } else if (val instanceof Double) {
            icon = Material.GLOWSTONE_DUST;
            color = NamedTextColor.YELLOW;
            lore.add(Component.text("▸ 左键 +0.5 ｜ 右键 -0.5", NamedTextColor.GREEN));
            lore.add(Component.text("▸ Shift+左键 +5.0 ｜ Shift+右键 -5.0", NamedTextColor.GOLD));
            lore.add(Component.text("▸ 按 Q / 中键：聊天框精确输入", NamedTextColor.GRAY));
        } else if (val instanceof List<?> l) {
            icon = Material.WRITABLE_BOOK;
            color = NamedTextColor.LIGHT_PURPLE;
            lore.add(Component.text("共 " + l.size() + " 项元素", NamedTextColor.GRAY));
            lore.add(Component.text("▸ 点击打开可视化列表编辑子菜单", NamedTextColor.GREEN));
        } else {
            icon = Material.PAPER;
            color = NamedTextColor.GOLD;
            if (stringEnumPresets(path) != null) {
                lore.add(Component.text("▸ 点击循环切换预设值", NamedTextColor.GREEN));
                lore.add(Component.text("▸ Shift+点击：聊天框自定义输入", NamedTextColor.GRAY));
            } else {
                lore.add(Component.text("▸ 点击在聊天框输入新文本", NamedTextColor.YELLOW));
            }
        }

        ItemStack item = makeItem(icon, path, color, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(configPathKey, PersistentDataType.STRING, path);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static List<String> stringEnumPresets(String path) {
        if ("music.sound-source".equals(path)) return List.of("MUSIC", "MASTER", "UI", "RECORD");
        if ("game-mode".equals(path)) return List.of("COMPETITIVE", "STANDARD", "ARCADE");
        if ("arena.map-variant".equals(path)) return List.of("AUTO", "PILLARS", "RINGS", "CROSS");
        if ("default-map-pool".equals(path)) return List.of("STANDARD", "CLASSIC", "RANDOM");
        return null;
    }

    private static String describeConfigKey(String path) {
        if (path == null) return null;
        return switch (path) {
            // RIMSCore
            case "lobby.world" -> "主大厅所在的世界名";
            case "lobby.x" -> "大厅出生点 X 坐标";
            case "lobby.y" -> "大厅出生点 Y 坐标";
            case "lobby.z" -> "大厅出生点 Z 坐标";
            case "lobby.yaw" -> "大厅出生点水平朝向 (Yaw)";
            case "lobby.pitch" -> "大厅出生点俯仰视角 (Pitch)";
            case "lobby.protect.prevent-block-break" -> "大厅禁止非创造玩家破坏方块";
            case "lobby.protect.prevent-block-place" -> "大厅禁止非创造玩家放置方块";
            case "lobby.protect.prevent-hunger" -> "大厅禁止掉饥饿值";
            case "lobby.protect.prevent-damage" -> "大厅免疫一切伤害（摔落/火焰/PvP等）";
            case "lobby.protect.void-rescue" -> "大厅掉入虚空时自动传回出生点";
            case "lobby.protect.void-y" -> "大厅触发虚空拉回的 Y 高度阈值";
            case "music.sound-source" -> "RIMS 背景音乐使用的客户端音量通道";
            case "music.lobby-tracks" -> "自定义大厅准备曲目池（留空用内置）";
            case "plan.prepare-timeout-ticks" -> "备场建图最大兜底超时时间（tick，20t=1秒）";
            case "plan.default-lobby-seconds" -> "默认报名倒计时时长（秒）";

            // 通用玩法项
            case "lobby-time-seconds" -> "本玩法报名倒计时（秒；0 = 跟随 RIMSCore 默认值）";
            case "signup-time-seconds" -> "1v1 单挑报名倒计时（秒；0 = 跟随 RIMSCore 默认值）";
            case "min-players" -> "本玩法最少开局人数";
            case "max-players" -> "本玩法单局人数上限";
            case "void-y" -> "掉落判负 / 判死的虚空 Y 高度";
            case "kit.enabled" -> "是否启用通过 Kit 录制器保存的自定义装备";

            // RIMSTrace
            case "enabled" -> "是否启用伤害追溯系统";
            case "expire-seconds" -> "击杀归因有效时间窗口（秒）";
            case "min-damage-threshold" -> "记录伤害的最小阈值（低于此值忽略）";
            case "actionbar.enabled" -> "是否在 ActionBar 实时显示承伤占比";
            case "broadcast-elimination" -> "淘汰时是否在公屏播报伤害来源明细";
            case "leaderboard-size" -> "赛后伤害排行榜展示前几名";

            // RIMSGui
            case "opener-item.material" -> "管理员面板终端物品材质";
            case "opener-item.name" -> "管理员面板终端显示名称";
            case "lobby-items.enabled" -> "进大厅时是否自动发放 1 号钟表与 9 号命令方块";
            case "lobby-items.game-menu-slot" -> "玩家游戏菜单钟表所在快捷栏槽位 (0~8)";
            case "lobby-items.admin-panel-slot" -> "管理员配置终端所在快捷栏槽位 (0~8)";
            case "lobby-kit.player.enabled" -> "是否启用已录制的普通玩家大厅 Kit";
            case "lobby-kit.admin.enabled" -> "是否启用已录制的管理员大厅 Kit";
            case "click-sound" -> "GUI 按钮点击反馈音效";
            case "allow-third-party-shortcuts" -> "是否允许运维页调用第三方插件快捷命令";
            case "custom-shortcuts" -> "运维页自定义快捷命令列表";

            // RIMSPit
            case "max-level" -> "天坑最高等级上限";
            case "xp-per-level" -> "每升一级所需的基础经验系数";
            case "level-reward" -> "每次升级赠送的金币数量";
            case "kill-gold" -> "每次击杀获得的基础金币";
            case "kill-xp" -> "每次击杀获得的基础经验";
            case "prestige-max" -> "最高可转生次数";
            case "prestige.gold-multiplier" -> "每次转生提供的金币收益倍率";
            case "kill-rewards.speed-level" -> "击杀后获得的迅捷药水等级";
            case "kill-rewards.speed-seconds" -> "击杀后迅捷效果持续秒数";
            case "kill-rewards.gapple-amount" -> "击杀后奖励的金苹果数量";
            case "arena.world" -> "天坑独立场地世界名";
            case "arena.center-x" -> "天坑场地中心 X 坐标";
            case "arena.center-y" -> "天坑场地中心 Y 坐标";
            case "arena.center-z" -> "天坑场地中心 Z 坐标";
            case "arena.spawn-radius" -> "天坑上方出生环随机半径（格）";
            case "arena.drop-y" -> "天坑底部摔落/回收判定 Y 高度";
            case "prices.gapple" -> "商店购买金苹果所需金币";
            case "prices.pearl" -> "商店购买末影珍珠所需金币";
            case "prices.steak" -> "商店购买牛排所需金币";
            case "prices.arrows" -> "商店购买箭矢所需金币";
            case "map-id" -> "天坑当前使用的地图编号";

            // RIMSDuel
            case "freeze-countdown-seconds" -> "单挑传进场地后的开战冻结倒计时（秒）";
            case "match-timeout-seconds" -> "单挑单局最长超时判平时间（秒）";
            case "heal-on-kill" -> "击杀后是否立即恢复胜者血量";
            case "spectator-enabled" -> "是否允许其他玩家 /duel spec 观战";
            case "default-map-pool" -> "默认抽取的竞技场地图池";
            case "crossbow.upgrade-minutes" -> "连弩模式石剑自动升级的时间节点（分钟）";

            // RIMSBridge
            case "target-goals" -> "率先达到多少分直接获胜";
            case "time-limit-seconds" -> "战桥常规赛限时（秒）";
            case "respawn-delay-ticks" -> "落水/阵亡后的复活等待时间（tick）";
            case "dc-grace-ticks" -> "玩家断线重连宽限保护时间（tick）";
            case "restore-on-goal" -> "每次进球后是否重建清空桥面方块";
            case "arrow-max" -> "玩家身上最多可持有的箭矢数量";
            case "arrow-base-ticks" -> "缺箭时自动补箭的基础间隔（tick）";
            case "arrow-step-ticks" -> "每多缺一支箭缩短的补箭间隔（tick）";
            case "arrow-min-ticks" -> "自动补箭的最短间隔下限（tick）";
            case "auto-balance" -> "开局时是否自动平衡红蓝两队人数";
            case "overtime.enabled" -> "时间到平局时是否进入加时赛";
            case "overtime.sudden-death" -> "加时赛是否一球绝杀";
            case "team-prefix.red" -> "红队显示名称前缀";
            case "team-prefix.blue" -> "蓝队显示名称前缀";

            // RIMSColorParty
            case "wait-start-ticks" -> "第 1 轮寻色初始等待时间（tick）";
            case "wait-step-ticks" -> "每轮缩短的寻色等待时间（tick）";
            case "wait-min-ticks" -> "寻色等待时间的最短下限（tick）";
            case "fall-delay-ticks" -> "非目标色块坍塌后维持空洞的时长（tick）";
            case "fall-buffer-blocks" -> "判定掉落淘汰的棋盘下方缓冲格数";
            case "round-gap-ticks" -> "两轮之间的休息间隔（tick）";
            case "clump-start" -> "棋盘初始色块聚簇尺寸（越大越简单）";
            case "clump-min" -> "棋盘最小色块聚簇尺寸下限";
            case "board.size" -> "棋盘边长（格，默认 60×60）";
            case "board.y" -> "棋盘所在 Y 高度";
            case "board.tile-count" -> "棋盘使用的色块种类数量";
            case "elimination-y" -> "掉落淘汰的绝对 Y 高度";
            case "pvp" -> "色盲派对对局内是否允许玩家互相攻击";
            case "regen-floor-each-round" -> "每轮结束后是否重新生成随机色块棋盘";

            // RIMSFbo
            case "to-top-duration-seconds" -> "To Top 积分模式单局时长（秒）";
            case "arrow-interval-ticks" -> "天空随机掉落箭矢的间隔（tick）";
            case "pearl-interval-ticks" -> "天空随机掉落末影珍珠的间隔（tick）";
            case "refill-interval-ticks" -> "定时补发方块/物资的间隔（tick）";
            case "temp-wool-ticks" -> "玩家放置的临时羊毛自动消失时间（tick）";
            case "kill-score" -> "To Top 模式下每次击落得分";
            case "knockback-stick.level" -> "击退棒的击退附魔等级";
            case "bow.punch-level" -> "弓箭的冲击附魔等级";
            case "arena.map-variant" -> "擂台地图样式（AUTO 为随机）";

            // RIMSSwon
            case "transition-seconds" -> "每阶段开始前的灾害预告过渡时长（秒）";
            case "stage-seconds" -> "每个灾害阶段的持续时长（秒）";
            case "total-stages" -> "进入终局前的总灾害阶段数";
            case "final-wait-seconds" -> "全部阶段结束后的终局对峙等待时长（秒）";
            case "deathmatch-seconds" -> "终局死斗模式持续时长（秒）";
            case "game-mode" -> "玩法模式（竞技 / 标准 / 街机）";
            case "clause-chance-percent" -> "副灾害抽到条款（而非附加刑）的概率（%）";
            case "major-duration-stages" -> "主刑灾害默认持续的阶段数";
            case "allow-major-stack" -> "是否允许同时叠加多个主刑灾害";
            case "damage-multiplier" -> "灾害伤害全局倍率";
            case "waterline-start-y" -> "洪水灾害起始水位 Y 高度";
            case "lava-start-y" -> "熔岩上涨灾害起始液面 Y 高度";
            case "flood.max-y" -> "洪水/熔岩上涨的最高 Y 高度上限";

            // RIMSPubb
            case "prep-seconds" -> "落地后的和平搜刮准备阶段时长（秒）";
            case "drop-mode" -> "开局是否启用高空鞘翅跳伞空投";
            case "loot-count" -> "开局在地图上随机投放的物资潜影盒总数";
            case "tier1-cutoff" -> "稀有（蓝箱）占比阈值（0~100）";
            case "tier2-cutoff" -> "稀有+史诗累计占比阈值（超出为传说黄箱）";
            case "phase-wait-seconds" -> "各阶段安全区等待缩圈时长列表（秒）";
            case "shrink-seconds" -> "各阶段毒圈收缩耗时列表（秒）";
            case "border-sizes" -> "各阶段安全区边长尺寸列表（格）";
            case "border-damages" -> "各阶段毒圈基础每秒伤害列表";
            case "final-bare-seconds" -> "缩至极小圈前的最后缓冲时长（秒）";
            case "airdrop-enabled" -> "对局中是否启用红色空投补给箱";
            case "airdrop.interval-seconds" -> "空投补给箱投放间隔（秒）";
            case "airdrop.loot-count" -> "单个空投箱内随机生成的物品格数";
            case "zone.exposure-ramp-ticks" -> "毒圈外暴露伤害递增爬坡周期（tick）";
            case "zone.max-multiplier" -> "毒圈暴露伤害最高递增倍率上限";
            case "zone.damage-scale" -> "毒圈伤害全局倍率系数";
            case "items.rockets-enabled" -> "是否启用 PUBB 7 种特色火箭筒";
            case "items.traps-enabled" -> "是否启用 PUBB 4 种投掷陷阱";
            case "items.interfere-enabled" -> "是否启用 PUBB 6 种背包干扰器";
            case "items.rocket-damage-multiplier" -> "火箭筒爆炸伤害倍率";
            case "mapgen.chunks-per-tick" -> "异步建图每 tick 处理的地形块速率";

            // RIMSLoot
            case "repeater-crossbow.magazine-size" -> "诸葛连弩单个弹匣装弹量（发）";
            case "repeater-crossbow.cooldown-ticks" -> "诸葛连弩连发射击冷却（tick，4t=0.2秒）";
            case "wall-brick.width" -> "筑墙砖生成掩体墙的宽度（格）";
            case "wall-brick.height" -> "筑墙砖生成掩体墙的高度（格）";
            case "wall-brick.distance" -> "筑墙砖生成位置距玩家前方的距离（格）";
            case "wall-brick.material" -> "筑墙砖生成的方块材质";
            case "got-to-go.cooldown-seconds" -> "「回见！」闪避脱战冷却时间（秒）";
            case "got-to-go.dash-power" -> "「回见！」后撤弹射力度";
            case "c4.fuse-ticks" -> "C4 定时炸弹引信倒计时（tick）";
            case "c4.explosion-power" -> "C4 爆炸威力系数";
            case "c4.break-blocks" -> "C4 爆炸是否破坏地形方块";
            case "rescue-platform.radius" -> "救援平台生成半径（2=5×5 平台）";
            case "rescue-platform.material" -> "救援平台使用的方块材质";
            case "rescue-platform.duration-seconds" -> "救援平台自动消失前的持续秒数";
            default -> {
                if (path.startsWith("modes.") && path.endsWith(".enabled")) {
                    yield "是否启用 " + path.split("\\.")[1] + " 模式";
                }
                if (path.startsWith("modes.") && path.endsWith(".kit.enabled")) {
                    yield "是否为 " + path.split("\\.")[1] + " 模式使用自定义录制 Kit";
                }
                if (path.startsWith("pubb-artifact-chance-percent.")) {
                    yield "PUBB " + path.substring("pubb-artifact-chance-percent.".length()) + " 品质箱抽中 RIMSLoot 神器的概率（%）";
                }
                yield null;
            }
        };
    }

    private static List<KitTarget> kitTargetsFor(String pluginName) {
        return switch (pluginName) {
            case "RIMSPit" -> List.of(
                new KitTarget(13, "天坑入场装备 (kit)", "kit", Material.IRON_CHESTPLATE)
            );
            case "RIMSBridge" -> List.of(
                new KitTarget(13, "战桥默认装备 (kit)", "kit", Material.WOODEN_SWORD)
            );
            case "RIMSDuel" -> List.of(
                new KitTarget(11, "Classic 模式 Kit", "modes.classic.kit", Material.IRON_SWORD),
                new KitTarget(12, "Sumo 模式 Kit", "modes.sumo.kit", Material.SLIME_BALL),
                new KitTarget(13, "BuildUHC 模式 Kit", "modes.builduhc.kit", Material.DIAMOND_SWORD),
                new KitTarget(14, "Archer 模式 Kit", "modes.archer.kit", Material.BOW),
                new KitTarget(15, "Crossbow 模式 Kit", "modes.crossbow.kit", Material.CROSSBOW)
            );
            case "RIMSGui" -> List.of(
                new KitTarget(12, "普通玩家大厅 Kit (lobby-kit.player)", "lobby-kit.player", Material.CLOCK),
                new KitTarget(14, "管理员大厅 Kit (lobby-kit.admin)", "lobby-kit.admin", Material.COMMAND_BLOCK)
            );
            default -> List.of();
        };
    }

    private static List<ActionButton> actionsFor(String pluginName) {
        return switch (pluginName) {
            case "RIMSPubb" -> List.of(
                new ActionButton(10, Material.LIME_DYE, "开启 PUBB 报名", NamedTextColor.GREEN, "pubb start", "60 秒报名 + 并行建图"),
                new ActionButton(11, Material.FEATHER, "直开 PUBB（调试）", NamedTextColor.YELLOW, "pubb run", "跳过报名倒计时，建图完直接空投"),
                new ActionButton(12, Material.RED_DYE, "停止 PUBB", NamedTextColor.RED, "pubb stop", "中止当前大逃杀并撤离"),
                new ActionButton(14, Material.GRASS_BLOCK, "重建 25 格地形", NamedTextColor.AQUA, "pubb debug mapgen", "异步分 tick 铺设 31 模块地图"),
                new ActionButton(15, Material.CHEST, "投放空投补给箱", NamedTextColor.GOLD, "pubb debug airdrop", "在安全区内投放红色空投箱"),
                new ActionButton(16, Material.CLOCK, "推进下一阶段", NamedTextColor.LIGHT_PURPLE, "pubb debug nextphase", "立即跳至缩圈/下一阶段")
            );
            case "RIMSSwon" -> List.of(
                new ActionButton(11, Material.LIME_DYE, "开启天弃之子报名", NamedTextColor.GREEN, "swon lobby", "60 秒报名大厅"),
                new ActionButton(12, Material.TNT, "立即发车", NamedTextColor.GOLD, "swon start", "跳过大厅直接跳伞入场"),
                new ActionButton(14, Material.RED_DYE, "停止天弃之子", NamedTextColor.RED, "swon stop", "中止当前对局并清理灾害"),
                new ActionButton(15, Material.COMPASS, "查看状态", NamedTextColor.AQUA, "swon status", "输出当前阶段与活跃灾害")
            );
            case "RIMSBridge" -> List.of(
                new ActionButton(10, Material.LIME_DYE, "开启战桥报名", NamedTextColor.GREEN, "bridge start", "60 秒报名 + 并行建桥"),
                new ActionButton(11, Material.IRON_SWORD, "单人调试直开", NamedTextColor.YELLOW, "bridge test", "单人即可测试进球与复位"),
                new ActionButton(13, Material.BRICKS, "按 5 段模板重建战场", NamedTextColor.AQUA, "bridge debug build", "重新粘贴 5 个 NBT 战桥结构"),
                new ActionButton(15, Material.RED_DYE, "停止战桥", NamedTextColor.RED, "bridge stop", "中止本局并返回大厅")
            );
            case "RIMSColorParty" -> List.of(
                new ActionButton(10, Material.LIME_DYE, "开启色盲派对报名", NamedTextColor.GREEN, "colorparty start", "建棋盘后开启 60 秒报名"),
                new ActionButton(11, Material.YELLOW_CONCRETE, "单人调试直开", NamedTextColor.YELLOW, "colorparty test", "3 秒后直接进入棋盘"),
                new ActionButton(13, Material.MAGENTA_CONCRETE, "重建 60×60 棋盘", NamedTextColor.AQUA, "colorparty debug build", "立即生成 32 色新棋盘"),
                new ActionButton(14, Material.TNT, "触发立即坍塌", NamedTextColor.GOLD, "colorparty debug skip", "跳过本轮寻色倒计时"),
                new ActionButton(16, Material.RED_DYE, "停止色盲派对", NamedTextColor.RED, "colorparty stop", "中止并清理棋盘")
            );
            case "RIMSDuel" -> List.of(
                new ActionButton(10, Material.IRON_SWORD, "开报 Classic", NamedTextColor.WHITE, "duel start classic", "经典铁套 1v1"),
                new ActionButton(11, Material.SLIME_BALL, "开报 Sumo", NamedTextColor.GREEN, "duel start sumo", "空手推落虚空"),
                new ActionButton(12, Material.DIAMOND_SWORD, "开报 BuildUHC", NamedTextColor.AQUA, "duel start builduhc", "钻套建战（禁自然回血）"),
                new ActionButton(13, Material.BOW, "开报 Archer", NamedTextColor.GOLD, "duel start archer", "力量无限弓对决"),
                new ActionButton(14, Material.CROSSBOW, "开报 Crossbow", NamedTextColor.LIGHT_PURPLE, "duel start crossbow", "连弩与阶段升级"),
                new ActionButton(16, Material.RED_DYE, "停止 Duel", NamedTextColor.RED, "duel stop", "中止单挑或报名")
            );
            case "RIMSFbo" -> List.of(
                new ActionButton(10, Material.NETHER_STAR, "开报随机模式", NamedTextColor.GOLD, "fbo start random", "60 秒报名（随机 to_death/to_top）"),
                new ActionButton(11, Material.IRON_SWORD, "开报 To Death", NamedTextColor.RED, "fbo start to_death", "最后存活者获胜"),
                new ActionButton(12, Material.GOLD_INGOT, "开报 To Top", NamedTextColor.YELLOW, "fbo start to_top", "限时击落最高分"),
                new ActionButton(14, Material.STICK, "管理员调试发车", NamedTextColor.AQUA, "fbo ministerstart", "单人快速开局测试"),
                new ActionButton(16, Material.RED_DYE, "停止 FBO", NamedTextColor.DARK_RED, "fbo stop", "中止 FBO 对局")
            );
            case "RIMSPit" -> List.of(
                new ActionButton(11, Material.GOLDEN_APPLE, "立即进入天坑", NamedTextColor.GREEN, "pit join", "随时直入，不占开场计划"),
                new ActionButton(12, Material.EMERALD, "打开补给商店", NamedTextColor.GOLD, "pit shop", "在坑内购买金苹果/珍珠/箭"),
                new ActionButton(14, Material.NETHER_STAR, "执行转生", NamedTextColor.LIGHT_PURPLE, "pit prestige", "满级后提升生命祝福"),
                new ActionButton(15, Material.RED_DYE, "结束整场天坑", NamedTextColor.RED, "pit stop", "疏散全员并收尾")
            );
            case "RIMSLoot" -> List.of(
                new ActionButton(11, Material.CROSSBOW, "打开特色武器图鉴", NamedTextColor.LIGHT_PURPLE, "rloot catalog", "浏览并左键领取全部 28+ 件神器武器"),
                new ActionButton(13, Material.ENDER_CHEST, "打开战利品池编辑器", NamedTextColor.GOLD, "rloot pool", "可视化调节 PUBB / Opencase / Artifacts 池权重"),
                new ActionButton(15, Material.REDSTONE_TORCH, "热重载武器库与池配置", NamedTextColor.GREEN, "rloot reload", "从磁盘重读 items.yml 与 pools.yml")
            );
            case "RIMSGui" -> List.of(
                new ActionButton(12, Material.CLOCK, "领取游戏菜单钟表", NamedTextColor.GOLD, "rgui clock", "用于摆包录制大厅 Kit"),
                new ActionButton(14, Material.COMMAND_BLOCK, "领取管理员命令方块", NamedTextColor.AQUA, "rgui item", "用于摆包录制管理员大厅 Kit")
            );
            default -> List.of();
        };
    }

    private static List<String> collectEditableKeys(String pluginName, FileConfiguration cfg) {
        List<String> keys = new ArrayList<>();
        for (String key : cfg.getKeys(true)) {
            if (cfg.isConfigurationSection(key)) continue;
            // 过滤掉由专用子面板管理的底层序列化字段与重复的 kit 开关
            if ("RIMSSwon".equals(pluginName) && key.startsWith("disasters.")) continue;
            if (key.equals("kit.enabled") || key.endsWith(".kit.enabled") || key.startsWith("lobby-kit.")) continue;
            if (key.endsWith(".contents") || key.endsWith(".armor") || key.endsWith(".offhand")) continue;
            keys.add(key);
        }
        return keys;
    }

    private static int countEditableKeys(String pluginName, Plugin plugin) {
        if (!(plugin instanceof JavaPlugin jp)) return 0;
        int base = collectEditableKeys(pluginName, jp.getConfig()).size();
        if ("RIMSSwon".equals(pluginName)) {
            ConfigurationSection sec = jp.getConfig().getConfigurationSection("disasters");
            if (sec != null) base += sec.getKeys(false).size();
        }
        return base;
    }

    private static void fillBorder(Inventory inv) {
        ItemStack glass = fillerGlass();
        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == (size / 9) - 1 || col == 0 || col == 8) {
                inv.setItem(i, glass);
            }
        }
    }

    private static ItemStack fillerGlass() {
        return makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", NamedTextColor.DARK_GRAY, List.of());
    }

    private static ItemStack makeItem(Material mat, String title, NamedTextColor color, List<Component> lore) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(title, color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            if (!lore.isEmpty()) {
                meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
