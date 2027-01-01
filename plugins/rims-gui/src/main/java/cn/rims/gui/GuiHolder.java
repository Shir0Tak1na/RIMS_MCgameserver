package cn.rims.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class GuiHolder implements InventoryHolder {
    public enum ViewType {
        DASHBOARD,
        CONFIG_EDITOR,
        GAME_ACTIONS
    }

    private final ViewType viewType;
    private final String targetPlugin;
    private final int page;
    private Inventory inventory;

    public GuiHolder(ViewType viewType, String targetPlugin, int page) {
        this.viewType = viewType;
        this.targetPlugin = targetPlugin;
        this.page = page;
    }

    public ViewType viewType() { return viewType; }
    public String targetPlugin() { return targetPlugin; }
    public int page() { return page; }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
