package io.github.shir0tak1na.rims.core;

import java.util.List;

/** Immutable outcome of one item-catalogue reload attempt. */
public record RimsItemReloadResult(boolean accepted, long activeGeneration, int activeDefinitions,
                                 int filesRead, List<String> diagnostics) {
    public RimsItemReloadResult {
        diagnostics = List.copyOf(diagnostics);
    }
}
