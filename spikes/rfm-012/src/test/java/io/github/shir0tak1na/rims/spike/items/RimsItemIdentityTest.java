package io.github.shir0tak1na.rims.spike.items;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RimsItemIdentityTest {
    static final RimsItemId LAUNCHER = new RimsItemId("rims", "pubb/emt_launcher");
    static final RimsItemId COIN = new RimsItemId("rims", "general/coin");
    static final RimsItemId TICKET = new RimsItemId("rims", "misc/stacked_ticket");
    static RimsItemSpikeService service;

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // A standalone JUnit JVM has no MinecraftServer. Bind only the minimal vanilla prototypes used by this experiment.
        bindCarrier("paper", 64);
        bindCarrier("gold_nugget", 64);
        bindCarrier("stick", 64);
        bindCarrier("diamond_sword", 1);
        service = new RimsItemSpikeService(RimsItemRegistry.compile(List.of(
                definition(LAUNCHER, "paper", 1, "launcher", "cooldown", "charge"),
                definition(COIN, "gold_nugget", 64, "generic", "value"),
                definition(TICKET, "paper", 16, "generic", "tier"))));
    }

    static void bindCarrier(String carrier, int maxStack) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(carrier));
        var components = net.minecraft.core.component.DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, maxStack).build();
        item.builtInRegistryHolder().bindComponents(components);
    }

    static RimsItemDefinition definition(RimsItemId id, String carrier, int maxStack, String behavior, String... attrs) {
        SortedSet<String> allowed = new TreeSet<>(List.of(attrs));
        return new RimsItemDefinition(id, Identifier.withDefaultNamespace(carrier),
                RimsItemData.CURRENT_SCHEMA, maxStack, behavior, allowed);
    }

    static RimsItemIdentification.Valid valid(ItemStack stack, RimsItemId expected) {
        RimsItemIdentification result = service.identify(stack);
        assertInstanceOf(RimsItemIdentification.Valid.class, result, () -> "expected valid but got " + result);
        RimsItemIdentification.Valid valid = (RimsItemIdentification.Valid) result;
        assertEquals(expected, valid.item().id());
        return valid;
    }

    static void invalid(ItemStack stack, Optional<RimsItemId> claimed, InvalidReason reason) {
        RimsItemIdentification result = service.identify(stack);
        assertEquals(new RimsItemIdentification.Invalid(claimed, reason), result);
    }

    static void ordinary(ItemStack stack) {
        assertEquals(new RimsItemIdentification.NotRimsItem(), service.identify(stack));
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
    void factoryWritesIdentityTypeAndAllowsLegalMultipleCopies() {
        ItemStack first = service.create(LAUNCHER);
        ItemStack second = service.create(LAUNCHER, Map.of("charge", "3", "cooldown", "20"), 1);
        RimsItemIdentification.Valid a = valid(first, LAUNCHER);
        RimsItemIdentification.Valid b = valid(second, LAUNCHER);
        assertEquals(RimsItemData.CURRENT_SCHEMA, a.item().data().schemaVersion());
        assertTrue(a.item().data().attributes().isEmpty());
        assertEquals(List.of("charge", "cooldown"), List.copyOf(b.item().data().attributes().keySet()));
        assertEquals("launcher", b.item().definition().behavior());
        assertTrue(service.isValid(first, LAUNCHER));
        assertFalse(service.isValid(second, COIN));
        assertNotEquals(System.identityHashCode(first), System.identityHashCode(second));
        first.setCount(0);
        valid(second, LAUNCHER);
        assertFalse(service.isValid(first, LAUNCHER));
    }

    @Test
    void ordinaryVanillaAndUnrelatedCustomDataAreNotRimsItems() {
        ordinary(new ItemStack(Items.PAPER));
        ordinary(new ItemStack(Items.GOLD_NUGGET, 13));
        ordinary(ItemStack.EMPTY);
        ItemStack disguised = new ItemStack(Items.PAPER);
        disguised.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS EMТ Launcher"));
        disguised.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("rims:pubb/emt_launcher"))));
        ordinary(disguised);
        ItemStack foreign = new ItemStack(Items.PAPER);
        CustomData.update(DataComponents.CUSTOM_DATA, foreign, tag -> {
            tag.putString("other:owner", "someone else");
            CompoundTag unrelated = new CompoundTag();
            unrelated.putString("id", LAUNCHER.asString());
            tag.put("other:item", unrelated);
        });
        ordinary(foreign);
        ItemStack created = service.create(COIN, Map.of("value", "100"), 3);
        valid(created, COIN);
        ordinary(new ItemStack(Items.GOLD_NUGGET, 3));
        assertEquals(64, new ItemStack(Items.GOLD_NUGGET).getMaxStackSize());
        assertEquals(64, new ItemStack(Items.PAPER).getMaxStackSize());
    }

    @Test
    void copySplitMergeAndMoveKeepIdentityAndNeverChangeVanillaPrototype() {
        ItemStack stack = service.create(COIN, Map.of("value", "7"), 12);
        ItemStack copy = stack.copy();
        valid(copy, COIN);
        copy.shrink(2);
        ValidCounts(stack.getCount(), 12, copy.getCount(), 10);
        valid(stack, COIN);
        ItemStack split = stack.split(5);
        assertSame(Items.GOLD_NUGGET, split.getItem());
        ValidCounts(stack.getCount(), 7, split.getCount(), 5);
        valid(stack, COIN);
        valid(split, COIN);
        split.grow(3);
        assertEquals(8, split.getCount());
        valid(split, COIN);
        assertEquals("7", valid(split, COIN).item().data().attributes().get("value"));
        ItemStack moved = new ItemStack(split.getItem(), split.getCount());
        moved.applyComponents(split.getComponentsPatch());
        valid(moved, COIN);
        assertEquals("7", valid(moved, COIN).item().data().attributes().get("value"));
        ItemStack merged = stack.copyWithCount(70);
        invalid(merged, Optional.of(COIN), InvalidReason.COUNT_OUT_OF_RANGE);
        ordinary(new ItemStack(Items.GOLD_NUGGET, 64));
        assertEquals("generic", valid(copy, COIN).item().definition().behavior());
    }

    static void ValidCounts(int first, int firstExpected, int second, int secondExpected) {
        assertEquals(firstExpected, first);
        assertEquals(secondExpected, second);
    }

    @Test
    void stackPolicyIsPerStackAndTamperingIsDetected() {
        ItemStack unique = service.create(LAUNCHER);
        assertEquals(1, unique.getMaxStackSize());
        ItemStack other = new ItemStack(Items.PAPER);
        assertEquals(64, other.getMaxStackSize());
        ItemStack ticket = service.create(TICKET, Map.of("tier", "gold"), 16);
        assertEquals(16, ticket.getMaxStackSize());
        valid(ticket, TICKET);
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
        assertThrows(IllegalArgumentException.class, () -> service.create(LAUNCHER, Map.of("forbidden", "x"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("Value", "x"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of("value", "x".repeat(257)), 1));
        invalid(attrEdit(launcher, a -> a.putString("forbidden", "x")), Optional.of(LAUNCHER), InvalidReason.ATTRIBUTE_NOT_ALLOWED);
        invalid(attrEdit(launcher, a -> a.putInt("charge", 3)), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("BadKey", "x")), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("charge", "x".repeat(257))), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(attrEdit(launcher, a -> a.putString("charge", "\uD800")), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        invalid(payloadEdit(launcher, p -> p.putString("attributes", "not-a-compound")), Optional.of(LAUNCHER), InvalidReason.INVALID_ATTRIBUTES);
        ItemStack many = service.create(COIN, Map.of("value", "1"), 1);
        invalid(attrEdit(many, a -> { for (int i = 0; i < 33; i++) a.putString("a" + i, "v"); }), Optional.of(COIN), InvalidReason.INVALID_ATTRIBUTES);
        ItemStack unicode = service.create(COIN, Map.of("value", "万千🌊"), 1);
        assertEquals("万千🌊", valid(unicode, COIN).item().data().attributes().get("value"));
        assertThrows(IllegalArgumentException.class, () -> new RimsItemData(COIN, 1, sortedMap("value", "\uD800")));
    }

    static java.util.SortedMap<String, String> sortedMap(String key, String value) {
        java.util.TreeMap<String, String> map = new java.util.TreeMap<>();
        map.put(key, value);
        return map;
    }

    @Test
    void customDataSurvivesUncompressedNbtRoundTrip() throws Exception {
        ItemStack original = service.create(LAUNCHER, Map.of("charge", "3", "cooldown", "20"), 1);
        CompoundTag saved = original.get(DataComponents.CUSTOM_DATA).copyTag();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(saved, new java.io.DataOutputStream(bytes));
        CompoundTag loaded = NbtIo.read(new java.io.DataInputStream(new ByteArrayInputStream(bytes.toByteArray())), NbtAccounter.create(1_048_576));
        ItemStack restored = original.copy();
        restored.set(DataComponents.CUSTOM_DATA, CustomData.of(loaded));
        RimsItemIdentification.Valid identified = valid(restored, LAUNCHER);
        assertEquals("3", identified.item().data().attributes().get("charge"));
        assertEquals("20", identified.item().data().attributes().get("cooldown"));
        assertEquals(1, restored.getMaxStackSize());
        ItemStack sharedCustomData = original.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, sharedCustomData, tag -> tag.putString("other:owner", "friend"));
        valid(sharedCustomData, LAUNCHER);
        assertEquals("friend", sharedCustomData.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("other:owner", ""));
    }

    @Test
    void registryAndIdsRejectInvalidDeclarations() {
        assertEquals(LAUNCHER, RimsItemId.parse("rims:pubb/emt_launcher").orElseThrow());
        for (String bad : List.of("", "rims", ":paper", "rims:", "Rims:paper", "rims:a:b", "rims:Paper", "rims:a b", "rims:" + "x".repeat(252))) {
            assertTrue(RimsItemId.parse(bad).isEmpty(), bad);
        }
        assertThrows(NullPointerException.class, () -> service.identify(null));
        assertThrows(IllegalArgumentException.class, () -> service.create(new RimsItemId("rims", "ghost")));
        assertThrows(IllegalArgumentException.class, () -> service.create(LAUNCHER, Map.of(), 2));
        assertThrows(IllegalArgumentException.class, () -> service.create(COIN, Map.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> RimsItemRegistry.compile(List.of(definition(COIN, "paper", 1, "generic"), definition(COIN, "diamond", 1, "generic"))));
        assertThrows(IllegalArgumentException.class, () -> RimsItemRegistry.compile(List.of(definition(COIN, "no_such_vanilla_item", 1, "generic"))));
        assertThrows(IllegalArgumentException.class, () -> RimsItemRegistry.compile(List.of(definition(LAUNCHER, "diamond_sword", 64, "generic"))));
        assertThrows(IllegalArgumentException.class, () -> definition(COIN, "paper", 16, "generic with spaces"));
        assertThrows(IllegalArgumentException.class, () -> new RimsItemData(COIN, 0, new java.util.TreeMap<>()));
        assertThrows(NullPointerException.class, () -> RimsItemRegistry.compile(null));
        assertTrue(service.isValid(service.create(COIN), COIN));
    }
}
