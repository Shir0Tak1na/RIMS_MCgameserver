package cn.rims.pubb;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;

/**
 * RIMSPubb：纯原版 PUBB 大逃杀玩法引擎（建图 / 跳伞 / 双边界毒圈 / 空投 / 原生 503 战利品表 / 6 排尸体箱 / 原地旁观结算）。
 * 所有非原版物品与机制（陷阱/无限方块/异色食物/干扰武器/火箭筒/神器）均由 RIMSLoot 统一提供与扩展。
 */
public final class PubbPlugin extends JavaPlugin {
    private PubbGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        installNativeLootDatapack();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new PubbGame(this, core);
        core.games().register(game);
        core.reloads().register("RIMSPubb", () -> {
            reloadConfig();
            game.reloadZoneParams();
        });
        core.placeholders().register("pubb_state", p -> game.stateLabel());
        core.placeholders().register("pubb_stage", p -> String.valueOf(game.zoneStage()));
        core.placeholders().register("pubb_alive", p -> String.valueOf(game.aliveCount()));
        core.placeholders().register("pubb_timer", p -> game.remainingSeconds() + "s");
        core.placeholders().register("pubb_center", game::formatZoneCenterFor);
        core.placeholders().register("pubb_airdrop", game::formatAirDropFor);
        Bukkit.getPluginManager().registerEvents(game, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var giveRocket = Commands.literal("rocket");
            for (String k : new String[]{"panzer", "cluster", "cobweb", "emt", "impact", "purifier", "shockwave", "warp"}) {
                giveRocket.then(Commands.literal(k).executes(ctx -> {
                    giveFromLoot(ctx.getSource().getSender(), PubbLootBridge.createRocket(k));
                    return Command.SINGLE_SUCCESS;
                }));
            }
            var giveTrap = Commands.literal("trap");
            for (String k : new String[]{"mine", "pitfall", "dread", "reveal"}) {
                giveTrap.then(Commands.literal(k).executes(ctx -> {
                    giveFromLoot(ctx.getSource().getSender(), PubbLootBridge.createTrap(k));
                    return Command.SINGLE_SUCCESS;
                }));
            }
            var giveInterfere = Commands.literal("interfere");
            for (String k : new String[]{"qilin", "disarm", "pollution", "corruption", "erosion", "shuffler"}) {
                giveInterfere.then(Commands.literal(k).executes(ctx -> {
                    giveFromLoot(ctx.getSource().getSender(), PubbLootBridge.createInterfere(k));
                    return Command.SINGLE_SUCCESS;
                }));
            }
            var giveInfinite = Commands.literal("infinite");
            for (String k : new String[]{"cobblestone", "water", "lava", "milk", "snow", "ladder", "web", "wind", "boat", "random"}) {
                giveInfinite.then(Commands.literal(k).executes(ctx -> {
                    giveFromLoot(ctx.getSource().getSender(), PubbLootBridge.createInfinite(k));
                    return Command.SINGLE_SUCCESS;
                }));
            }

            event.registrar().register(
                Commands.literal("pubb")
                    .then(Commands.literal("start")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startSignup();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("run")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startDirectRun();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.PUBB);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.PUBB);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("stop")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.stopGame(false);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text("[PUBB] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("give")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(giveRocket)
                        .then(giveTrap)
                        .then(giveInterfere)
                        .then(giveInfinite)
                        .then(Commands.literal("tracker").executes(ctx -> {
                            giveFromLoot(ctx.getSource().getSender(), PubbLootBridge.createTracker());
                            return Command.SINGLE_SUCCESS;
                        })))
                    .then(Commands.literal("debug")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(Commands.literal("mapgen").executes(ctx -> {
                            game.debugBuildMap();
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("airdrop").executes(ctx -> {
                            game.debugDropAirDrop();
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("nextphase").executes(ctx -> {
                            game.debugNextPhase();
                            return Command.SINGLE_SUCCESS;
                        })))
                    .build(),
                "R.I.M.S. PUBB Battle Royale commands"
            );
        });

        getLogger().info("RIMSPubb v" + getPluginMeta().getVersion() + " enabled (pure BR engine + native 503 loot tables; extended items via RIMSLoot=" + PubbLootBridge.isAvailable() + ").");
    }

    private static void giveFromLoot(org.bukkit.command.CommandSender sender, ItemStack stack) {
        if (!(sender instanceof Player p)) return;
        if (stack == null) {
            p.sendMessage(Component.text("[PUBB] 请安装并启用 RIMSLoot 插件以使用扩展特色物品。", NamedTextColor.RED));
            return;
        }
        p.getInventory().addItem(stack);
    }

    private void installNativeLootDatapack() {
        File datapacksDir = resolvePrimaryDatapacksDir();
        File target = new File(datapacksDir, "rims_pubb_loot.zip");
        try (InputStream in = getResource("datapacks/rims_pubb_loot.zip")) {
            if (in == null) {
                getLogger().warning("未在 jar 内找到 datapacks/rims_pubb_loot.zip，将回退到纯原版 Java 战利品引擎。");
                return;
            }
            byte[] bytes = in.readAllBytes();
            boolean needWrite = !target.exists() || !java.util.Arrays.equals(Files.readAllBytes(target.toPath()), bytes);
            if (needWrite) {
                datapacksDir.mkdirs();
                Files.write(target.toPath(), bytes);
                getLogger().info("已释放原版 1:1 PUBB 战利品数据包至: " + target.getAbsolutePath());
            }
            boolean hasRare = Bukkit.getLootTable(new NamespacedKey("pubb", "draw/rare")) != null;
            boolean hasCp = Bukkit.getLootTable(new NamespacedKey("pubb", "draw/carepackage")) != null;
            if (!hasRare || !hasCp) {
                getLogger().info("检测到原版 pubb:draw/* 战利品表尚未载入，正在启用 file/rims_pubb_loot.zip 并重载数据包...");
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "datapack enable \"file/rims_pubb_loot.zip\"");
                if (Bukkit.getLootTable(new NamespacedKey("pubb", "draw/rare")) == null
                    || Bukkit.getLootTable(new NamespacedKey("pubb", "draw/carepackage")) == null) {
                    Bukkit.reloadData();
                }
            }
            boolean loaded = Bukkit.getLootTable(new NamespacedKey("pubb", "draw/rare")) != null
                && Bukkit.getLootTable(new NamespacedKey("pubb", "draw/carepackage")) != null;
            getLogger().info("PUBB 原生 1:1 战利品表引擎状态: " + (loaded ? "已就绪 (pubb:draw/* 含 carepackage)" : "未就绪，回退纯原版引擎"));
        } catch (Throwable t) {
            getLogger().warning("释放原版 PUBB 战利品数据包失败: " + t.getMessage());
        }
    }

    /**
     * Paper 26.4+ 中 getWorldFolder() 指向 world/dimensions/minecraft/overworld，
     * 但服务端实际扫描数据包的目录位于根世界目录 world/datapacks/。
     */
    private static File resolvePrimaryDatapacksDir() {
        File worldRoot = new File(Bukkit.getWorldContainer(), "world");
        if (worldRoot.isDirectory()) {
            return new File(worldRoot, "datapacks");
        }
        if (!Bukkit.getWorlds().isEmpty()) {
            File wf = Bukkit.getWorlds().getFirst().getWorldFolder();
            File cur = wf;
            while (cur != null && cur.getParentFile() != null) {
                if ("dimensions".equalsIgnoreCase(cur.getName())) {
                    return new File(cur.getParentFile(), "datapacks");
                }
                cur = cur.getParentFile();
            }
            return new File(wf, "datapacks");
        }
        return new File(Bukkit.getWorldContainer(), "world/datapacks");
    }

    @Override
    public void onDisable() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (game != null) {
            game.stopGame(true);
            RimsCorePlugin core = RimsCorePlugin.get();
            core.games().unregister(GameId.PUBB);
            core.reloads().unregister("RIMSPubb");
        }
    }
}
