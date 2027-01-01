package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Outcome of one {@code mapgen v0} pass: what was placed, where, and what failed.
 *
 * <p>{@link RimsMapgenService#build(net.minecraft.server.level.ServerLevel)} returns one and
 * remembers it for {@code /pubbgame status} and for the idempotency check of the next call, so an
 * operator sees the same counters in chat that the log recorded.</p>
 *
 * <p>A missing template or a refused placement is a per-slot failure, never an exception: the
 * remaining slots are still attempted and the report says which ids did not end up in the world.
 *</p>
 *
 * <p>Immutable: the placements are copied and a report is never updated after the pass ended.</p>
 *
 * @param tick server tick the pass ran at, {@code 0} when no server was attached
 * @param placements one entry per requested slot, in placement order
 */
record BuildReport(long tick, List<Placement> placements) {
    /**
     * One attempted template: its size as read from the template and the origin it was placed at.
     *
     * @param templateId registry id, e.g. {@code rims:blue}
     * @param sizeX template width in blocks, {@code 0} when the template could not be read
     * @param sizeY template height in blocks, {@code 0} when the template could not be read
     * @param sizeZ template depth in blocks, {@code 0} when the template could not be read
     * @param x x of the origin the template was placed at
     * @param y y of the origin the template was placed at
     * @param z z of the origin the template was placed at
     * @param failure why this slot did not land in the world, {@code null} when it did
     */
    record Placement(String templateId, int sizeX, int sizeY, int sizeZ, int x, int y, int z,
            String failure) {
        Placement {
            if (templateId == null || templateId.isBlank()) {
                throw new IllegalArgumentException("templateId must not be blank");
            }
            if (sizeX < 0 || sizeY < 0 || sizeZ < 0) {
                throw new IllegalArgumentException("a template size must not be negative, got "
                        + sizeX + "x" + sizeY + "x" + sizeZ);
            }
        }

        /** Whether the template actually landed in the world. */
        boolean placed() {
            return failure == null;
        }

        /**
         * Volume of the template in blocks, {@code sizeX * sizeY * sizeZ}; {@code 0} for a failed slot.
         *
         * <p>The legacy structures carry air as well as coloured concrete, so this is the volume the
         * template covers, not the number of non-air blocks it contains.</p>
         */
        int volume() {
            return sizeX * sizeY * sizeZ;
        }

        /** {@code rims:blue size=5x3x5 at -16, 64, -16}, or the same with the failure appended. */
        String describe() {
            String placed = templateId + " size=" + sizeX + "x" + sizeY + "x" + sizeZ
                    + " at " + x + ", " + y + ", " + z;
            return failure == null ? placed : placed + " (" + failure + ")";
        }
    }

    BuildReport {
        if (tick < 0L) {
            throw new IllegalArgumentException("tick must not be negative, got " + tick);
        }
        if (placements == null) {
            throw new IllegalArgumentException("placements must not be null");
        }
        placements = List.copyOf(placements);
    }

    /** How many slots were requested, i.e. the denominator of {@code placed=<n>/<requested>}. */
    int requested() {
        return placements.size();
    }

    /** How many slots actually landed in the world. */
    int placedCount() {
        int placed = 0;
        for (Placement placement : placements) {
            if (placement.placed()) {
                placed++;
            }
        }
        return placed;
    }

    /** How many slots failed, either because the template was missing or because placement failed. */
    int failedCount() {
        return requested() - placedCount();
    }

    /** Summed volume of the placed templates, {@code 0} when none landed. */
    int blocksTotal() {
        int blocks = 0;
        for (Placement placement : placements) {
            if (placement.placed()) {
                blocks += placement.volume();
            }
        }
        return blocks;
    }

    /** Whether every requested slot landed, i.e. {@code /pubbgame build} fully succeeded. */
    boolean allPlaced() {
        return failedCount() == 0;
    }

    /** Registry ids of the slots that did not land, in placement order; empty when all placed. */
    List<String> failedTemplateIds() {
        List<String> ids = new ArrayList<>();
        for (Placement placement : placements) {
            if (!placement.placed()) {
                ids.add(placement.templateId());
            }
        }
        return List.copyOf(ids);
    }
}
