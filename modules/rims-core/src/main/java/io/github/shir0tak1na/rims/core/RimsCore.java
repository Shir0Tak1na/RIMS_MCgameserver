package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.RimsApiModule;
import io.github.shir0tak1na.rims.api.RimsIdentity;
import io.github.shir0tak1na.rims.data.RimsDataModule;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.Tool;
import io.github.shir0tak1na.rims.games.pubb.runtime.PubbInterferenceAdapter;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader;
import io.github.shir0tak1na.rims.services.item.RimsItemService;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.Optional;
import io.github.shir0tak1na.rims.persistence.RimsPersistenceModule;
import io.github.shir0tak1na.rims.services.RimsServicesModule;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sole Fabric composition entry point for RIMS. */
public final class RimsCore implements ModInitializer {
    public static final String MOD_ID = RimsIdentity.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Lists packaged module markers. */
    public static List<String> moduleIds() {
        return List.of(
                RimsApiModule.moduleId(),
                RimsServicesModule.moduleId(),
                RimsPersistenceModule.moduleId(),
                RimsDataModule.moduleId()
        );
    }

    @Override
    public void onInitialize() {
        LOGGER.info("RIMS core initialized: modId={}, namespace={}, modules={}",
                MOD_ID, RimsIdentity.NAMESPACE, moduleIds());
        Path itemsDirectory = FabricLoader.getInstance().getConfigDir().resolve("rims").resolve("items");
        RimsItemHost host = new RimsItemHost(itemsDirectory);
        try {
            if (StarterItemPack.ensureInstalled(itemsDirectory)) {
                LOGGER.info("RIMS starter handwritten item files installed at {}; edit them freely or add more .json files", itemsDirectory);
            }
        } catch (IOException | IllegalStateException starterFailed) {
            LOGGER.error("RIMS starter item files could not be installed at {}: {}", itemsDirectory, starterFailed.getMessage());
        }
        Path lootDirectory = FabricLoader.getInstance().getConfigDir().resolve("rims").resolve("loot");
        LootCatalogHost lootHost = new LootCatalogHost(() -> loadLootReport(lootDirectory));
        try {
            if (LootStarterPack.ensureInstalled(lootDirectory)) {
                LOGGER.info("RIMS starter loot pool files installed at {}; edit them freely or add more .json files", lootDirectory);
            }
        } catch (IOException | IllegalStateException starterFailed) {
            LOGGER.error("RIMS starter loot files could not be installed at {}: {}", lootDirectory, starterFailed.getMessage());
        }
        RimsItemCommands.register(host);
        RimsLootCommands.register(lootHost);
        // The legacy #minecraft:tick datapack chain is owned by the mod-side scheduler now: the
        // chain ids stay identical, one ServerTickEvents.END_SERVER_TICK advances them all.
        RimsTickHost tickHost = RimsTickHost.withLegacyChains();
        ServerTickEvents.END_SERVER_TICK.register(server -> tickHost.advance());
        RimsTickCommands.register(tickHost);
        RimsFlowCommands.register(tickHost);
        RimsMatchCommands.register(tickHost);
        // Death -> elimination: the legacy pubb:game/check.mcfunction rims_death branch, event driven.
        RimsEliminationService.install(tickHost);
        RimsHudCommands.register(tickHost);
        LOGGER.info("[RIMS] tick scheduler mounted {} legacy chain(s) at interval 1, phase 0; {} at interval {}",
                RimsTickHost.CHAIN_IDS.size() - 1, RimsTickHost.HUD_CHAIN_ID, RimsTickHost.HUD_INTERVAL_TICKS);
        LOGGER.info("[RIMS] match flow state machine mounted on {}: state={} code={}",
                RimsTickHost.MATCH_FLOW_CHAIN_ID, tickHost.matchFlow().state(),
                tickHost.matchFlow().state().code());
        LOGGER.info("[RIMS] /pubbgame mounted (join|leave|start|go|build|rebuild|stop|eliminate|status); roster and mapgen v0 are command-driven only");
        LOGGER.info("[RIMS] death -> elimination mounted on ServerLivingEntityEvents.AFTER_DEATH,"
                + " respawn re-enforcement on ServerPlayerEvents.AFTER_RESPAWN");
        PubbInterferenceAdapter.install(stack -> resolvePubbTool(host, stack));
        // Vanilla item components are bound by the time SERVER_STARTED fires; never compile during onInitialize.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Enchantments are a data-driven registry, so it only exists once the server is running.
            host.attachRegistries(server.registryAccess());
            host.reload();
            LootCatalogHost.ReloadResult loot = lootHost.reload();
            if (loot.accepted()) {
                LOGGER.info("[RIMS] loot catalogue published: generation={} pools={} hash={}",
                        loot.activeGeneration(), loot.activePools(), loot.contentHash());
            } else {
                LOGGER.warn("RIMS loot catalogue reload rejected: generation={}, pools={}, issues={}",
                        loot.activeGeneration(), loot.activePools(), loot.diagnostics());
            }
            // The bar belongs to one server run, so it is created here and refreshed by pubb:hud/tick.
            RimsHudHost hud = new RimsHudHost(tickHost.matchFlow(), tickHost.matchOffice().roster(),
                    () -> server.getPlayerList().getPlayers());
            tickHost.mountHud(hud);
            LOGGER.info("[RIMS] pubb HUD mounted on {}: interval={} phase={} title={}",
                    RimsTickHost.HUD_CHAIN_ID, RimsTickHost.HUD_INTERVAL_TICKS,
                    RimsTickHost.HUD_PHASE_OFFSET, hud.title());
            // Arena hygiene: one clean report per server run, and the spawn platform before players arrive.
            RimsArenaService.forgetLastReset();
            RimsArenaService.ensurePlatform(server);
            // Mapgen v0 is command driven: a new server run reports mapgen=idle until /pubbgame build.
            RimsMapgenService.forgetLastBuild();
        });
        // Drop every viewer before the world goes away, so a reloaded server never inherits the bar.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            RimsHudHost stopped = tickHost.unmountHud();
            if (stopped != null) {
                stopped.shutdown();
                LOGGER.info("[RIMS] pubb HUD removed from all players and unmounted");
            }
        });
    }

    /* The service layer is Minecraft-free, so the host receives formatted authoring diagnostics from this adapter. */
    private static LootCatalogHost.LoadReport loadLootReport(Path lootDirectory) {
        LootPackLoader.LoadResult loaded = LootPackLoader.load(lootDirectory);
        List<String> diagnostics = new ArrayList<>();
        for (AuthoringProblem problem : loaded.problems()) diagnostics.add(problem.format());
        return new LootCatalogHost.LoadReport(loaded.pools(), loaded.counts(), loaded.modifiers(), diagnostics,
                loaded.filesRead());
    }

    private static Optional<Tool> resolvePubbTool(RimsItemHost host, ItemStack stack) {
        Optional<RimsItemService> service = host.current();
        if (service.isEmpty()) return Optional.empty();
        RimsItemIdentification identification = service.get().identify(stack);
        if (!(identification instanceof RimsItemIdentification.Valid valid)) return Optional.empty();
        return PubbInterferenceRules.fromItemId(valid.item().id().asString());
    }
}