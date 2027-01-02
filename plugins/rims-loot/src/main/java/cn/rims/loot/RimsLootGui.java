package cn.rims.loot;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * /rloot catalog（特色武器图鉴）与 /rloot pool <池名>（战利品池权重与开关编辑器）GUI。
 */
public final class RimsLootGui implements Listener {
    private static final double[] WEIGHT_STEPS = {0.5, 1.0, 1.5, 2.0, 3.0, 5.0};
    private static final int PAGE_SIZE = 36;

    private static final class LootHolder implements InventoryHolder {
        enum Kind { CATALOG, POOL_LIST, POOL_EDITOR }
        final Kind kind;
        final String poolId;
        final int page;
        Inventory inv;

        LootHolder(Kind kind, String poolId, int page) {
            this.kind = kind;
            this.poolId = poolId;
            this.page = page;
        }

        @Override
        public Inventory getInventory() { return inv; }
    }

    private final RimsLootPlugin plugin;
    private final RimsArtifactRegistry registry;
    private final LootPoolManager pools;
    private final NamespacedKey slotIdKey;
    private final NamespacedKey dynamicBoxKey;

    public RimsLootGui(RimsLootPlugin plugin, RimsArtifactRegistry registry, LootPoolManager pools) {
        this.plugin = plugin;
        this.registry = registry;
        this.pools = pools;
        this.slotIdKey = new NamespacedKey(plugin, "loot_gui_id");
        this.dynamicBoxKey = new NamespacedKey(plugin, "loot_gui_box");
    }

