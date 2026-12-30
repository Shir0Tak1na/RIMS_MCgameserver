package io.github.shir0tak1na.rims.services.item;

import io.github.shir0tak1na.rims.api.item.InvalidReason;
import io.github.shir0tak1na.rims.api.item.RimsItemData;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Strict codec for the RIMS envelope inside vanilla CustomData. Identity is never inferred from a
 * display name or model. The codec only reads and writes NBT; it does not register item types.
 */
final class RimsItemIdentityCodec {
    static final String ROOT_KEY = "rims:item";
    static final String FIELD_ID = "id";
    static final String FIELD_SCHEMA = "schema";
    static final String FIELD_ATTRIBUTES = "attributes";
    private static final Set<String> FIELDS = Set.of(FIELD_ID, FIELD_SCHEMA, FIELD_ATTRIBUTES);

    private RimsItemIdentityCodec() {}

    static void write(CompoundTag customData, RimsItemData data) {
        Objects.requireNonNull(customData, "customData");
        Objects.requireNonNull(data, "data");
        if (data.schemaVersion() != RimsItemData.CURRENT_SCHEMA) throw new IllegalArgumentException("unsupported schema");
        CompoundTag payload = new CompoundTag();
        payload.putString(FIELD_ID, data.id().asString());
        payload.putInt(FIELD_SCHEMA, data.schemaVersion());
        if (!data.attributes().isEmpty()) {
            CompoundTag attributes = new CompoundTag();
            data.attributes().forEach(attributes::putString);
            payload.put(FIELD_ATTRIBUTES, attributes);
        }
        customData.put(ROOT_KEY, payload);
    }

    static Decoded decode(CompoundTag customData) {
        Objects.requireNonNull(customData, "customData");
        Tag root = customData.get(ROOT_KEY);
        if (root == null) return Decoded.Absent.INSTANCE;
        if (root.getId() != Tag.TAG_COMPOUND) return new Decoded.Bad(Optional.empty(), InvalidReason.MALFORMED_IDENTITY_ROOT);
        CompoundTag payload = (CompoundTag) root;
        Tag idTag = payload.get(FIELD_ID);
        if (idTag == null) return new Decoded.Bad(Optional.empty(), InvalidReason.MISSING_FIELD);
        if (idTag.getId() != Tag.TAG_STRING) return new Decoded.Bad(Optional.empty(), InvalidReason.WRONG_FIELD_TYPE);
        Optional<RimsItemId> claimed = RimsItemId.parse(payload.getStringOr(FIELD_ID, ""));
        if (claimed.isEmpty()) return new Decoded.Bad(Optional.empty(), InvalidReason.INVALID_ITEM_ID);
        for (String field : payload.keySet()) {
            if (!FIELDS.contains(field)) return new Decoded.Bad(claimed, InvalidReason.UNEXPECTED_FIELD);
        }
        Tag schemaTag = payload.get(FIELD_SCHEMA);
        if (schemaTag == null) return new Decoded.Bad(claimed, InvalidReason.MISSING_FIELD);
        if (schemaTag.getId() != Tag.TAG_INT) return new Decoded.Bad(claimed, InvalidReason.WRONG_FIELD_TYPE);
        int schema = payload.getIntOr(FIELD_SCHEMA, -1);
        if (schema != RimsItemData.CURRENT_SCHEMA) return new Decoded.Bad(claimed, InvalidReason.UNSUPPORTED_SCHEMA);
        SortedMap<String, String> attributes = new TreeMap<>();
        Tag attributeTag = payload.get(FIELD_ATTRIBUTES);
        if (attributeTag != null) {
            if (attributeTag.getId() != Tag.TAG_COMPOUND) return new Decoded.Bad(claimed, InvalidReason.INVALID_ATTRIBUTES);
            CompoundTag encoded = (CompoundTag) attributeTag;
            for (String key : encoded.keySet()) {
                Tag valueTag = encoded.get(key);
                if (valueTag == null || valueTag.getId() != Tag.TAG_STRING) {
                    return new Decoded.Bad(claimed, InvalidReason.INVALID_ATTRIBUTES);
                }
                String value = encoded.getStringOr(key, null);
                if (value == null) return new Decoded.Bad(claimed, InvalidReason.INVALID_ATTRIBUTES);
                attributes.put(key, value);
            }
        }
        try {
            return new Decoded.Ok(new RimsItemData(claimed.get(), schema, attributes));
        } catch (IllegalArgumentException invalid) {
            return new Decoded.Bad(claimed, InvalidReason.INVALID_ATTRIBUTES);
        }
    }

    sealed interface Decoded {
        enum Absent implements Decoded { INSTANCE }
        record Ok(RimsItemData data) implements Decoded {}
        record Bad(Optional<RimsItemId> claimedId, InvalidReason reason) implements Decoded {}
    }
}
