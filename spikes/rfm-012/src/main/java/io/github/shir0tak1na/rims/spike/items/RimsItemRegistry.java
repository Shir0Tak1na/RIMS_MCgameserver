package io.github.shir0tak1na.rims.spike.items;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Frozen set of handwritten item definitions for this process. Reload is not implemented. */
public final class RimsItemRegistry {
    private final SortedMap<String, RimsItemDefinition> definitions;

    private RimsItemRegistry(SortedMap<String, RimsItemDefinition> definitions) {
        this.definitions = Collections.unmodifiableSortedMap(definitions);
    }

    public static RimsItemRegistry compile(Collection<RimsItemDefinition> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        TreeMap<String, RimsItemDefinition> sorted = new TreeMap<>();
        for (RimsItemDefinition def : drafts) {
            Objects.requireNonNull(def, "definition");
            String key = def.id().asString();
            if (sorted.putIfAbsent(key, def) != null) throw new IllegalArgumentException("duplicate item id " + key);
            Item carrier = BuiltInRegistries.ITEM.getValue(def.carrier());
            // The defaulted registry returns AIR for unknown keys.
            if (carrier == null || carrier == Items.AIR) throw new IllegalArgumentException("unknown vanilla carrier " + def.carrier());
            if (def.maxStackSize() > carrier.getDefaultMaxStackSize()) {
                throw new IllegalArgumentException("maxStackSize raises vanilla carrier limit for " + key);
            }
        }
        return new RimsItemRegistry(sorted);
    }

    public Optional<RimsItemDefinition> find(RimsItemId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(definitions.get(id.asString()));
    }

    public List<RimsItemDefinition> definitions() { return List.copyOf(definitions.values()); }
    public int size() { return definitions.size(); }
}
