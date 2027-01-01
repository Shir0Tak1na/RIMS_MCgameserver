package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.RimsItemData;
import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Creates a fresh vanilla ItemStack carrying RIMS type identity and presentation components.
 * It never changes vanilla defaults, global registries, recipes, tags or loot.
 */
public final class RimsItemFactory {
    private final RimsItemRegistry registry;

    public RimsItemFactory(RimsItemRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    /** Uses the item's handwritten default attributes and count 1. */
    public ItemStack create(RimsItemId id) {
        return create(id, Map.of(), 1);
    }

    /** Uses the handwritten default attributes. */
    public ItemStack create(RimsItemId id, int count) {
        return create(id, Map.of(), count);
    }

    /**
     * @param overrides per-stack attribute overrides for keys in allowedAttributes; omitted allowed keys use defaults
     * @param count 1..effective max stack size for this item
     */
    public ItemStack create(RimsItemId id, Map<String, String> overrides, int count) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(overrides, "overrides");
        RimsItemRegistry.CompiledItem resolved = registry.lookup(id)
                .orElseThrow(() -> new IllegalArgumentException("unknown RIMS item " + id.asString()));
        RimsItemDefinition def = resolved.definition();
        TreeMap<String, String> merged = new TreeMap<>(def.defaultAttributes());
        merged.putAll(overrides);
        RimsItemData data = new RimsItemData(id, RimsItemData.CURRENT_SCHEMA, merged);
        for (String key : data.attributes().keySet()) {
            if (!def.allowedAttributes().contains(key)) {
                throw new IllegalArgumentException("attribute not allowed for " + id.asString() + ": " + key);
            }
        }
        int effectiveMax = resolved.effectiveMaxStackSize();
        if (count < 1 || count > effectiveMax) {
            throw new IllegalArgumentException("count " + count + " outside 1.." + effectiveMax + " for " + id.asString());
        }
        ItemStack stack = new ItemStack(resolved.carrier(), count);
        int carrierDefault = resolved.carrier().getDefaultMaxStackSize();
        if (effectiveMax != carrierDefault) stack.set(DataComponents.MAX_STACK_SIZE, effectiveMax);
        if (!def.lore().isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(def.lore().stream().<Component>map(Component::literal).toList()));
        }
        if (def.itemModel().isPresent()) {
            RimsItemId model = RimsItemId.parse(def.itemModel().get()).orElseThrow();
            stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(model.namespace(), model.path()));
        }
        if (!resolved.enchantments().isEmpty()) {
            ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            resolved.enchantments().forEach(enchantments::set);
            stack.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
        }
        if (def.unbreakable()) stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        if (def.maxDamage() != null) stack.set(DataComponents.MAX_DAMAGE, def.maxDamage());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(def.displayName()));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> RimsItemIdentityCodec.write(tag, data));
        return stack;
    }
}