    public void openCatalog(Player player, int page) {
        List<String> ids = registry.orderedIds();
        int totalPages = Math.max(1, (ids.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        LootHolder holder = new LootHolder(LootHolder.Kind.CATALOG, null, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "RIMS 特色武器与神器图鉴 (" + (safePage + 1) + "/" + totalPages + ")",
            NamedTextColor.DARK_PURPLE, TextDecoration.BOLD
        ));
        holder.inv = inv;

        for (int s = 36; s < 54; s++) inv.setItem(s, filler());

        int start = safePage * PAGE_SIZE;
        int end = Math.min(ids.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            String id = ids.get(i);
            ItemStack preview = registry.create(id);
            if (preview == null) continue;
            ItemMeta meta = preview.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                lore.add(Component.empty());
                lore.add(Component.text("ID：" + id + (registry.isCustom(id) ? " (自定义录入)" : " (内置神器)"), NamedTextColor.YELLOW));
                lore.add(Component.text("▸ 左键：领取 1 件到背包", NamedTextColor.GREEN));
                if (registry.isCustom(id)) {
                    lore.add(Component.text("▸ Shift+右键：从自定义库删除", NamedTextColor.RED));
                }
                meta.lore(lore);
                meta.getPersistentDataContainer().set(slotIdKey, PersistentDataType.STRING, id);
                preview.setItemMeta(meta);
            }
            inv.setItem(i - start, preview);
        }

        if (safePage > 0) inv.setItem(45, btn(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        inv.setItem(48, btn(Material.CHEST, "打开战利品池列表", NamedTextColor.GOLD, List.of(
            Component.text("查看并调节各战利品池的权重与开关", NamedTextColor.GRAY)
        )));
        inv.setItem(49, btn(Material.BARRIER, "关闭", NamedTextColor.RED, List.of()));
        if (safePage + 1 < totalPages) inv.setItem(53, btn(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));

        player.openInventory(inv);
    }

    public void openPoolList(Player player) {
        LootHolder holder = new LootHolder(LootHolder.Kind.POOL_LIST, null, 0);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "RIMS 战利品池 & PUBB 动态空投箱", NamedTextColor.GOLD, TextDecoration.BOLD
        ));
        holder.inv = inv;

        for (int i = 0; i < 54; i++) inv.setItem(i, filler());

        int slot = 10;
        for (String poolId : pools.poolIds()) {
            if (slot == 17 || slot == 18) slot = 19;
            if (slot >= 26) break;
            int cnt = pools.entries(poolId).size();
            ItemStack item = btn(Material.ENDER_CHEST, poolId, NamedTextColor.AQUA, List.of(
                Component.text("包含物品条目：" + cnt + " 项", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("▸ 左键：编辑该池权重与开关", NamedTextColor.GREEN),
                Component.text("▸ 右键：立即测试抽取 1 件物品", NamedTextColor.GOLD),
                Component.text("▸ Shift+左键：领取「未生成战利品」动态潜影盒", NamedTextColor.LIGHT_PURPLE)
            ));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(slotIdKey, PersistentDataType.STRING, poolId);
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }

        // 第四行：PUBB 四品质「未生成战利品」动态空投/物资箱专属快捷栏（挂载原版 1:1 战利品表）
        putDynamicBoxBtn(inv, 29, Material.LIGHT_BLUE_SHULKER_BOX, "PUBB 稀有物资箱 [1:1 原版]", NamedTextColor.AQUA, "pubb_rare", "14 抽 + 金属 + 2% 遗物（pubb:draw/rare）");
        putDynamicBoxBtn(inv, 30, Material.PURPLE_SHULKER_BOX, "PUBB 史诗物资箱 [1:1 原版]", NamedTextColor.LIGHT_PURPLE, "pubb_epic", "16 抽 + 金属 + 2% 遗物（pubb:draw/epic）");
        putDynamicBoxBtn(inv, 32, Material.ORANGE_SHULKER_BOX, "PUBB 传说物资箱 [1:1 原版]", NamedTextColor.GOLD, "pubb_legendary", "18 抽 + 金属 + 2% 遗物（pubb:draw/legendary）");
        putDynamicBoxBtn(inv, 33, Material.RED_SHULKER_BOX, "PUBB 空投补给箱 [1:1 原版]", NamedTextColor.RED, "pubb_carepackage", "1 神器/遗物 + 5 类传说补给 + 金属（pubb:draw/carepackage）");

        inv.setItem(49, btn(Material.ARROW, "返回武器图鉴", NamedTextColor.AQUA, List.of()));
        player.openInventory(inv);
    }

    private void putDynamicBoxBtn(Inventory inv, int slot, Material mat, String title, NamedTextColor color, String poolId, String desc) {
        ItemStack item = btn(mat, title, color, List.of(
            Component.text(desc, NamedTextColor.GRAY),
            Component.text("拿到的是未生成战利品的空潜影盒，放置瞬间随机生成", NamedTextColor.YELLOW),
            Component.empty(),
            Component.text("▸ 点击领取 1 个动态物资箱", NamedTextColor.GREEN)
        ));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(dynamicBoxKey, PersistentDataType.STRING, poolId);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    public void openPoolEditor(Player player, String poolId, int page) {
        List<LootPoolManager.PoolEntry> list = pools.entries(poolId);
        int totalPages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.clamp(page, 0, totalPages - 1);

        LootHolder holder = new LootHolder(LootHolder.Kind.POOL_EDITOR, poolId, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(
            "战利品池 · " + poolId + " (" + (safePage + 1) + "/" + totalPages + ")",
            NamedTextColor.DARK_GREEN, TextDecoration.BOLD
        ));
        holder.inv = inv;

        for (int s = 36; s < 54; s++) inv.setItem(s, filler());

        int start = safePage * PAGE_SIZE;
        int end = Math.min(list.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            LootPoolManager.PoolEntry e = list.get(i);
            ItemStack base = registry.create(e.itemId);
            Material icon = base != null ? base.getType() : Material.PAPER;
            ItemStack item = btn(icon, e.itemId, e.enabled ? NamedTextColor.GREEN : NamedTextColor.RED, List.of(
                Component.text("状态：" + (e.enabled ? "✔ 启用" : "✘ 禁用"), e.enabled ? NamedTextColor.GREEN : NamedTextColor.RED),
                Component.text("权重：" + e.weight + " ｜ 数量：" + e.minAmount + "~" + e.maxAmount, NamedTextColor.GOLD),
                Component.empty(),
                Component.text("▸ 左键：切换启用/禁用", NamedTextColor.YELLOW),
                Component.text("▸ 右键：循环切换权重 (0.5~5.0)", NamedTextColor.AQUA),
                Component.text("▸ Shift+右键：从此池移除", NamedTextColor.RED)
            ));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(slotIdKey, PersistentDataType.STRING, e.itemId);
                item.setItemMeta(meta);
            }
            inv.setItem(i - start, item);
        }

        if (safePage > 0) inv.setItem(45, btn(Material.ARROW, "上一页", NamedTextColor.YELLOW, List.of()));
        inv.setItem(47, btn(Material.NETHER_STAR, "测试抽取 1 件", NamedTextColor.GOLD, List.of(
            Component.text("按当前权重从此战利品池随机抽 1 件进背包", NamedTextColor.GRAY)
        )));
        inv.setItem(49, btn(Material.ARROW, "返回池列表", NamedTextColor.AQUA, List.of()));
        if (safePage + 1 < totalPages) inv.setItem(53, btn(Material.ARROW, "下一页", NamedTextColor.YELLOW, List.of()));

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof LootHolder holder)) return;

