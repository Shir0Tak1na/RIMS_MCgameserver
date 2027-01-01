package io.github.shir0tak1na.rims.core;

/**
 * Outcome of one arena clean-up: how many non-player entities were discarded, how many platform
 * blocks were rewritten, and the server tick the clean-up ran at.
 *
 * <p>{@link RimsArenaService#resetArena(net.minecraft.server.MinecraftServer)} returns one and
 * remembers it for {@code /pubbgame status}, so the operator sees the most recent clean-up of this
 * server run in chat instead of having to find the log line. Both counters are zero when the arena
 * was already clean, which is the normal case, not an error.</p>
 *
 * <p>Immutable: a report is a value and is never updated after the reset finished.</p>
 *
 * @param entitiesRemoved non-player entities {@code discard()}ed by this reset
 * @param blocksRestored platform cells that were not {@code smooth_stone} and were rewritten
 * @param tick server tick the reset ran at, {@code 0} when no server was attached
 */
record ResetReport(int entitiesRemoved, int blocksRestored, long tick) {
    ResetReport {
        if (entitiesRemoved < 0) {
            throw new IllegalArgumentException(
                    "entitiesRemoved must not be negative, got " + entitiesRemoved);
        }
        if (blocksRestored < 0) {
            throw new IllegalArgumentException(
                    "blocksRestored must not be negative, got " + blocksRestored);
        }
        if (tick < 0L) {
            throw new IllegalArgumentException("tick must not be negative, got " + tick);
        }
    }

    /** Whether this reset found nothing to do: the arena was already clean. */
    boolean nothingChanged() {
        return entitiesRemoved == 0 && blocksRestored == 0;
    }
}
