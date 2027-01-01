package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java model of the 41 player slots PUBB touches: 0..35 storage plus hotbar,
 * 36..39 armour and 40 offhand. The legacy datapack addresses the same slots as
 * inventory.0..35 / armor.* / weapon.offhand.
 */
public final class PubbPlayerInventory {
    public static final int STORAGE_SLOTS = PubbInventory.TOTAL_SLOTS;
    public static final int ARMORY_SLOTS = STORAGE_SLOTS + 4;
    public static final int OFFHAND_SLOT = ARMORY_SLOTS;
    public static final int TOTAL_SLOTS = ARMORY_SLOTS + 1;

    private final List<PubbInventory.Stack> slots;

    private PubbPlayerInventory(List<PubbInventory.Stack> slots) {
        this.slots = Collections.unmodifiableList(slots);
    }

    public static PubbPlayerInventory empty() {
        return new PubbPlayerInventory(new ArrayList<>(Collections.nCopies(TOTAL_SLOTS, null)));
    }

    public static PubbPlayerInventory of(List<PubbInventory.Stack> source) {
        Objects.requireNonNull(source, "source");
        if (source.size() != TOTAL_SLOTS) throw new IllegalArgumentException("expected 41 slots");
        return new PubbPlayerInventory(new ArrayList<>(source));
    }

    public PubbInventory.Stack slot(int index) {
        return slots.get(index);
    }

    public boolean isEmpty(int index) {
        return slots.get(index) == null;
    }

    public PubbPlayerInventory withSlot(int index, PubbInventory.Stack stack) {
        Objects.checkIndex(index, TOTAL_SLOTS);
        List<PubbInventory.Stack> next = new ArrayList<>(slots);
        next.set(index, stack);
        return new PubbPlayerInventory(next);
    }

    public PubbPlayerInventory clear(int index) {
        return withSlot(index, null);
    }
}