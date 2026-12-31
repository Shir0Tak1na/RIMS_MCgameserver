package io.github.shir0tak1na.rims.spike.rollback;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Pure-Java immutable baseline over opaque canonical cell payloads with a deterministic digest. */
public final class RollbackManifest {
    public static final int MAX_LABEL_LENGTH = 64;
    public static final int MAX_PAYLOAD_BYTES = 1 << 20;
    private final String label;
    private final RollbackRegion region;
    private final Map<CellKey, String> baseline;
    private final String digest;

    private RollbackManifest(String label, RollbackRegion region, Map<CellKey, String> baseline) {
        this.label = label; this.region = region; this.baseline = Collections.unmodifiableMap(baseline);
        this.digest = computeDigest(label, region, baseline);
    }

    public static RollbackManifest capture(String label, RollbackRegion region, Map<CellKey, String> cells) {
        Objects.requireNonNull(region, "region"); Objects.requireNonNull(cells, "cells");
        validateLabel(label);
        TreeMap<CellKey, String> copy = new TreeMap<>();
        for (Map.Entry<CellKey, String> e : cells.entrySet()) {
            CellKey key = Objects.requireNonNull(e.getKey(), "cell key");
            if (!region.contains(key)) throw new IllegalArgumentException("CELL_OUTSIDE_REGION " + key);
            copy.put(key, validatePayload(e.getValue()));
        }
        if (copy.size() != region.volume()) throw new IllegalArgumentException("REGION_INCOMPLETE expected=" + region.volume() + " actual=" + copy.size());
        return new RollbackManifest(label, region, copy);
    }

    private static void validateLabel(String label) {
        if (label == null || label.isBlank() || label.length() > MAX_LABEL_LENGTH || label.chars().anyMatch(ch -> ch < 0x20 || ch == 0x7f)) {
            throw new IllegalArgumentException("ROLLBACK_LABEL_INVALID");
        }
    }

    private static String validatePayload(String payload) {
        if (payload == null || payload.isBlank()) throw new IllegalArgumentException("CELL_PAYLOAD_INVALID");
        if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) throw new IllegalArgumentException("CELL_PAYLOAD_TOO_LARGE");
        return payload;
    }

    public String label() { return label; }
    public RollbackRegion region() { return region; }
    public Map<CellKey, String> baseline() { return baseline; }
    public String digest() { return digest; }
    public String baselineAt(CellKey key) { return baseline.get(key); }

    /** Compares a complete current view with the baseline; result is coordinate-sorted and excludes equal cells. */
    public List<CellKey> changedCells(Map<CellKey, String> current) {
        Objects.requireNonNull(current, "current");
        if (current.size() != region.volume()) throw new IllegalArgumentException("CURRENT_REGION_INCOMPLETE expected=" + region.volume() + " actual=" + current.size());
        List<CellKey> changed = new ArrayList<>();
        for (Map.Entry<CellKey, String> e : baseline.entrySet()) {
            if (!current.containsKey(e.getKey())) throw new IllegalArgumentException("CURRENT_REGION_INCOMPLETE missing=" + e.getKey());
            if (!Objects.equals(e.getValue(), validatePayload(current.get(e.getKey())))) changed.add(e.getKey());
        }
        if (current.size() != baseline.size()) throw new IllegalArgumentException("CURRENT_HAS_EXTRA_CELLS");
        return List.copyOf(changed);
    }

    public boolean matches(Map<CellKey, String> current) { return changedCells(current).isEmpty(); }

    private static String computeDigest(String label, RollbackRegion region, Map<CellKey, String> baseline) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            writeString(out, "rims-rfm011-manifest-v1");
            writeString(out, label);
            out.writeInt(region.min().x()); out.writeInt(region.min().y()); out.writeInt(region.min().z());
            out.writeInt(region.sizeX()); out.writeInt(region.sizeY()); out.writeInt(region.sizeZ());
            out.writeInt(baseline.size());
            for (Map.Entry<CellKey, String> e : baseline.entrySet()) {
                out.writeInt(e.getKey().x()); out.writeInt(e.getKey().y()); out.writeInt(e.getKey().z());
                writeString(out, e.getValue());
            }
            out.flush();
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray());
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) hex.append(Character.forDigit((b >>> 4) & 0xf, 16)).append(Character.forDigit(b & 0xf, 16));
            return hex.toString();
        } catch (IOException e) {
            throw new AssertionError("in-memory digest IO cannot fail", e);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError("SHA-256 required by Java runtime", e);
        }
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(utf8.length); out.write(utf8);
    }
}