        event.setCancelled(true);
        if (event.getClickedInventory() != top) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        int slot = event.getRawSlot();
        ClickType click = event.getClick();
        String key = clicked.hasItemMeta()
            ? clicked.getItemMeta().getPersistentDataContainer().get(slotIdKey, PersistentDataType.STRING)
            : null;

        switch (holder.kind) {
            case CATALOG -> {
                if (slot == 45 && holder.page > 0) { openCatalog(player, holder.page - 1); return; }
                if (slot == 48) { openPoolList(player); return; }
                if (slot == 49) { player.closeInventory(); return; }
                if (slot == 53) { openCatalog(player, holder.page + 1); return; }
                if (key == null) return;
                if (click == ClickType.SHIFT_RIGHT && registry.isCustom(key)) {
                    registry.unregisterCustom(key);
                    player.sendMessage(Component.text("[RIMSLoot] 已删除自定义物品：" + key, NamedTextColor.YELLOW));
                    openCatalog(player, holder.page);
                } else {
                    ItemStack given = registry.create(key);
                    if (given != null) {
                        player.getInventory().addItem(given);
                        player.sendMessage(Component.text("[RIMSLoot] 已领取特色物品：" + key, NamedTextColor.GREEN));
                    }
                }
            }
            case POOL_LIST -> {
                if (slot == 49) { openCatalog(player, 0); return; }
                String boxPool = clicked.hasItemMeta()
                    ? clicked.getItemMeta().getPersistentDataContainer().get(dynamicBoxKey, PersistentDataType.STRING)
                    : null;
                if (boxPool != null) {
                    player.getInventory().addItem(registry.createDynamicLootBox(boxPool));
                    player.sendMessage(Component.text("[RIMSLoot] 已领取未生成战利品的动态箱：" + boxPool + "（放下后实时随机生成）", NamedTextColor.GREEN));
                    return;
                }
                if (key == null) return;
                if (click == ClickType.SHIFT_LEFT) {
                    player.getInventory().addItem(registry.createDynamicLootBox(key));
                    player.sendMessage(Component.text("[RIMSLoot] 已领取池 " + key + " 的动态战利品箱（每次放下随机生成）", NamedTextColor.LIGHT_PURPLE));
                } else if (click.isRightClick()) {
                    ItemStack rolled = pools.roll(key);
                    if (rolled != null) {
                        player.getInventory().addItem(rolled);
                        player.sendMessage(Component.text("[RIMSLoot] 从池 " + key + " 抽中：" + rolled.getType(), NamedTextColor.GOLD));
                    }
                } else {
                    openPoolEditor(player, key, 0);
                }
            }
            case POOL_EDITOR -> {
                if (slot == 45 && holder.page > 0) { openPoolEditor(player, holder.poolId, holder.page - 1); return; }
                if (slot == 47) {
                    ItemStack rolled = pools.roll(holder.poolId);
                    if (rolled != null) {
                        player.getInventory().addItem(rolled);
                        player.sendMessage(Component.text("[RIMSLoot] 测试抽中物品已放入背包！", NamedTextColor.GOLD));
                    }
                    return;
                }
                if (slot == 49) { openPoolList(player); return; }
                if (slot == 53) { openPoolEditor(player, holder.poolId, holder.page + 1); return; }
                if (key == null) return;

                if (click == ClickType.SHIFT_RIGHT) {
                    pools.removeEntry(holder.poolId, key);
                    openPoolEditor(player, holder.poolId, holder.page);
                    return;
                }
                for (LootPoolManager.PoolEntry e : pools.entries(holder.poolId)) {
                    if (e.itemId.equals(key)) {
                        if (click.isRightClick()) {
                            double next = WEIGHT_STEPS[0];
                            for (int i = 0; i < WEIGHT_STEPS.length; i++) {
                                if (Math.abs(e.weight - WEIGHT_STEPS[i]) < 0.05) {
                                    next = WEIGHT_STEPS[(i + 1) % WEIGHT_STEPS.length];
                                    break;
                                }
                            }
                            e.weight = next;
                        } else {
                            e.enabled = !e.enabled;
                        }
                        pools.save();
                        openPoolEditor(player, holder.poolId, holder.page);
                        return;
                    }
                }
            }
        }
    }

    private static ItemStack filler() {
        return btn(Material.GRAY_STAINED_GLASS_PANE, " ", NamedTextColor.DARK_GRAY, List.of());
    }

    private static ItemStack btn(Material mat, String title, NamedTextColor color, List<Component> lore) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(title, color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            if (!lore.isEmpty()) {
                meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
