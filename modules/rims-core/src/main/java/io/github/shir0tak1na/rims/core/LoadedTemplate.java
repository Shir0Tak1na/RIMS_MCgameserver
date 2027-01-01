package io.github.shir0tak1na.rims.core;

/**
 * One template that {@link TemplateSource#load(String)} resolved, reduced to the two operations
 * {@code mapgen v0} actually performs on it.
 *
 * <p>The interface is pure Java on purpose: {@link MapgenPass} must be able to run against a fake
 * in a unit test, and each method maps to exactly one {@link SlotOutcome.Stage}. The production
 * implementation wraps a Minecraft {@code StructureTemplate} plus the arena it is placed in.</p>
 */
interface LoadedTemplate {
    /**
     * Reads the template size; the {@link SlotOutcome.Stage#SIZE} stage.
     *
     * @return the template size, never {@code null}
     * @throws RuntimeException when the template data is broken; the pass records the failure and
     *         continues with the remaining slots
     */
    TemplateSize size();

    /**
     * Writes the template into the world at {@code x, y, z}; the {@link SlotOutcome.Stage#PLACE}
     * stage.
     *
     * @param x x of the template origin
     * @param y y of the template origin
     * @param z z of the template origin
     * @return whether the template actually wrote its blocks; {@code false} is a failed placement
     * @throws RuntimeException when the placement itself throws; the pass records the failure and
     *         continues with the remaining slots
     */
    boolean place(int x, int y, int z);
}
