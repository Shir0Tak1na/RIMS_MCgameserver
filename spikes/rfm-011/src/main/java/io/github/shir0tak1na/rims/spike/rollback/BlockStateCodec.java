package io.github.shir0tak1na.rims.spike.rollback;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Minecraft-version-bound codec used only by the isolated RFM-011 experiment. */
final class BlockStateCodec {
    private BlockStateCodec() {}

    static String fingerprint(BlockState state, CompoundTag tag) {
        return encodeState(state) + "#be=" + (tag == null ? "none" : encodeTag(tag));
    }

    static String encodeState(BlockState state) {
        StringBuilder out = new StringBuilder(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        List<Property<?>> properties = new ArrayList<>(state.getProperties());
        properties.sort(Comparator.comparing(Property::getName));
        if (!properties.isEmpty()) {
            out.append('[');
            for (int i = 0; i < properties.size(); i++) {
                if (i > 0) out.append(',');
                Property<?> property = properties.get(i);
                out.append(property.getName()).append('=').append(propertyValue(state, property));
            }
            out.append(']');
        }
        return out.toString();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static String propertyValue(BlockState state, Property property) {
        return property.getName((Comparable) state.getValue(property));
    }

    static BlockState decodeState(String encoded) {
        if (encoded == null || encoded.isBlank()) throw new IllegalArgumentException("STATE_ENCODING_INVALID");
        int bracket = encoded.indexOf('[');
        String id = bracket < 0 ? encoded : encoded.substring(0, bracket);
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
        if (block == null) throw new IllegalArgumentException("STATE_BLOCK_UNKNOWN " + id);
        BlockState state = block.defaultBlockState();
        if (bracket < 0) {
            if (!encodeState(state).equals(encoded)) throw new IllegalArgumentException("STATE_PROPERTIES_MISSING " + encoded);
            return state;
        }
        if (!encoded.endsWith("]")) throw new IllegalArgumentException("STATE_ENCODING_INVALID " + encoded);
        String body = encoded.substring(bracket + 1, encoded.length() - 1);
        if (body.isBlank()) throw new IllegalArgumentException("STATE_ENCODING_INVALID " + encoded);
        for (String pair : body.split(",", -1)) {
            int eq = pair.indexOf('=');
            if (eq <= 0 || eq == pair.length() - 1) throw new IllegalArgumentException("STATE_PROPERTY_INVALID " + pair);
            String name = pair.substring(0, eq);
            String rawValue = pair.substring(eq + 1);
            Property<?> property = block.getStateDefinition().getProperties().stream().filter(p -> p.getName().equals(name)).findFirst().orElseThrow(() -> new IllegalArgumentException("STATE_PROPERTY_UNKNOWN " + name));
            state = applyProperty(state, property, rawValue);
        }
        if (!encodeState(state).equals(encoded)) throw new IllegalArgumentException("STATE_ENCODING_NOT_CANONICAL " + encoded);
        return state;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState applyProperty(BlockState state, Property property, String rawValue) {
        java.util.Optional<?> parsed = property.getValue(rawValue);
        if (parsed.isEmpty()) throw new IllegalArgumentException("STATE_PROPERTY_VALUE_INVALID " + property.getName() + "=" + rawValue);
        return state.setValue(property, (Comparable) parsed.get());
    }

    static CompoundTag decodeTag(String encoded) {
        if (encoded == null || encoded.isBlank()) throw new IllegalArgumentException("BLOCK_ENTITY_ENCODING_INVALID");
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            return NbtIo.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("BLOCK_ENTITY_ENCODING_INVALID", e);
        }
    }

    private static String encodeTag(CompoundTag tag) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            NbtIo.write(tag, out);
            out.flush();
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("BLOCK_ENTITY_ENCODE_FAILED", e);
        }
    }
}
