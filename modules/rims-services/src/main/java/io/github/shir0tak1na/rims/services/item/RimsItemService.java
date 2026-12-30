package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/** Production item facade: a process-frozen registry plus identity-aware creation and matching. */
public final class RimsItemService {
    private final RimsItemRegistry registry;
    private final RimsItemFactory factory;
    private final RimsItemMatcher matcher;

    public RimsItemService(RimsItemRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.factory = new RimsItemFactory(registry);
        this.matcher = new RimsItemMatcher(registry);
    }

    public RimsItemRegistry registry() { return registry; }
    public ItemStack create(RimsItemId id) { return factory.create(id); }
    public ItemStack create(RimsItemId id, int count) { return factory.create(id, count); }
    public ItemStack create(RimsItemId id, Map<String, String> overrides, int count) { return factory.create(id, overrides, count); }
    public RimsItemIdentification identify(ItemStack stack) { return matcher.identify(stack); }
    public boolean isValid(ItemStack stack, RimsItemId expectedId) { return matcher.isValid(stack, expectedId); }
}
