package cn.rims.loot;

import cn.rims.core.RimsCorePlugin;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

/**
 * R.I.M.S. 独立战利品与特色武器库插件（RIMSLoot）：
 * 供 rims-duel (诸葛连弩/筑墙砖)、rims-pubb (四档神器池)、rims-swon 与管理员统一调用。
 */
public final class RimsLootPlugin extends JavaPlugin {
    private static RimsLootPlugin instance;

    private RimsArtifactRegistry registry;
    private RimsExtendedMechanics extended;
    private LootPoolManager pools;
    private RimsArtifactListener listener;
    private RimsLootGui gui;
    private BukkitTask extendedTickTask;

    public static RimsLootPlugin get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.registry = new RimsArtifactRegistry(this);
        this.extended = new RimsExtendedMechanics(this);
        registerExtendedIntoCatalog();
        this.pools = new LootPoolManager(this, registry);
        this.listener = new RimsArtifactListener(this, registry);
        this.gui = new RimsLootGui(this, registry, pools);

        Bukkit.getPluginManager().registerEvents(listener, this);
        Bukkit.getPluginManager().registerEvents(extended, this);
        Bukkit.getPluginManager().registerEvents(gui, this);
        this.extended.registerRecipes();
        this.extendedTickTask = Bukkit.getScheduler().runTaskTimer(this, extended::tick, 1L, 1L);

