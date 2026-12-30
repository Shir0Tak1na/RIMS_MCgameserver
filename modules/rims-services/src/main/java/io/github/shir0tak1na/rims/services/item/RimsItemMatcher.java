package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.InvalidReason;
import io.github.shir0tak1na.rims.api.item.RimsItemData;
import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import io.github.shir0tak1na.rims.api.item.RimsItemView;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Strict three-state matcher: ordinary vanilla, valid RIMS identity, or rejected RIMS-shaped data. */
public final class RimsItemMatcher {
    private final RimsItemRegistry registry;

    public RimsItemMatcher(RimsItemRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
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
        RimsItemData data = ((RimsItemIdentityCodec.Decoded.Ok) decoded).data();
        Optional<RimsItemId> claimed = Optional.of(data.id());
        RimsItemRegistry.CompiledItem resolved = registry.lookup(data.id()).orElse(null);
        if (resolved == null) return new RimsItemIdentification.Invalid(claimed, InvalidReason.UNKNOWN_ITEM);
        RimsItemDefinition def = resolved.definition();
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(resolved.carrierId())) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.CARRIER_MISMATCH);
        }
        for (String key : data.attributes().keySet()) {
            if (!def.allowedAttributes().contains(key)) {
                return new RimsItemIdentification.Invalid(claimed, InvalidReason.ATTRIBUTE_NOT_ALLOWED);
            }
        }
        if (stack.getMaxStackSize() != resolved.effectiveMaxStackSize()) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.STACK_POLICY_MISMATCH);
        }
        if (stack.getCount() < 1 || stack.getCount() > resolved.effectiveMaxStackSize()) {
            return new RimsItemIdentification.Invalid(claimed, InvalidReason.COUNT_OUT_OF_RANGE);
        }
        return new RimsItemIdentification.Valid(new RimsItemView(def, data));
    }

    public boolean isValid(ItemStack stack, RimsItemId expectedId) {
        Objects.requireNonNull(expectedId, "expectedId");
        return identify(stack) instanceof RimsItemIdentification.Valid valid && valid.item().id().equals(expectedId);
    }
}
