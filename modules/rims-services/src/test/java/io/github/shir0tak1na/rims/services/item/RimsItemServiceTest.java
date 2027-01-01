package io.github.shir0tak1na.rims.services.item;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.Lifecycle;
import io.github.shir0tak1na.rims.api.item.InvalidReason;
import io.github.shir0tak1na.rims.api.item.RimsItemData;
import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import io.github.shir0tak1na.rims.api.item.RimsItemView;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Pure dedicated-JVM integration tests for the production authoring output -> vanilla stack -> identity path. */
class RimsItemServiceTest {
    static final RimsItemId LAUNCHER = new RimsItemId("rims", "pubb/emt_launcher");
    static final RimsItemId COIN = new RimsItemId("rims", "general/coin");
    static final RimsItemId TICKET = new RimsItemId("rims", "misc/stacked_ticket");
    static RimsItemRegistry registry;
    static RimsItemService service;

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // A standalone JUnit JVM has no MinecraftServer. Bind only the minimal vanilla prototypes used here.
        bindCarrier("paper", 64);
        bindCarrier("gold_nugget", 64);
        bindCarrier("stick", 64);
        registry = RimsItemRegistry.compile(List.of(
                def(TICKET, "minecraft:paper", 16, "Stacked Ticket", List.of("Admit one", "Keep this ticket"), "rims:item/ticket", "none", Set.of("tier"), Map.of("tier", "silver")),
                def(LAUNCHER, "minecraft:paper", 1, "EMT Launcher", List.of("Experimental launcher"), "rims:item/launcher", "none", Set.of("charge", "cooldown"), Map.of()),
                def(COIN, "minecraft:gold_nugget", null, "RIMS Coin", List.of(), null, "none", Set.of("tier"), Map.of("value", "1"))));
        service = new RimsItemService(registry);
    }

    static void bindCarrier(String carrier, int maxStack) {
        bindCarrier(carrier, maxStack, null);
    }

    static void bindCarrier(String carrier, int maxStack, Integer maxDamage) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(carrier));
        var builder = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, maxStack);
        if (maxDamage != null) builder.set(DataComponents.MAX_DAMAGE, maxDamage);
        item.builtInRegistryHolder().bindComponents(builder.build());
    }

    /** Standalone stand-in for the server datapack enchantment registry; ids mirror the vanilla ones used by tests. */
    static MappedRegistry<Enchantment> testEnchantments() {
        MappedRegistry<Enchantment> registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        for (String id : List.of("sharpness", "knockback")) {
            registry.register(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(id)),
                    new Enchantment(Component.literal(id),
                            Enchantment.definition(HolderSet.direct(Items.IRON_SWORD.builtInRegistryHolder()), 10, 5,
                                    Enchantment.constantCost(1), Enchantment.constantCost(21), 1, EquipmentSlotGroup.MAINHAND),
                            HolderSet.<Enchantment>empty(), DataComponentMap.EMPTY),
                    RegistrationInfo.BUILT_IN);
        }
        registry.freeze();
        return registry;
    }

    static HolderLookup.Provider provider(MappedRegistry<Enchantment> registry) {
        return HolderLookup.Provider.create(Stream.<HolderLookup.RegistryLookup<?>>of(registry));
    }

    static Holder.Reference<Enchantment> enchantment(MappedRegistry<Enchantment> registry, String id) {
        return registry.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(id))).orElseThrow();
    }

    static RimsItemDefinition v11(RimsItemId id, String carrier, Map<String, Integer> enchantments,
            boolean unbreakable, Integer maxDamage) {
        return new RimsItemDefinition(id, carrier, RimsItemData.CURRENT_SCHEMA, "V11 Item", List.of(), Optional.empty(),
                OptionalInt.of(1), "none", new TreeSet<>(), new TreeMap<>(), new TreeMap<>(enchantments), unbreakable,
                maxDamage);
    }

    static RimsItemDefinition def(RimsItemId id, String carrier, Integer maxStack, String displayName, List<String> lore,
            String model, String behavior, Set<String> extraAllowed, Map<String, String> defaults) {
        TreeSet<String> allowed = new TreeSet<>(defaults.keySet());
        allowed.addAll(extraAllowed);
        return new RimsItemDefinition(id, carrier, RimsItemData.CURRENT_SCHEMA, displayName, lore,
                Optional.ofNullable(model), maxStack == null ? OptionalInt.empty() : OptionalInt.of(maxStack),
                behavior, allowed, new TreeMap<>(defaults));
    }

    static RimsItemView valid(ItemStack stack, RimsItemId expected) {
        RimsItemIdentification result = service.identify(stack);
        assertInstanceOf(RimsItemIdentification.Valid.class, result, () -> "expected valid but got " + result);
        RimsItemIdentification.Valid valid = (RimsItemIdentification.Valid) result;
        assertEquals(expected, valid.item().id());
        return valid.item();
    }

    static void invalid(ItemStack stack, Optional<RimsItemId> claimed, InvalidReason reason) {
        assertEquals(new RimsItemIdentification.Invalid(claimed, reason), service.identify(stack));
    }

    static void ordinary(ItemStack stack) {
        assertEquals(new RimsItemIdentification.NotRimsItem(), service.identify(stack));
    }

    static void rejectedCode(RimsItemId id, String code, Executable action) {
        ItemDefinitionRejectedException rejected = assertThrows(ItemDefinitionRejectedException.class, action);
        assertEquals(code, rejected.code());
        assertEquals(id, rejected.itemId());
        assertFalse(rejected.getMessage().isBlank());
    }

    static ItemStack payloadEdit(ItemStack source, Consumer<CompoundTag> edit) {
        ItemStack copy = source.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, tag -> {
            CompoundTag payload = tag.getCompoundOrEmpty(RimsItemIdentityCodec.ROOT_KEY).copy();
            edit.accept(payload);
            tag.put(RimsItemIdentityCodec.ROOT_KEY, payload);
        });
        return copy;
    }

    static ItemStack attrEdit(ItemStack source, Consumer<CompoundTag> edit) {
        return payloadEdit(source, payload -> {
            CompoundTag attrs = payload.getCompoundOrEmpty(RimsItemIdentityCodec.FIELD_ATTRIBUTES).copy();
            edit.accept(attrs);
            payload.put(RimsItemIdentityCodec.FIELD_ATTRIBUTES, attrs);
        });
    }

    @Test
    void registryIsSortedImmutableAndResolvesCarrierLimits() {
        assertEquals(List.of(COIN, TICKET, LAUNCHER), registry.definitions().stream().map(RimsItemDefinition::id).toList());
        assertEquals(3, registry.size());
        assertThrows(UnsupportedOperationException.class, () -> registry.definitions().add(registry.definitions().getFirst()));
        assertTrue(registry.find(COIN).isPresent());
        assertTrue(registry.find(new RimsItemId("rims", "absent")).isEmpty());
        assertEquals(OptionalInt.of(64), registry.maxStackSize(COIN));
        assertEquals(OptionalInt.of(1), registry.maxStackSize(LAUNCHER));
        assertEquals(OptionalInt.of(16), registry.maxStackSize(TICKET));
        assertEquals(OptionalInt.empty(), registry.maxStackSize(new RimsItemId("rims", "absent")));
        assertEquals("RIMS Coin", registry.find(COIN).orElseThrow().displayName());
        assertThrows(NullPointerException.class, () -> RimsItemRegistry.compile(null));
        assertThrows(NullPointerException.class, () -> RimsItemRegistry.compile(java.util.Arrays.asList(def(COIN, "minecraft:paper", 1, "A", List.of(), null, "none", Set.of(), Map.of()), null)));
    }

    @Test
    void registryRejectsUnsupportedOrImpossibleRuntimeDeclarationsWithStableCodes() {
        RimsItemDefinition good = def(COIN, "minecraft:paper", 1, "A", List.of(), null, "none", Set.of(), Map.of());
        rejectedCode(COIN, "DUPLICATE_ITEM_ID", () -> RimsItemRegistry.compile(List.of(good, good)));
        rejectedCode(COIN, "UNSUPPORTED_BEHAVIOR", () -> RimsItemRegistry.compile(List.of(
                def(COIN, "minecraft:paper", 1, "A", List.of(), null, "consume", Set.of(), Map.of()))));
        rejectedCode(COIN, "UNKNOWN_CARRIER", () -> RimsItemRegistry.compile(List.of(
                def(COIN, "minecraft:no_such_vanilla_item", 1, "A", List.of(), null, "none", Set.of(), Map.of()))));
        rejectedCode(COIN, "MAX_STACK_EXCEEDS_CARRIER", () -> RimsItemRegistry.compile(List.of(
                def(COIN, "minecraft:gold_nugget", 65, "A", List.of(), null, "none", Set.of(), Map.of()))));
        rejectedCode(COIN, "MAX_STACK_EXCEEDS_CARRIER", () -> RimsItemRegistry.compile(List.of(
                def(LAUNCHER, "minecraft:paper", 1, "A", List.of(), null, "none", Set.of(), Map.of()),
                def(COIN, "minecraft:gold_nugget", 65, "B", List.of(), null, "none", Set.of(), Map.of()))));
        RimsItemDefinition explicitDefault = def(COIN, "minecraft:gold_nugget", 64, "A", List.of(), null, "none", Set.of(), Map.of());
        assertEquals(OptionalInt.of(64), RimsItemRegistry.compile(List.of(explicitDefault)).maxStackSize(COIN));
        assertTrue(RimsItemRegistry.compile(List.of()).definitions().isEmpty());
        // The earlier valid definitions stay usable and compile is side-effect free.
        assertEquals(3, registry.size());
        valid(service.create(COIN), COIN);
    }

    @Test
    void factoryMaterializesPlainPresentationDefaultsAndStackPolicy() {
        ItemStack coin = service.create(COIN);
        assertEquals(Items.GOLD_NUGGET, coin.getItem());
        assertEquals(1, coin.getCount());
        assertEquals(64, coin.getMaxStackSize());
        assertEquals(Component.literal("RIMS Coin"), coin.get(DataComponents.CUSTOM_NAME));
        assertNull(coin.get(DataComponents.LORE));
        assertNull(coin.get(DataComponents.ITEM_MODEL));
        assertEquals("1", valid(coin, COIN).data().attributes().get("value"));

        ItemStack ticket = service.create(TICKET, 2);
        assertEquals(Items.PAPER, ticket.getItem());
        assertEquals(16, ticket.getMaxStackSize());
        assertEquals(Component.literal("Stacked Ticket"), ticket.get(DataComponents.CUSTOM_NAME));
        assertEquals(new ItemLore(List.of(Component.literal("Admit one"), Component.literal("Keep this ticket"))), ticket.get(DataComponents.LORE));
        assertEquals(Identifier.fromNamespaceAndPath("rims", "item/ticket"), ticket.get(DataComponents.ITEM_MODEL));
        assertEquals("silver", valid(ticket, TICKET).data().attributes().get("tier"));

        ItemStack launcher = service.create(LAUNCHER);
        assertEquals(1, launcher.getMaxStackSize());
        assertTrue(valid(launcher, LAUNCHER).data().attributes().isEmpty());
        assertNotSame(launcher, service.create(LAUNCHER));
        // Merely creating stacks never changes the vanilla prototypes or other stacks.
        assertEquals(64, new ItemStack(Items.PAPER).getMaxStackSize());
        assertEquals(64, new ItemStack(Items.GOLD_NUGGET).getMaxStackSize());
        assertEquals(64, coin.getMaxStackSize());
        ordinary(new ItemStack(Items.PAPER));
        ordinary(new ItemStack(Items.GOLD_NUGGET));
    }

    @Test
    void overridesMergeWithDefaultsAndNeverBypassSchemaOrCount() {
        ItemStack gold = service.create(TICKET, Map.of("tier", "gold"), 3);
        assertEquals("gold", valid(gold, TICKET).data().attributes().get("tier"));
        assertEquals("silver", valid(service.create(TICKET), TICKET).data().attributes().get("tier"));
        ItemStack eventCoin = service.create(COIN, Map.of("tier", "event"), 5);
        RimsItemView view = valid(eventCoin, COIN);
        assertEquals("1", view.data().attributes().get("value"));
        assertEquals("event", view.data().attributes().get("tier"));
        assertEquals("万千🌊", valid(service.create(COIN, Map.of("value", "万千🌊"), 1), COIN).data().attributes().get("value"));

        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("forbidden", "x"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("Value", "x"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("value", "x".repeat(257)), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("value", String.valueOf((char) 0xD800)), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(LAUNCHER, Map.of("charge", "1"), 2));
        assertThrows(IllegalArgumentException.class, () -> service.create(TICKET, 0));
        assertThrows(IllegalArgumentException.class, () -> service.create(TICKET, -1));
        assertThrows(IllegalArgumentException.class, () -> service.create(TICKET, 17));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, 65));
        assertThrows(IllegalArgumentException.class, () -> service.create(new RimsItemId("rims", "ghost")));
        assertThrows(NullPointerException.class, () -> service.create(COIN, null, 1));
        assertThrows(NullPointerException.class, () -> service.create(null));
        assertEquals("silver", valid(service.create(TICKET), TICKET).data().attributes().get("tier"));
    }

    @Test
    void ordinaryVanillaAndUnrelatedCustomDataAreNotRimsItems() {
        ordinary(new ItemStack(Items.PAPER));
        ordinary(new ItemStack(Items.GOLD_NUGGET, 13));
        ordinary(ItemStack.EMPTY);
        ItemStack disguised = new ItemStack(Items.PAPER);
        disguised.set(DataComponents.CUSTOM_NAME, Component.literal("EMT Launcher"));
        disguised.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("rims:pubb/emt_launcher"))));
        ordinary(disguised);
        ItemStack foreign = new ItemStack(Items.PAPER);
        CustomData.update(DataComponents.CUSTOM_DATA, foreign, tag -> {
            tag.putString("other:owner", "someone else");
            CompoundTag unrelated = new CompoundTag();
            unrelated.putString("id", LAUNCHER.asString());
            tag.put("other:item", unrelated);
        });
        ordinary(foreign);
        ordinary(new ItemStack(Items.GOLD_NUGGET, 3));
        assertThrows(NullPointerException.class, () -> service.identify(null));
        assertThrows(NullPointerException.class, () -> service.isValid(new ItemStack(Items.PAPER), null));
        assertThrows(NullPointerException.class, () -> registry.find(null));
    }

    @Test
    void identitySurvivesLegalCopySplitMergeComponentMoveAndNbtRoundTrip() throws Exception {
        ItemStack stack = service.create(COIN, Map.of("value", "7"), 12);
        ItemStack copy = stack.copy();
        valid(copy, COIN);
        copy.shrink(2);
        assertEquals(12, stack.getCount()); assertEquals(10, copy.getCount());
        valid(stack, COIN);
        ItemStack split = stack.split(5);
        assertSame(Items.GOLD_NUGGET, split.getItem());
        assertEquals(7, stack.getCount()); assertEquals(5, split.getCount());
        valid(stack, COIN); valid(split, COIN);
        split.grow(3);
        assertEquals(8, split.getCount());
        assertEquals("7", valid(split, COIN).data().attributes().get("value"));
        ItemStack moved = new ItemStack(split.getItem(), split.getCount());
        moved.applyComponents(split.getComponentsPatch());
        assertEquals("7", valid(moved, COIN).data().attributes().get("value"));
        invalid(stack.copyWithCount(70), Optional.of(COIN), InvalidReason.COUNT_OUT_OF_RANGE);
        ordinary(new ItemStack(Items.GOLD_NUGGET, 64));

        ItemStack original = service.create(LAUNCHER, Map.of("charge", "3", "cooldown", "20"), 1);
        CompoundTag saved = original.get(DataComponents.CUSTOM_DATA).copyTag();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(saved, new DataOutputStream(bytes));
        CompoundTag loaded = NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())), NbtAccounter.create(1_048_576));
        ItemStack restored = original.copy();
        restored.set(DataComponents.CUSTOM_DATA, CustomData.of(loaded));
        RimsItemView view = valid(restored, LAUNCHER);
        assertEquals("3", view.data().attributes().get("charge"));
        assertEquals("20", view.data().attributes().get("cooldown"));
        assertEquals(1, restored.getMaxStackSize());
        ItemStack shared = original.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, shared, tag -> tag.putString("other:owner", "friend"));
        valid(shared, LAUNCHER);
        assertEquals("friend", shared.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("other:owner", ""));
        assertFalse(original.get(DataComponents.CUSTOM_DATA).copyTag().contains("other:owner"));
    }

    @Test
    void stackPolicyIsPerStackAndTamperingIsDetected() {
        ItemStack unique = service.create(LAUNCHER);
        assertEquals(1, unique.getMaxStackSize());
        ItemStack ticket = service.create(TICKET, Map.of("tier", "gold"), 16);
        valid(ticket, TICKET);
        assertEquals(16, ticket.getMaxStackSize());
        assertFalse(service.isValid(ticket, COIN));
        invalid(ticket.copyWithCount(17), Optional.of(TICKET), InvalidReason.COUNT_OUT_OF_RANGE);
        invalid(unique.copyWithCount(2), Optional.of(LAUNCHER), InvalidReason.COUNT_OUT_OF_RANGE);
        ItemStack resetLimit = ticket.copy();
        resetLimit.remove(DataComponents.MAX_STACK_SIZE);
        invalid(resetLimit, Optional.of(TICKET), InvalidReason.STACK_POLICY_MISMATCH);
        ItemStack raisedLimit = unique.copy();
        raisedLimit.set(DataComponents.MAX_STACK_SIZE, 64);
        invalid(raisedLimit, Optional.of(LAUNCHER), InvalidReason.STACK_POLICY_MISMATCH);
        ItemStack stripped = service.create(LAUNCHER);
        stripped.remove(DataComponents.CUSTOM_DATA);
        ordinary(stripped);
        valid(unique, LAUNCHER);
        valid(ticket, TICKET);
        // A carrier-default item inherits its effective limit; deleting that inherited policy changes the stack and is detected.
        ItemStack coin = service.create(COIN);
        valid(coin, COIN);
        coin.remove(DataComponents.MAX_STACK_SIZE);
        invalid(coin, Optional.of(COIN), InvalidReason.STACK_POLICY_MISMATCH);
    }

    @Test
    void forgedUnknownWrongCarrierAndAlteredIdsAreInvalidNotOrdinary() {
        ItemStack original = service.create(LAUNCHER);
        ItemStack wrongCarrier = new ItemStack(Items.STICK);
        wrongCarrier.set(DataComponents.CUSTOM_DATA, original.get(DataComponents.CUSTOM_DATA));
        invalid(wrongCarrier, Optional.of(LAUNCHER), InvalidReason.CARRIER_MISMATCH);
        ordinary(new ItemStack(Items.STICK));
        invalid(payloadEdit(original, p -> p.putString("id", "rims:ghost")), Optional.of(new RimsItemId("rims", "ghost")), InvalidReason.UNKNOWN_ITEM);
        invalid(payloadEdit(original, p -> p.putString("id", "RIMS:Bad")), Optional.empty(), InvalidReason.INVALID_ITEM_ID);
        invalid(payloadEdit(original, p -> p.putInt("id", 4)), Optional.empty(), InvalidReason.WRONG_FIELD_TYPE);
        invalid(payloadEdit(original, p -> p.remove("id")), Optional.empty(), InvalidReason.MISSING_FIELD);
        invalid(payloadEdit(original, p -> p.putString("extra", "x")), Optional.of(LAUNCHER), InvalidReason.UNEXPECTED_FIELD);
        invalid(payloadEdit(original, p -> p.putInt("schema", 2)), Optional.of(LAUNCHER), InvalidReason.UNSUPPORTED_SCHEMA);
        invalid(payloadEdit(original, p -> p.putInt("schema", 0)), Optional.of(LAUNCHER), InvalidReason.UNSUPPORTED_SCHEMA);
        invalid(payloadEdit(original, p -> p.putString("schema", "1")), Optional.of(LAUNCHER), InvalidReason.WRONG_FIELD_TYPE);
        invalid(payloadEdit(original, p -> p.remove("schema")), Optional.of(LAUNCHER), InvalidReason.MISSING_FIELD);
        ItemStack badRoot = original.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, badRoot, tag -> tag.putString(RimsItemIdentityCodec.ROOT_KEY, "forged"));
        invalid(badRoot, Optional.empty(), InvalidReason.MALFORMED_IDENTITY_ROOT);
        ItemStack emptyRoot = original.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, emptyRoot, tag -> tag.put(RimsItemIdentityCodec.ROOT_KEY, new CompoundTag()));
        invalid(emptyRoot, Optional.empty(), InvalidReason.MISSING_FIELD);
        valid(original, LAUNCHER);
    }

    @Test
    void attributesAreTypedBoundedAndCheckedAgainstDefinitionSchema() {
        ItemStack launcher = service.create(LAUNCHER, Map.of("cooldown", "20"), 1);
        invalid(attrEdit(launcher, a -> a.putString("forbidden", "x")), Optional.of(LAUNCHER), InvalidReason.ATTRIBUTE_NOT_ALLOWED);
        invalid(attrEdit(launcher, a -> a.putInt("charge", 3)), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("BadKey", "x")), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("charge", "x".repeat(257))), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("charge", String.valueOf((char) 0xD800))), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(payloadEdit(launcher, p -> p.putString("attributes", "not-a-compound")), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        ItemStack many = service.create(COIN, Map.of("value", "1"), 1);
        invalid(attrEdit(many, a -> { for (int i = 0; i < 33; i++) a.putString("a" + i, "v"); }), Optional.of(COIN), InvalidReason.INVALID_ATTRIBUTES);
        TreeSet<String> wideKeys = new TreeSet<>();
        for (int i = 0; i < 32; i++) wideKeys.add("a" + i);
        RimsItemId wideId = new RimsItemId("rims", "test/wide");
        RimsItemService wide = new RimsItemService(RimsItemRegistry.compile(List.of(
                def(wideId, "minecraft:paper", 64, "Wide", List.of(), null, "none", wideKeys, Map.of()))));
        ItemStack boundary = wide.create(wideId);
        assertInstanceOf(RimsItemIdentification.Valid.class,
                wide.identify(attrEdit(boundary, a -> { for (int i = 0; i < 31; i++) a.putString("a" + i, "v"); })));
        assertEquals(new RimsItemIdentification.Invalid(Optional.of(wideId), InvalidReason.INVALID_ATTRIBUTES),
                wide.identify(attrEdit(boundary, a -> { for (int i = 0; i < 33; i++) a.putString("a" + i, "v"); })));
        assertThrows(IllegalArgumentException.class, () -> new RimsItemData(COIN, 1, new TreeMap<>(Map.of("value", String.valueOf((char) 0xD800)))));
        assertThrows(IllegalArgumentException.class, () -> new RimsItemData(COIN, 2, new TreeMap<>()));
        assertThrows(IllegalArgumentException.class, () -> def(COIN, "minecraft:paper", 1, "A", List.of(), null, "none", Set.of("BadKey"), Map.of()));
    }

    @Test
    void v11AuthoredComponentsAreMaterializedOnlyWhenDeclared() {
        bindCarrier("iron_sword", 1, 250);
        MappedRegistry<Enchantment> enchantments = testEnchantments();
        RimsItemId blade = new RimsItemId("rims", "test/v11_blade");
        RimsItemService local = new RimsItemService(RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:iron_sword", Map.of("minecraft:sharpness", 3), true, 42)), provider(enchantments)));
        ItemStack stack = local.create(blade);
        assertEquals(42, stack.get(DataComponents.MAX_DAMAGE));
        assertEquals(Unit.INSTANCE, stack.get(DataComponents.UNBREAKABLE));
        ItemEnchantments applied = stack.get(DataComponents.ENCHANTMENTS);
        assertNotNull(applied);
        assertEquals(1, applied.size());
        assertEquals(3, applied.getLevel(enchantment(enchantments, "sharpness")));
        assertInstanceOf(RimsItemIdentification.Valid.class, local.identify(stack));

        RimsItemId plain = new RimsItemId("rims", "test/v11_plain");
        RimsItemService bare = new RimsItemService(RimsItemRegistry.compile(List.of(
                v11(plain, "minecraft:iron_sword", Map.of(), false, null)), provider(enchantments)));
        ItemStack untouched = bare.create(plain);
        assertNull(untouched.get(DataComponents.ENCHANTMENTS));
        assertNull(untouched.get(DataComponents.UNBREAKABLE));
        assertEquals(250, untouched.get(DataComponents.MAX_DAMAGE));
        assertEquals(1, untouched.getMaxStackSize());
    }

    @Test
    void v11RuntimeChecksRejectUnknownEnchantmentsAndImpossibleDamage() {
        bindCarrier("iron_sword", 1, 250);
        MappedRegistry<Enchantment> enchantments = testEnchantments();
        HolderLookup.Provider registries = provider(enchantments);
        RimsItemId blade = new RimsItemId("rims", "test/v11_rejected");
        rejectedCode(blade, "UNSUPPORTED_ENCHANTMENT", () -> RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:iron_sword", Map.of("minecraft:not_real", 1), false, null)), registries));
        rejectedCode(blade, "UNSUPPORTED_ENCHANTMENT", () -> RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:iron_sword", Map.of("minecraft:sharpness", 1), false, null))));
        rejectedCode(blade, "MAX_DAMAGE_NOT_DAMAGEABLE", () -> RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:paper", Map.of(), false, 8)), registries));
        rejectedCode(blade, "MAX_DAMAGE_EXCEEDS_CARRIER", () -> RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:iron_sword", Map.of(), false, 251)), registries));
        assertEquals(1, RimsItemRegistry.compile(List.of(
                v11(blade, "minecraft:iron_sword", Map.of(), false, 250)), registries).size());
    }
}
