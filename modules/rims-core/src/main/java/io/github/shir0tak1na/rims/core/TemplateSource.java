package io.github.shir0tak1na.rims.core;

import java.util.Optional;

/**
 * Resolves a structure template id to a {@link LoadedTemplate}, the injectable seam of
 * {@code mapgen v0}.
 *
 * <p>{@link RimsMapgenService} uses the production implementation
 * ({@link StructurePlacer}), which asks {@code MinecraftServer#getStructureTemplateManager()} for
 * the template; a unit test hands in a fake and therefore exercises the whole state machine -
 * resolve, load, size, place, retry, skip - without a server, a level or a world.</p>
 *
 * <p>The two failure shapes are deliberate and different:</p>
 * <ul>
 *   <li>a thrown {@link RuntimeException} is the {@link SlotOutcome.Stage#RESOLVE} stage: the id
 *       could not be parsed or the manager itself failed;</li>
 *   <li>an empty {@link Optional} is the {@link SlotOutcome.Stage#LOAD} stage: the id is valid but
 *       no such template is registered, so there is nothing to place.</li>
 * </ul>
 */
interface TemplateSource {
    /**
     * Resolves and loads one template; the {@link SlotOutcome.Stage#RESOLVE} and
     * {@link SlotOutcome.Stage#LOAD} stages.
     *
     * @param templateId registry id to resolve, for example {@code rims:blue}
     * @return the loaded template, or empty when no template is registered under that id
     * @throws RuntimeException when the id cannot be resolved or the structure manager throws
     */
    Optional<LoadedTemplate> load(String templateId);
}