        RimsCorePlugin core = RimsCorePlugin.get();
        core.reloads().register("RIMSLoot", () -> {
            reloadConfig();
            registry.loadCustomItems();
            pools.load();
        });

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("rloot")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player p) {
                            gui.openCatalog(p, 0);
                        }
                        return Command.SINGLE_SUCCESS;
                    })
                    .then(Commands.literal("catalog")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                gui.openCatalog(p, 0);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("list")
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text(
                                "[RIMSLoot] 已注册特色物品 (" + registry.orderedIds().size() + "): " + String.join(", ", registry.orderedIds()),
                                NamedTextColor.AQUA
                            ));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("give")
                        .then(Commands.argument("id", StringArgumentType.word())
                            .suggests((ctx, builder) -> {
                                String rem = builder.getRemainingLowerCase();
                                for (String id : registry.orderedIds()) {
                                    if (id.startsWith(rem)) builder.suggest(id);
                                }
                                return builder.buildFuture();
                            })
                            .executes(ctx -> {
                                giveItem(ctx.getSource().getSender(), StringArgumentType.getString(ctx, "id"), 1);
                                return Command.SINGLE_SUCCESS;
                            })
                            .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                .executes(ctx -> {
                                    giveItem(ctx.getSource().getSender(),
                                        StringArgumentType.getString(ctx, "id"),
                                        IntegerArgumentType.getInteger(ctx, "amount"));
                                    return Command.SINGLE_SUCCESS;
                                }))))
                    .then(Commands.literal("register")
                        .then(Commands.argument("id", StringArgumentType.word())
                            .executes(ctx -> {
                                if (!(ctx.getSource().getSender() instanceof Player p)) return Command.SINGLE_SUCCESS;
                                ItemStack hand = p.getInventory().getItemInMainHand();
                                if (hand.getType() == Material.AIR) {
                                    p.sendMessage(Component.text("[RIMSLoot] 请先主手持握要录入的装备或武器！", NamedTextColor.RED));
                                    return Command.SINGLE_SUCCESS;
                                }
                                String id = StringArgumentType.getString(ctx, "id");
                                registry.registerCustom(id, hand);
                                p.sendMessage(Component.text("[RIMSLoot] 已将手持物品录入武器库：" + id + "（可在 /rloot catalog 查看）", NamedTextColor.GREEN));
                                return Command.SINGLE_SUCCESS;
                            })))
                    .then(Commands.literal("pool")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                gui.openPoolList(p);
                            }
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.literal("add")
                            .then(Commands.argument("poolId", StringArgumentType.word())
                                .then(Commands.argument("itemId", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String pId = StringArgumentType.getString(ctx, "poolId");
                                        String iId = StringArgumentType.getString(ctx, "itemId");
                                        pools.addOrUpdateEntry(pId, iId, 1.0, 1, 1);
                                        ctx.getSource().getSender().sendMessage(Component.text("[RIMSLoot] 已将 " + iId + " 加入战利品池 " + pId + " (权重 1.0)。", NamedTextColor.GREEN));
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(Commands.argument("weight", DoubleArgumentType.doubleArg(0.1, 100.0))
                                        .executes(ctx -> {
                                            String pId = StringArgumentType.getString(ctx, "poolId");
                                            String iId = StringArgumentType.getString(ctx, "itemId");
                                            double w = DoubleArgumentType.getDouble(ctx, "weight");
                                            pools.addOrUpdateEntry(pId, iId, w, 1, 1);
                                            ctx.getSource().getSender().sendMessage(Component.text("[RIMSLoot] 已将 " + iId + " 加入战利品池 " + pId + " (权重 " + w + ")。", NamedTextColor.GREEN));
                                            return Command.SINGLE_SUCCESS;
                                        })))))
                        .then(Commands.argument("poolId", StringArgumentType.word())
                            .executes(ctx -> {
                                if (ctx.getSource().getSender() instanceof Player p) {
                                    gui.openPoolEditor(p, StringArgumentType.getString(ctx, "poolId"), 0);
                                }
                                return Command.SINGLE_SUCCESS;
                            })))
                    .then(Commands.literal("box")
                        .then(Commands.argument("poolId", StringArgumentType.word())
                            .suggests((ctx, builder) -> {
                                String rem = builder.getRemainingLowerCase();
                                for (String pid : pools.poolIds()) {
                                    if (pid.startsWith(rem)) builder.suggest(pid);
                                }
                                return builder.buildFuture();
                            })
                            .executes(ctx -> {
                                if (ctx.getSource().getSender() instanceof Player p) {
                                    String pid = StringArgumentType.getString(ctx, "poolId");
                                    p.getInventory().addItem(registry.createDynamicLootBox(pid));
                                    p.sendMessage(Component.text("[RIMSLoot] 已发放动态战利品箱：" + pid + "（放置后随机生成）", NamedTextColor.GREEN));
                                }
                                return Command.SINGLE_SUCCESS;
                            })))
                    .then(Commands.literal("reload")
                        .executes(ctx -> {
                            reloadConfig();
                            registry.loadCustomItems();
                            pools.load();
                            ctx.getSource().getSender().sendMessage(Component.text("[RIMSLoot] 已热重载武器库与战利品池。", NamedTextColor.GREEN));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. Specialty Weapons & Loot Pools",
                List.of("rimsloot", "loot")
            )
        );

        getLogger().info("RIMSLoot v" + getPluginMeta().getVersion() + " enabled (" + registry.orderedIds().size() + " artifacts, " + pools.poolIds().size() + " pools).");
    }

    private void giveItem(org.bukkit.command.CommandSender sender, String id, int amount) {
        if (!(sender instanceof Player p)) return;
        ItemStack stack = registry.create(id);
        if (stack == null) {
            p.sendMessage(Component.text("[RIMSLoot] 未知物品 ID：" + id, NamedTextColor.RED));
            return;
        }
        stack.setAmount(Math.min(amount, stack.getMaxStackSize()));
        p.getInventory().addItem(stack);
        p.sendMessage(Component.text("[RIMSLoot] 已发放 " + id + " ×" + stack.getAmount(), NamedTextColor.GREEN));
    }

    private void registerExtendedIntoCatalog() {
        for (RimsExtendedMechanics.TrapType t : RimsExtendedMechanics.TrapType.values()) {
            registry.registerExtraBuiltIn("trap_" + t.name().toLowerCase(), () -> extended.createTrap(t));
        }
        for (String k : new String[]{"cobblestone", "water", "lava", "milk", "snow", "ladder", "web", "wind"}) {
            registry.registerExtraBuiltIn("infinite_" + k, () -> extended.createInfiniteUtility(k));
        }
        registry.registerExtraBuiltIn("tracking_pointer", extended::createTracker);
        registry.registerExtraBuiltIn("rocket_panzer", () -> extended.createRocket(RimsExtendedMechanics.RocketType.PANZER));
        registry.registerExtraBuiltIn("rocket_cluster", () -> extended.createRocket(RimsExtendedMechanics.RocketType.CLUSTER));
        for (RimsExtendedMechanics.InterfereType it : RimsExtendedMechanics.InterfereType.values()) {
            registry.registerExtraBuiltIn("interfere_" + it.name().toLowerCase(), () -> extended.createInterfere(it));
        }
    }

    @Override
    public void onDisable() {
        if (extendedTickTask != null) {
            extendedTickTask.cancel();
            extendedTickTask = null;
        }
        if (extended != null) {
            extended.clearAllTraps();
        }
        RimsCorePlugin.get().reloads().unregister("RIMSLoot");
        instance = null;
    }

    public RimsArtifactRegistry registry() { return registry; }
    public RimsExtendedMechanics extended() { return extended; }
    public LootPoolManager pools() { return pools; }
    public RimsLootGui gui() { return gui; }

    public ItemStack createItem(String id) {
        return registry.create(id);
    }

    public ItemStack rollPool(String poolId) {
        return pools.roll(poolId);
    }
}
