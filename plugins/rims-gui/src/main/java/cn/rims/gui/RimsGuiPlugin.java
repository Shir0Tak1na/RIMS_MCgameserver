package cn.rims.gui;

import cn.rims.core.RimsCorePlugin;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class RimsGuiPlugin extends JavaPlugin {
    private RimsGuiManager guiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.guiManager = new RimsGuiManager(this, core);
        core.reloads().register("RIMSGui", this::reloadConfig);
        Bukkit.getPluginManager().registerEvents(guiManager, this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("rgui")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player p) {
                            guiManager.openDashboard(p);
                        } else {
                            ctx.getSource().getSender().sendMessage(Component.text("[RIMS-GUI] 请在游戏内以玩家身份打开 GUI 面板。", NamedTextColor.YELLOW));
                        }
                        return Command.SINGLE_SUCCESS;
                    })
                    .then(Commands.literal("item")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                p.getInventory().addItem(guiManager.createMenuOpenerItem());
                                p.sendMessage(Component.text("[RIMS-GUI] 已发放 R.I.M.S. 综合配置终端（附魔命令方块，右键打开）。", NamedTextColor.GREEN));
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("clock")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                p.getInventory().addItem(guiManager.createGameMenuClock());
                                p.sendMessage(Component.text("[RIMS-GUI] 已发放 R.I.M.S. 游戏菜单钟表（右键打开）。", NamedTextColor.GREEN));
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("ops")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                guiManager.openServerOps(p);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. Comprehensive GUI Configuration & Control Panel",
                List.of("rimsgui", "rims-gui")
            )
        );

        getLogger().info("RIMSGui v" + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        RimsCorePlugin.get().reloads().unregister("RIMSGui");
    }
}
