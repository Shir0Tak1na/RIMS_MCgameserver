package cn.rims.gui;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import cn.rims.core.game.RimsGame;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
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
 * R.I.M.S. 综合 GUI 配置与控制面板核心管理器：
 * 1. 总控仪表盘（系统探针 / 音乐 / 撤离 / 全部 RIMS 插件卡片）
 * 2. 通用 YAML 可视化配置编辑器（支持 Boolean 开关、Int/Double 左右键 ±1/±10/±0.5/±5、枚举循环与聊天精确输入）
 * 3. 玩法快捷控制中心（一键开报、直开、停局、建图、空投、商店、道具发放）
 */
public final class RimsGuiManager implements Listener {
    private record PluginCard(String pluginName, String displayName, Material icon, GameId gameId, int slot) {}
    private record ChatEditRequest(String pluginName, String configPath, int returnPage) {}
    private record ActionButton(int slot, Material icon, String title, NamedTextColor color, String command, String desc) {}

    private static final List<PluginCard> CARDS = List.of(
        new PluginCard("RIMSCore", "核心框架 (RIMSCore)", Material.NETHER_STAR, null, 19),
        new PluginCard("RIMSTrace", "伤害追溯 (RIMSTrace)", Material.ANVIL, null, 20),
        new PluginCard("RIMSPubb", "PUBB 大逃杀", Material.ELYTRA, GameId.PUBB, 21),
        new PluginCard("RIMSSwon", "天弃之子 (SWON)", Material.TNT, GameId.SWON, 22),
        new PluginCard("RIMSBridge", "战桥 (Bridge)", Material.RED_WOOL, GameId.BRIDGE, 23),
        new PluginCard("RIMSColorParty", "色盲派对 (ColorParty)", Material.MAGENTA_CONCRETE, GameId.COLORPARTY, 24),
        new PluginCard("RIMSDuel", "1v1 单挑 (Duel)", Material.IRON_SWORD, GameId.DUEL, 25),
        new PluginCard("RIMSFbo", "击退小游戏 (FBO)", Material.STICK, GameId.FBO, 30),
        new PluginCard("RIMSPit", "天坑 (The Pit)", Material.GOLDEN_APPLE, null, 32)
    );

    private static final int CONFIG_PAGE_SIZE = 36;

    private final RimsGuiPlugin plugin;
    private final RimsCorePlugin core;
    private final NamespacedKey menuItemKey;
    private final NamespacedKey configPathKey;
    private final NamespacedKey actionCmdKey;
    private final Map<UUID, ChatEditRequest> chatEdits = new ConcurrentHashMap<>();

    public RimsGuiManager(RimsGuiPlugin plugin, RimsCorePlugin core) {
        this.plugin = plugin;
        this.core = core;
        this.menuItemKey = new NamespacedKey(plugin, "gui_opener");
        this.configPathKey = new NamespacedKey(plugin, "cfg_path");
        this.actionCmdKey = new NamespacedKey(plugin, "action_cmd");
    }

