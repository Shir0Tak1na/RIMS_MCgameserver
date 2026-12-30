package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.RimsApiModule;
import io.github.shir0tak1na.rims.api.RimsIdentity;
import io.github.shir0tak1na.rims.data.RimsDataModule;
import io.github.shir0tak1na.rims.persistence.RimsPersistenceModule;
import io.github.shir0tak1na.rims.services.RimsServicesModule;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
        RimsItemCommands.register(host);
        // Vanilla item components are bound by the time SERVER_STARTED fires; never compile during onInitialize.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> host.reload());
    }
}
