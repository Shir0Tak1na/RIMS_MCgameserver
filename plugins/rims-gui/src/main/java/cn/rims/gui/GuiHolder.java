package cn.rims.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class GuiHolder implements InventoryHolder {
    public enum ViewType {
        DASHBOARD,
        GAME_MENU,
        LAYOUT_SELECT,
        LAYOUT_EDITOR,
        CONFIG_EDITOR,
        GAME_ACTIONS,
        LIST_EDITOR,
        SWON_DISASTERS,
        KIT_EDITOR,
        SERVER_OPS
    }

    private final ViewType viewType;
    private final String targetPlugin;
    private final String extraPath;
    private final int page;
    private Inventory inventory;

    public GuiHolder(ViewType viewType, String targetPlugin, int page) {
        this(viewType, targetPlugin, null, page);
    }

    public GuiHolder(ViewType viewType, String targetPlugin, String extraPath, int page) {
        this.viewType = viewType;
        this.targetPlugin = targetPlugin;
        this.extraPath = extraPath;
        this.page = page;
    }

    public ViewType viewType() { return viewType; }
    public String targetPlugin() { return targetPlugin; }
    public String extraPath() { return extraPath; }
    public int page() { return page; }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
