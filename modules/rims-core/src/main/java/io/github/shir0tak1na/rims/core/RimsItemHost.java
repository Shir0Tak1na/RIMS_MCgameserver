package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import io.github.shir0tak1na.rims.data.item.ItemPackLoader;
import io.github.shir0tak1na.rims.services.item.ItemDefinitionRejectedException;
import io.github.shir0tak1na.rims.services.item.RimsItemRegistry;
import io.github.shir0tak1na.rims.services.item.RimsItemService;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Server-thread owner of the authored item catalogue. Parsing, runtime validation and publication
 * are all-or-nothing: a broken edit or an impossible carrier never replaces the last good catalogue.
 */
public final class RimsItemHost {
    private static final Logger LOGGER = LoggerFactory.getLogger("rims");

    private final Path itemsDirectory;
    private volatile HolderLookup.Provider registries;
    private RimsItemService active;
    private long generation;

    public RimsItemHost(Path itemsDirectory) {
        this.itemsDirectory = Objects.requireNonNull(itemsDirectory, "itemsDirectory").toAbsolutePath().normalize();
    }

    public Path itemsDirectory() { return itemsDirectory; }

    /** Returns the last fully validated catalogue, or empty before the first successful publication. */
    public Optional<RimsItemService> current() { return Optional.ofNullable(active); }

    public long generation() { return generation; }

    /**
     * Binds the running server's dynamic registries so enchantment ids in handwritten files can be resolved.
     * Called from {@code SERVER_STARTED}; a host without registries rejects enchantment declarations.
     */
    public void attachRegistries(HolderLookup.Provider registries) {
        this.registries = Objects.requireNonNull(registries, "registries");
    }

    /** Must be called on the server thread. A failed attempt is observational only and keeps active intact. */
    public synchronized RimsItemReloadResult reload() {
        ItemPackLoader.LoadResult loaded = ItemPackLoader.load(itemsDirectory);
        List<String> diagnostics = new ArrayList<>();
        if (loaded.missingDirectory()) {
            diagnostics.add(itemsDirectory + " [ITEM_DIRECTORY_MISSING] Items directory does not exist; no catalogue was published");
        }
        for (AuthoringProblem problem : loaded.problems()) diagnostics.add(problem.format());
        RimsItemService candidate = null;
        if (diagnostics.isEmpty()) {
            try {
                RimsItemRegistry registry = RimsItemRegistry.compile(loaded.definitions(), registries);
                candidate = new RimsItemService(registry);
            } catch (ItemDefinitionRejectedException rejected) {
                diagnostics.add("<runtime> [" + rejected.code() + "] item " + rejected.itemId() + ": " + rejected.getMessage());
            }
        }
        if (candidate == null) {
            RimsItemReloadResult result = new RimsItemReloadResult(false, generation, activeCount(), loaded.filesRead(), diagnostics);
            LOGGER.warn("RIMS item catalogue reload rejected: activeGeneration={}, activeDefinitions={}, filesRead={}, issues={}",
                    result.activeGeneration(), result.activeDefinitions(), result.filesRead(), diagnostics);
            return result;
        }
        active = candidate;
        generation++;
        RimsItemReloadResult result = new RimsItemReloadResult(true, generation, activeCount(), loaded.filesRead(), diagnostics);
        LOGGER.info("RIMS item catalogue published: generation={}, definitions={}, filesRead={}, directory={}",
                generation, result.activeDefinitions(), loaded.filesRead(), itemsDirectory);
        return result;
    }

    private int activeCount() { return active == null ? 0 : active.registry().size(); }
}
