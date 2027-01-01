package cn.rims.core;

import cn.rims.core.command.RimsCommands;
import cn.rims.core.dim.DimensionManager;
import cn.rims.core.game.GameRegistry;
import cn.rims.core.gamerule.GameRuleManager;
import cn.rims.core.lobby.LobbyBarService;
import cn.rims.core.music.MusicService;
import cn.rims.core.plan.PlanManager;
import cn.rims.core.player.PlayerCleanupService;
import cn.rims.core.signup.SignupManager;
import cn.rims.core.structure.StructureService;
import cn.rims.core.transfer.TransferService;
import cn.rims.core.ui.SidebarService;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class RimsCorePlugin extends JavaPlugin implements Listener {
    private static RimsCorePlugin instance;

    private GameRegistry gameRegistry;
    private DimensionManager dimensionManager;
    private MusicService musicService;
    private LobbyBarService lobbyBarService;
    private SignupManager signupManager;
    private PlanManager planManager;
    private GameRuleManager gameRuleManager;
    private SidebarService sidebarService;
    private TransferService transferService;
    private StructureService structureService;
    private PlayerCleanupService cleanupService;
    private BukkitTask planTickTask;

    public static RimsCorePlugin get() {
        if (instance == null) {
            throw new IllegalStateException("RIMSCore is not enabled yet.");
        }
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.gameRegistry = new GameRegistry();
        this.dimensionManager = new DimensionManager(this);
        this.musicService = new MusicService(this);
        this.lobbyBarService = new LobbyBarService(this);
        this.signupManager = new SignupManager(this);
        this.planManager = new PlanManager(this);
        this.gameRuleManager = new GameRuleManager();
        this.sidebarService = new SidebarService();
        this.transferService = new TransferService();
        this.structureService = new StructureService();
        this.cleanupService = new PlayerCleanupService(this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(RimsCommands.build(this), "R.I.M.S. Core commands")
        );

        Bukkit.getPluginManager().registerEvents(this, this);
        this.planTickTask = Bukkit.getScheduler().runTaskTimer(this, planManager::tick, 1L, 1L);

        musicService.stopAll();
        getLogger().info("RIMSCore v" + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (planTickTask != null) {
            planTickTask.cancel();
            planTickTask = null;
        }
        if (lobbyBarService != null) lobbyBarService.stop();
        if (musicService != null) musicService.stopAll();
        if (gameRuleManager != null) gameRuleManager.restoreAll();
        if (structureService != null) structureService.clearCache();
        instance = null;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        sidebarService.applyTo(event.getPlayer());
        lobbyBarService.applyTo(event.getPlayer());
        cleanupService.handlePlayerJoin(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lobbyBarService.removeFrom(event.getPlayer());
        signupManager.removePlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        if (cleanupService.consumePendingResetOnRespawn(event.getPlayer())) {
            event.setRespawnLocation(dimensionManager.lobbyLocation());
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (event.getPlayer().isOnline()) {
                    cleanupService.resetToCleanState(event.getPlayer(), GameMode.ADVENTURE, true);
                }
            }, 1L);
        }
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        gameRuleManager.clearWorld(event.getWorld().getUID());
        dimensionManager.forgetArenaWorld(event.getWorld().getName());
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return DimensionManager.createGenerator(id);
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(String worldName, String id) {
        return DimensionManager.createBiomeProvider();
    }

    public GameRegistry games() { return gameRegistry; }
    public DimensionManager dimensions() { return dimensionManager; }
    public MusicService music() { return musicService; }
    public LobbyBarService lobbyBar() { return lobbyBarService; }
    public SignupManager signup() { return signupManager; }
    public PlanManager plan() { return planManager; }
    public GameRuleManager gameRules() { return gameRuleManager; }
    public SidebarService sidebar() { return sidebarService; }
    public TransferService transfer() { return transferService; }
    public StructureService structures() { return structureService; }
    public PlayerCleanupService cleanup() { return cleanupService; }
}
