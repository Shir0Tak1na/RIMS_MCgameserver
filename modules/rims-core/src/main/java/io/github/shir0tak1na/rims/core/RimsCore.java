package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.RimsApiModule;
import io.github.shir0tak1na.rims.api.RimsIdentity;
import io.github.shir0tak1na.rims.data.RimsDataModule;
import io.github.shir0tak1na.rims.persistence.RimsPersistenceModule;
import io.github.shir0tak1na.rims.services.RimsServicesModule;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sole Fabric composition entry point for RIMS. M0 only proves bootstrap. */
public final class RimsCore implements ModInitializer {
    public static final String MOD_ID = RimsIdentity.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Lists packaged module markers without starting any game or service logic. */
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
    }
}
