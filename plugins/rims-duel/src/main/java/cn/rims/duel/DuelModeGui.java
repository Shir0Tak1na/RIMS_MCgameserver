package cn.rims.duel;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

/**
 * 1v1 Duel 模式选择箱子菜单（27 格）：
 * 玩家通过 /duel mode、/duel start、大厅钟表或 Duel NPC 打开，点击模式即可发起报名并自动加入。
 */
public final class DuelModeGui implements Listener {
    private static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static final Map<Integer, DuelMode> SLOT_MAP = Map.of(
        11, DuelMode.CLASSIC,
        12, DuelMode.SUMO,
        13, DuelMode.BUILDUHC,
        14, DuelMode.ARCHER,
        15, DuelMode.CROSSBOW
    );

    private final DuelPlugin plugin;
    private final RimsCorePlugin core;
    private final DuelGame game;

    public DuelModeGui(DuelPlugin plugin, RimsCorePlugin core, DuelGame game) {
        this.plugin = plugin;
        this.core = core;
        this.game = game;
    }

    public void open(Player player) {
        Holder holder = new Holder();
        Inventory inv = Bukkit.createInventory(holder, 27, Component.text("1v1 单挑 · 选择模式", NamedTextColor.GOLD, TextDecoration.BOLD));
        holder.inventory = inv;

        ItemStack pane = makeFiller();
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, pane);
        }

        putModeButton(inv, 11, DuelMode.CLASSIC, Material.IRON_SWORD, NamedTextColor.WHITE,
            "铁套、铁剑、铁斧、盾牌与牛排", "经典均衡近战对决（竞技场池）");
        putModeButton(inv, 12, DuelMode.SUMO, Material.SLIME_BALL, NamedTextColor.GREEN,
            "空手互推，击落虚空即胜", "高节奏推人赛（Sumo 专用台）");
        putModeButton(inv, 13, DuelMode.BUILDUHC, Material.LAVA_BUCKET, NamedTextColor.AQUA,
            "钻套、剑弓、工具、方块、水岩浆与金苹果", "禁用自然回血的建战对决（竞技场池）");
        putModeButton(inv, 14, DuelMode.ARCHER, Material.BOW, NamedTextColor.GOLD,
            "铁套、力量 I 无限弓与牛排", "纯远程弓箭精准对决（竞技场池）");
        putModeButton(inv, 15, DuelMode.CROSSBOW, Material.CROSSBOW, NamedTextColor.LIGHT_PURPLE,
            "诸葛连弩（32发）、筑墙砖、珍珠与金苹果", "1/3/5/7 分钟定时升装补给（竞技场池）");

        // 底部中间观战按钮（对局中可一键观战）
        ItemStack specBtn = new ItemStack(Material.ENDER_EYE);
        ItemMeta sm = specBtn.getItemMeta();
        if (sm != null) {
            sm.displayName(Component.text("观战当前对局", NamedTextColor.AQUA, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            sm.lore(List.of(
                Component.text("当前状态：" + game.probeSummary(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("左键：进入/退出观战模式", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            ));
            specBtn.setItemMeta(sm);
        }
        inv.setItem(22, specBtn);

        player.openInventory(inv);
    }

    private void putModeButton(Inventory inv, int slot, DuelMode mode, Material mat, NamedTextColor color, String line1, String line2) {
        boolean enabled = plugin.getConfig().getBoolean("modes." + mode.key() + ".enabled", true);
        ItemStack item = new ItemStack(enabled ? mat : Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(mode.label(), enabled ? color : NamedTextColor.DARK_GRAY, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.lore(List.of(
                Component.text(line1, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text(line2, NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                enabled
                    ? Component.text("▶ 点击发起该模式报名并自动加入", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
                    : Component.text("✖ 该模式已在配置中禁用", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false)
            ));
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    private static ItemStack makeFiller() {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            pane.setItemMeta(meta);
        }
        return pane;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getRawSlot();
        if (slot == 22) {
            player.closeInventory();
            game.joinSpectate(player);
            return;
        }

        DuelMode mode = SLOT_MAP.get(slot);
        if (mode == null) return;
        if (!plugin.getConfig().getBoolean("modes." + mode.key() + ".enabled", true)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            player.sendMessage(Component.text("[Duel] 模式 " + mode.label() + " 当前已在配置中禁用。", NamedTextColor.RED));
            return;
        }

        player.closeInventory();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);

        if (core.plan().isActiveFor(GameId.DUEL)) {
            core.signup().join(player, GameId.DUEL);
            return;
        }
        if (game.isRunning()) {
            player.sendMessage(Component.text("[Duel] 当前已有 1v1 正在进行，可使用 /duel spec 观战。", NamedTextColor.YELLOW));
            return;
        }
        core.plan().setNextInitiator(GameId.DUEL, player.getName());
        core.signup().join(player, GameId.DUEL);
        if (!game.startSignup(mode)) {
            core.signup().leaveGame(player, GameId.DUEL);
        }
    }
}
