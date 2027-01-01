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
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Frozen, process-local set of resolved handwritten definitions. Compile on the server thread after
 * vanilla registries and data components are bound. No global vanilla registry is modified.
 *
 * <p>Since authoring v1.1 {@code enchantments} are resolved here, against the dynamic enchantment registry,
 * so an unknown id fails the whole publication with {@code UNSUPPORTED_ENCHANTMENT} instead of silently
 * producing a stack without the requested component.
 */
public final class RimsItemRegistry {
    private final SortedMap<String, CompiledItem> compiled;
    private final List<RimsItemDefinition> definitions;

    private RimsItemRegistry(SortedMap<String, CompiledItem> compiled) {
        this.compiled = Collections.unmodifiableSortedMap(compiled);
        this.definitions = compiled.values().stream().map(CompiledItem::definition).toList();
    }

    /** Package-private resolved carrier data used only by the factory and matcher. */
    record CompiledItem(
            RimsItemDefinition definition,
            Identifier carrierId,
            Item carrier,
            int effectiveMaxStackSize,
            Map<Holder<Enchantment>, Integer> enchantments) {}

    /** Compiles without a dynamic registry lookup; definitions that declare enchantments are rejected. */
    public static RimsItemRegistry compile(Collection<RimsItemDefinition> drafts) {
        return compile(drafts, null);
    }

    /**
     * @param registries dynamic registries of the running server ({@code RegistryAccess}); required only when
     *        a definition declares {@code enchantments}. {@code null} means "no dynamic registries available".
     */
    public static RimsItemRegistry compile(Collection<RimsItemDefinition> drafts, HolderLookup.Provider registries) {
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
            if (def.maxDamage() != null) {
                Integer carrierMaxDamage = carrier.components().get(DataComponents.MAX_DAMAGE);
                if (carrierMaxDamage == null) {
                    throw new ItemDefinitionRejectedException(def.id(), "MAX_DAMAGE_NOT_DAMAGEABLE",
                            "maxDamage " + def.maxDamage() + " for " + key + " requires a damageable carrier but "
                                    + def.carrier() + " has no MAX_DAMAGE component");
                }
                if (def.maxDamage() > carrierMaxDamage) {
                    throw new ItemDefinitionRejectedException(def.id(), "MAX_DAMAGE_EXCEEDS_CARRIER",
                            "maxDamage " + def.maxDamage() + " for " + key + " exceeds the carrier default "
                                    + carrierMaxDamage + " of " + def.carrier());
                }
            }
            Map<Holder<Enchantment>, Integer> enchantments = resolveEnchantments(def, registries);
            sorted.put(key, new CompiledItem(def, carrierId, carrier, effectiveMax, enchantments));
        }
        return new RimsItemRegistry(sorted);
    }

    private static Map<Holder<Enchantment>, Integer> resolveEnchantments(RimsItemDefinition def,
            HolderLookup.Provider registries) {
        if (def.enchantments().isEmpty()) return Map.of();
        if (registries == null) {
            throw new ItemDefinitionRejectedException(def.id(), "UNSUPPORTED_ENCHANTMENT",
                    "item " + def.id().asString() + " declares enchantments but no enchantment registry is bound");
        }
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        Map<Holder<Enchantment>, Integer> resolved = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : def.enchantments().entrySet()) {
            Identifier enchantmentId = Identifier.parse(entry.getKey());
            Holder.Reference<Enchantment> holder = lookup
                    .get(ResourceKey.create(Registries.ENCHANTMENT, enchantmentId))
                    .orElseThrow(() -> new ItemDefinitionRejectedException(def.id(), "UNSUPPORTED_ENCHANTMENT",
                            "unknown enchantment " + entry.getKey() + " for item " + def.id().asString()));
            resolved.put(holder, entry.getValue());
        }
        return Collections.unmodifiableMap(resolved);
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
