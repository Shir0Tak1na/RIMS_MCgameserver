package io.github.shir0tak1na.rims.spike.items;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** RFM-012 prototype factory and strict matcher. It does not implement gameplay behavior. */
public final class RimsItemSpikeService {
    private final RimsItemRegistry registry;

    public RimsItemSpikeService(RimsItemRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public ItemStack create(RimsItemId id) { return create(id, Map.of(), 1); }

    public ItemStack create(RimsItemId id, Map<String, String> attributes, int count) {
        RimsItemDefinition def = registry.find(Objects.requireNonNull(id, "id"))
                .orElseThrow(() -> new IllegalArgumentException("unknown RIMS item " + id));
        RimsItemData data = new RimsItemData(id, RimsItemData.CURRENT_SCHEMA, new TreeMap<>(attributes));
        for (String key : data.attributes().keySet()) {
            if (!def.allowedAttributes().contains(key)) throw new IllegalArgumentException("attribute not allowed for " + id + ": " + key);
        }
        if (count < 1 || count > def.maxStackSize()) throw new IllegalArgumentException("count outside item stack policy");
        Item carrier = BuiltInRegistries.ITEM.getValue(def.carrier());
        if (carrier == null) throw new IllegalStateException("carrier missing from registry: " + def.carrier());
        ItemStack stack = new ItemStack(carrier, count);
        if (def.maxStackSize() != carrier.getDefaultMaxStackSize()) {
            stack.set(DataComponents.MAX_STACK_SIZE, def.maxStackSize());
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> RimsItemIdentityCodec.write(tag, data));
        return stack;
    }

    public RimsItemIdentification identify(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return new RimsItemIdentification.NotRimsItem();
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.isEmpty()) return new RimsItemIdentification.NotRimsItem();
        RimsItemIdentityCodec.Decoded decoded = RimsItemIdentityCodec.decode(custom.copyTag());
        if (decoded instanceof RimsItemIdentityCodec.Decoded.Absent) return new RimsItemIdentification.NotRimsItem();
        if (decoded instanceof RimsItemIdentityCodec.Decoded.Bad bad) {
            return new RimsItemIdentification.Invalid(bad.claimedId(), bad.reason());
        }
        RimsItemIdentityCodec.Decoded.Ok ok = (RimsItemIdentityCodec.Decoded.Ok) decoded;
        RimsItemData data = ok.data();
        Optional<RimsItemId> claimed = Optional.of(data.id());
        RimsItemDefinition def = registry.find(data.id()).orElse(null);
        if (def == null) return new RimsItemIdentification.Invalid(claimed, InvalidReason.UNKNOWN_ITEM);
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(def.carrier())) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.CARRIER_MISMATCH);
        }
        for (String key : data.attributes().keySet()) {
            if (!def.allowedAttributes().contains(key)) {
                return new RimsItemIdentification.Invalid(claimed, InvalidReason.ATTRIBUTE_NOT_ALLOWED);
            }
        }
        if (stack.getMaxStackSize() != def.maxStackSize()) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.STACK_POLICY_MISMATCH);
        }
        if (stack.getCount() < 1 || stack.getCount() > def.maxStackSize()) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.COUNT_OUT_OF_RANGE);
        }
        return new RimsItemIdentification.Valid(new RimsItemView(def, data));
    }

    public boolean isValid(ItemStack stack, RimsItemId expectedId) {
        Objects.requireNonNull(expectedId, "expectedId");
        return identify(stack) instanceof RimsItemIdentification.Valid valid && valid.item().id().equals(expectedId);
    }
}
