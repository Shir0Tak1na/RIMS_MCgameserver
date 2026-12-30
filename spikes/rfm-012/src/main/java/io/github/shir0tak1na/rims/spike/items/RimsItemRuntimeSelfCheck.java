package io.github.shir0tak1na.rims.spike.items;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Deterministic in-server verification, run when Minecraft has bound real vanilla prototypes. */
final class RimsItemRuntimeSelfCheck {
    private RimsItemRuntimeSelfCheck() {}

    static String run(RimsItemSpikeService service) {
        ItemStack launcher = service.create(RimsItemSpikeMod.LAUNCHER, Map.of("charge", "3", "cooldown", "20"), 1);
        check(service.identify(launcher) instanceof RimsItemIdentification.Valid, "launcher invalid");
        check(launcher.getMaxStackSize() == 1 && new ItemStack(Items.PAPER).getMaxStackSize() == 64, "stack policy isolation");
        ItemStack second = service.create(RimsItemSpikeMod.LAUNCHER);
        check(service.isValid(second, RimsItemSpikeMod.LAUNCHER) && second != launcher, "multiple legal type copies");
        ItemStack coin = service.create(RimsItemSpikeMod.COIN, Map.of("value", "7"), 12);
        ItemStack split = coin.split(5);
        check(coin.getCount() == 7 && split.getCount() == 5, "split counts");
        check(service.isValid(coin, RimsItemSpikeMod.COIN) && service.isValid(split, RimsItemSpikeMod.COIN), "split identities");
        check(service.isValid(split.copy(), RimsItemSpikeMod.COIN), "copy identity");
        check(service.identify(new ItemStack(Items.PAPER)) instanceof RimsItemIdentification.NotRimsItem, "ordinary paper");
        check(service.identify(new ItemStack(Items.GOLD_NUGGET, 3)) instanceof RimsItemIdentification.NotRimsItem, "ordinary gold");
        ItemStack forged = launcher.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, forged, tag -> {
            var payload = tag.getCompoundOrEmpty(RimsItemIdentityCodec.ROOT_KEY).copy();
            payload.putString("id", "rims:ghost");
            tag.put(RimsItemIdentityCodec.ROOT_KEY, payload);
        });
        check(new RimsItemIdentification.Invalid(java.util.Optional.of(new RimsItemId("rims", "ghost")), InvalidReason.UNKNOWN_ITEM).equals(service.identify(forged)), "unknown forged id");
        ItemStack wrongCarrier = new ItemStack(Items.STICK);
        wrongCarrier.set(DataComponents.CUSTOM_DATA, launcher.get(DataComponents.CUSTOM_DATA));
        check(new RimsItemIdentification.Invalid(java.util.Optional.of(RimsItemSpikeMod.LAUNCHER), InvalidReason.CARRIER_MISMATCH).equals(service.identify(wrongCarrier)), "carrier mismatch");
        ItemStack ticket = service.create(RimsItemSpikeMod.TICKET, Map.of("tier", "gold"), 16);
        check(ticket.getMaxStackSize() == 16 && service.isValid(ticket, RimsItemSpikeMod.TICKET), "lowered stack policy");
        check(service.identify(ticket.copyWithCount(17)) instanceof RimsItemIdentification.Invalid bad && bad.reason() == InvalidReason.COUNT_OUT_OF_RANGE, "over-limit count");
        return "PASS checks=12 carrier=vanilla-custom-data schema=1 launcherMax=1 coinCount=7+5 ticketMax=16";
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new IllegalStateException("RFM012 runtime self-check failed: " + label);
    }
}
