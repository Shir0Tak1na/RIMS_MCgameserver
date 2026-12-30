package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Frozen, process-local set of resolved handwritten definitions. Compile on the server thread after
 * vanilla registries and data components are bound. No global vanilla registry is modified.
 */
public final class RimsItemRegistry {
    private final SortedMap<String, CompiledItem> compiled;
    private final List<RimsItemDefinition> definitions;

    private RimsItemRegistry(SortedMap<String, CompiledItem> compiled) {
        this.compiled = Collections.unmodifiableSortedMap(compiled);
        this.definitions = compiled.values().stream().map(CompiledItem::definition).toList();
    }

    /** Package-private resolved carrier data used only by the factory and matcher. */
    record CompiledItem(RimsItemDefinition definition, Identifier carrierId, Item carrier, int effectiveMaxStackSize) {}

    public static RimsItemRegistry compile(Collection<RimsItemDefinition> drafts) {
        Objects.requireNonNull(drafts, "drafts");
        TreeMap<String, CompiledItem> sorted = new TreeMap<>();
        for (RimsItemDefinition def : drafts) {
            Objects.requireNonNull(def, "definition");
            String key = def.id().asString();
            if (sorted.containsKey(key)) {
                throw new ItemDefinitionRejectedException(def.id(), "DUPLICATE_ITEM_ID", "duplicate item id " + key);
            }
            if (!RimsItemDefinition.BEHAVIOR_NONE.equals(def.behavior())) {
                throw new ItemDefinitionRejectedException(def.id(), "UNSUPPORTED_BEHAVIOR",
                        "behavior \"" + def.behavior() + "\" for " + key + " is not implemented; supported behavior is \"none\"");
            }
            Identifier carrierId = Identifier.parse(def.carrier());
            Item carrier = BuiltInRegistries.ITEM.getValue(carrierId);
            if (carrier == null || carrier == Items.AIR) {
                throw new ItemDefinitionRejectedException(def.id(), "UNKNOWN_CARRIER",
                        "carrier " + def.carrier() + " for " + key + " is not a registered vanilla item");
            }
            int vanillaDefault = carrier.getDefaultMaxStackSize();
            int effectiveMax = vanillaDefault;
            if (def.maxStackSize().isPresent()) {
                effectiveMax = def.maxStackSize().getAsInt();
                if (effectiveMax > vanillaDefault) {
                    throw new ItemDefinitionRejectedException(def.id(), "MAX_STACK_EXCEEDS_CARRIER",
                            "maxStackSize " + effectiveMax + " for " + key + " raises the vanilla limit " + vanillaDefault
                                    + " of " + def.carrier());
                }
            }
            sorted.put(key, new CompiledItem(def, carrierId, carrier, effectiveMax));
        }
        return new RimsItemRegistry(sorted);
    }

    Optional<CompiledItem> lookup(RimsItemId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(compiled.get(id.asString()));
    }

    public Optional<RimsItemDefinition> find(RimsItemId id) {
        return lookup(id).map(CompiledItem::definition);
    }

    /** Effective policy in 1..99: explicit maxStackSize, or the real vanilla carrier default when omitted. */
    public OptionalInt maxStackSize(RimsItemId id) {
        Optional<CompiledItem> item = lookup(id);
        return item.isEmpty() ? OptionalInt.empty() : OptionalInt.of(item.get().effectiveMaxStackSize());
    }

    public List<RimsItemDefinition> definitions() { return definitions; }
    public int size() { return compiled.size(); }
}