    public ItemStack createMenuOpenerItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("R.I.M.S. 综合配置终端", NamedTextColor.AQUA, TextDecoration.BOLD));
            meta.lore(List.of(
                Component.text("右键打开 R.I.M.S. 综合配置与控制面板", NamedTextColor.GRAY),
                Component.text("需要权限：rims.admin", NamedTextColor.DARK_GRAY)
            ));
            meta.getPersistentDataContainer().set(menuItemKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void openDashboard(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.DASHBOARD, null, 0);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text("R.I.M.S. 综合配置与控制中心", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        holder.bind(inv);

        fillBorder(inv);

        // 顶部系统状态与快捷操作
        inv.setItem(2, makeItem(Material.COMPASS, "系统探针与状态", NamedTextColor.GOLD, List.of(
            Component.text(core.plan().statusSummary(), NamedTextColor.AQUA),
            Component.text(core.music().statusSummary(), NamedTextColor.GRAY),
            Component.text("已注册场地世界：" + core.dimensions().managedArenas().size() + " 个", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 左键：在聊天栏输出 /rims probe all", NamedTextColor.GREEN)
        )));

        inv.setItem(4, makeItem(Material.JUKEBOX, "音乐控制台", NamedTextColor.LIGHT_PURPLE, List.of(
            Component.text(core.music().statusSummary(), NamedTextColor.WHITE),
            Component.empty(),
            Component.text("▸ 左键：播放随机大厅曲", NamedTextColor.GREEN),
            Component.text("▸ 右键：停止全服 RIMS 音乐", NamedTextColor.RED)
        )));

        inv.setItem(6, makeItem(Material.ENDER_PEARL, "全局紧急调度", NamedTextColor.RED, List.of(
            Component.text("用于快速取消卡住的开场计划或撤离全员", NamedTextColor.GRAY),
            Component.empty(),
            Component.text("▸ 左键：撤离所有场地玩家回大厅", NamedTextColor.YELLOW),
            Component.text("▸ 右键：取消当前开场计划", NamedTextColor.RED)
        )));

        // 中间各插件卡片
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
                int keyCount = countLeafKeys(target);
                lore.add(Component.text("可配置项：" + keyCount + " 项", NamedTextColor.YELLOW));
                lore.add(Component.empty());
                lore.add(Component.text("▸ 左键：打开可视化配置编辑器", NamedTextColor.GREEN));
                if (!actionsFor(card.pluginName()).isEmpty()) {
                    lore.add(Component.text("▸ 右键：打开快捷控制面板", NamedTextColor.AQUA));
                }
                lore.add(Component.text("▸ Shift+左键：重载该插件 config.yml", NamedTextColor.GOLD));
            }
            inv.setItem(card.slot(), makeItem(
                enabled ? card.icon() : Material.BARRIER,
                card.displayName(),
                enabled ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY,
                lore
            ));
        }

        // 底部工具栏
        inv.setItem(45, makeItem(Material.BOOK, "保存全部配置", NamedTextColor.GREEN, List.of(
            Component.text("将所有已加载 RIMS 插件配置写入磁盘", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.BARRIER, "关闭面板", NamedTextColor.RED, List.of()));
        inv.setItem(53, makeItem(Material.CLOCK, "刷新状态", NamedTextColor.AQUA, List.of(
            Component.text("重新拉取所有插件运行状态", NamedTextColor.GRAY)
        )));

        player.openInventory(inv);
    }

    public void openConfigEditor(Player player, String pluginName, int page) {
        Plugin raw = Bukkit.getPluginManager().getPlugin(pluginName);
        if (!(raw instanceof JavaPlugin target) || !target.isEnabled()) {
            player.sendMessage(Component.text("[RIMS-GUI] 插件 " + pluginName + " 未启用。", NamedTextColor.RED));
            return;
        }
        FileConfiguration cfg = target.getConfig();
        List<String> leafKeys = collectLeafKeys(cfg);
        int totalPages = Math.max(1, (leafKeys.size() + CONFIG_PAGE_SIZE - 1) / CONFIG_PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        GuiHolder holder = new GuiHolder(GuiHolder.ViewType.CONFIG_EDITOR, pluginName, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "配置编辑 · " + pluginName + " (" + (safePage + 1) + "/" + totalPages + ")",
            NamedTextColor.DARK_BLUE, TextDecoration.BOLD
        ));
        holder.bind(inv);

        // 底部导航条背景
        for (int s = 36; s < 54; s++) {
            inv.setItem(s, fillerGlass());
        }

        if (leafKeys.isEmpty()) {
            inv.setItem(13, makeItem(Material.PAPER, "该插件暂无可编辑配置项", NamedTextColor.GRAY, List.of(
                Component.text("该插件未使用 config.yml 或配置为空", NamedTextColor.DARK_GRAY)
            )));
        } else {
            int start = safePage * CONFIG_PAGE_SIZE;
            int end = Math.min(leafKeys.size(), start + CONFIG_PAGE_SIZE);
            for (int i = start; i < end; i++) {
                String path = leafKeys.get(i);
                Object val = cfg.get(path);
                inv.setItem(i - start, buildConfigItem(path, val));
            }
        }

        if (safePage > 0) {
            inv.setItem(45, makeItem(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        }
        inv.setItem(48, makeItem(Material.REDSTONE_TORCH, "重载 config.yml", NamedTextColor.GOLD, List.of(
            Component.text("从磁盘重新读取 " + pluginName + " 配置", NamedTextColor.GRAY)
        )));
        inv.setItem(49, makeItem(Material.ARROW, "返回总控台", NamedTextColor.AQUA, List.of()));
        inv.setItem(50, makeItem(Material.EMERALD, "立即保存到磁盘", NamedTextColor.GREEN, List.of(
            Component.text("所有修改已实时写入，点此可手动强制落盘", NamedTextColor.GRAY)
        )));
        if (safePage + 1 < totalPages) {
            inv.setItem(53, makeItem(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));
        }

        player.openInventory(inv);
    }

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
            ItemStack item = makeItem(btn.icon(), btn.title(), btn.color(), List.of(
                Component.text(btn.desc(), NamedTextColor.GRAY),
                Component.text("命令：/" + btn.command(), NamedTextColor.DARK_GRAY),
                Component.empty(),
                Component.text("▸ 点击立即执行", NamedTextColor.GREEN)
            ));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(actionCmdKey, PersistentDataType.STRING, btn.command());
                item.setItemMeta(meta);
            }
            inv.setItem(btn.slot(), item);
        }

        inv.setItem(27, makeItem(Material.COMPARATOR, "进入配置编辑器", NamedTextColor.GOLD, List.of(
            Component.text("编辑 " + pluginName + " 的 config.yml", NamedTextColor.GRAY)
        )));
        inv.setItem(31, makeItem(Material.ARROW, "返回总控台", NamedTextColor.AQUA, List.of()));

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) return;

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
            case CONFIG_EDITOR -> handleConfigClick(player, holder, slot, clicked, click);
            case GAME_ACTIONS -> handleActionsClick(player, holder, slot, clicked);
        }
    }

    private void handleDashboardClick(Player player, int slot, ClickType click) {
        if (slot == 2) {
            player.closeInventory();
            Bukkit.dispatchCommand(player, "rims probe all");
            return;
        }
        if (slot == 4) {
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
        if (slot == 6) {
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
        if (slot == 45) {
            int saved = 0;
            for (PluginCard card : CARDS) {
                Plugin p = Bukkit.getPluginManager().getPlugin(card.pluginName());
                if (p instanceof JavaPlugin jp && jp.isEnabled()) {
                    jp.saveConfig();
                    saved++;
                }
            }
            player.sendMessage(Component.text("[RIMS-GUI] 已保存 " + saved + " 个 RIMS 插件的配置。", NamedTextColor.GREEN));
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
                Plugin p = Bukkit.getPluginManager().getPlugin(card.pluginName());
                if (!(p instanceof JavaPlugin jp) || !jp.isEnabled()) {
                    player.sendMessage(Component.text("[RIMS-GUI] 插件 " + card.pluginName() + " 未安装或未启用。", NamedTextColor.RED));
                    return;
                }
                if (click == ClickType.SHIFT_LEFT) {
                    jp.reloadConfig();
                    if (jp == core) core.plan().reloadConfig();
                    player.sendMessage(Component.text("[RIMS-GUI] 已重载 " + card.pluginName() + " 的 config.yml。", NamedTextColor.GREEN));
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
        Plugin raw = Bukkit.getPluginManager().getPlugin(pluginName);
        if (!(raw instanceof JavaPlugin target) || !target.isEnabled()) {
            openDashboard(player);
            return;
        }

        if (slot == 45 && page > 0) {
            openConfigEditor(player, pluginName, page - 1);
            return;
        }
        if (slot == 48) {
            target.reloadConfig();
            if (target == core) core.plan().reloadConfig();
            player.sendMessage(Component.text("[RIMS-GUI] 已从磁盘重载 " + pluginName + " 配置。", NamedTextColor.GOLD));
            openConfigEditor(player, pluginName, page);
            return;
        }
        if (slot == 49) {
            openDashboard(player);
            return;
        }
        if (slot == 50) {
            target.saveConfig();
            player.sendMessage(Component.text("[RIMS-GUI] 已保存 " + pluginName + " 配置到磁盘。", NamedTextColor.GREEN));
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

        if (click == ClickType.MIDDLE || click == ClickType.DROP) {
            startChatInput(player, pluginName, path, page, val);
            return;
        }

        if (val instanceof Boolean b) {
            cfg.set(path, !b);
            target.saveConfig();
            if (target == core) core.plan().reloadConfig();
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
                target.saveConfig();
                if (target == core) core.plan().reloadConfig();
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
                double next = Math.round((d + delta) * 100.0) / 100.0;
                cfg.set(path, next);
                target.saveConfig();
                if (target == core) core.plan().reloadConfig();
                openConfigEditor(player, pluginName, page);
            }
        } else if (val instanceof String s) {
            List<String> presets = stringEnumPresets(path);
            if (presets != null && !click.isShiftClick()) {
                int idx = presets.indexOf(s.toUpperCase(Locale.ROOT));
                String next = presets.get((idx + 1) % presets.size());
                cfg.set(path, next);
                target.saveConfig();
                openConfigEditor(player, pluginName, page);
            } else {
                startChatInput(player, pluginName, path, page, val);
            }
        } else {
            startChatInput(player, pluginName, path, page, val);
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

    private void startChatInput(Player player, String pluginName, String path, int page, Object currentVal) {
        chatEdits.put(player.getUniqueId(), new ChatEditRequest(pluginName, path, page));
        player.closeInventory();
        player.sendMessage(Component.text("[RIMS-GUI] 请在聊天框输入 ", NamedTextColor.GOLD)
            .append(Component.text(pluginName + " -> " + path, NamedTextColor.AQUA))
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
                openConfigEditor(player, req.pluginName(), req.returnPage());
                return;
            }
            Plugin raw = Bukkit.getPluginManager().getPlugin(req.pluginName());
            if (!(raw instanceof JavaPlugin target) || !target.isEnabled()) return;
            FileConfiguration cfg = target.getConfig();
            Object old = cfg.get(req.configPath());
            try {
                if (old instanceof Integer) {
                    cfg.set(req.configPath(), Integer.parseInt(input));
                } else if (old instanceof Double) {
                    cfg.set(req.configPath(), Double.parseDouble(input));
                } else if (old instanceof Boolean) {
                    cfg.set(req.configPath(), Boolean.parseBoolean(input));
                } else if (old instanceof List<?>) {
                    List<String> rawParts = List.of(input.split(","));
                    List<Object> parsed = new ArrayList<>();
                    for (String part : rawParts) {
                        String trimmed = part.trim();
                        if (trimmed.isEmpty()) continue;
                        try { parsed.add(Integer.parseInt(trimmed)); }
                        catch (NumberFormatException e1) {
                            try { parsed.add(Double.parseDouble(trimmed)); }
                            catch (NumberFormatException e2) { parsed.add(trimmed); }
                        }
                    }
                    cfg.set(req.configPath(), parsed);
                } else {
                    cfg.set(req.configPath(), input);
                }
                target.saveConfig();
                if (target == core) core.plan().reloadConfig();
                player.sendMessage(Component.text("[RIMS-GUI] 已将 " + req.configPath() + " 更新为：" + input, NamedTextColor.GREEN));
            } catch (Exception ex) {
                player.sendMessage(Component.text("[RIMS-GUI] 输入格式无效：" + ex.getMessage(), NamedTextColor.RED));
            }
            openConfigEditor(player, req.pluginName(), req.returnPage());
        });
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(menuItemKey, PersistentDataType.BYTE)) return;
        event.setCancelled(true);
        Player p = event.getPlayer();
        if (!p.hasPermission("rims.admin")) {
            p.sendMessage(Component.text("[RIMS-GUI] 需要 rims.admin 权限才能打开综合配置面板。", NamedTextColor.RED));
            return;
        }
        openDashboard(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        chatEdits.remove(event.getPlayer().getUniqueId());
    }

    private ItemStack buildConfigItem(String path, Object val) {
        Material icon;
        NamedTextColor color;
        List<Component> lore = new ArrayList<>();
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
        } else if (val instanceof List<?>) {
            icon = Material.WRITABLE_BOOK;
            color = NamedTextColor.LIGHT_PURPLE;
            lore.add(Component.text("▸ 点击在聊天框输入逗号分隔列表", NamedTextColor.YELLOW));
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
        return null;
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
            default -> List.of();
        };
    }

    private static List<String> collectLeafKeys(FileConfiguration cfg) {
        List<String> keys = new ArrayList<>();
        for (String key : cfg.getKeys(true)) {
            if (!cfg.isConfigurationSection(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    private static int countLeafKeys(Plugin plugin) {
        if (!(plugin instanceof JavaPlugin jp)) return 0;
        return collectLeafKeys(jp.getConfig()).size();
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
