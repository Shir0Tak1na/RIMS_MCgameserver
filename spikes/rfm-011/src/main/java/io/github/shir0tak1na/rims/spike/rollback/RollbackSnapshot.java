package io.github.shir0tak1na.rims.spike.rollback;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** In-memory typed snapshot paired with its pure-Java manifest. */
final class RollbackSnapshot {
    private final RollbackManifest manifest;
    private final Map<CellKey, CapturedBlock> cells;

    private RollbackSnapshot(RollbackManifest manifest, Map<CellKey, CapturedBlock> cells) {
        this.manifest = manifest;
        TreeMap<CellKey, CapturedBlock> copy = new TreeMap<>();
        for (Map.Entry<CellKey, CapturedBlock> e : cells.entrySet()) copy.put(e.getKey(), Objects.requireNonNull(e.getValue(), "captured cell"));
        this.cells = Collections.unmodifiableMap(copy);
    }

    static RollbackSnapshot capture(String label, RollbackRegion region, Map<CellKey, CapturedBlock> cells) {
        Objects.requireNonNull(region, "region"); Objects.requireNonNull(cells, "cells");
        TreeMap<CellKey, String> fingerprints = new TreeMap<>();
        for (Map.Entry<CellKey, CapturedBlock> e : cells.entrySet()) fingerprints.put(e.getKey(), Objects.requireNonNull(e.getValue(), "captured cell").fingerprint());
        RollbackManifest manifest = RollbackManifest.capture(label, region, fingerprints);
        return new RollbackSnapshot(manifest, cells);
    }

    static RollbackSnapshot fromPersisted(String label, RollbackRegion region, Map<CellKey, CapturedBlock> cells, String persistedDigest) {
        RollbackSnapshot snapshot = capture(label, region, cells);
        if (!snapshot.digest().equals(persistedDigest)) throw new IllegalArgumentException("ROLLBACK_DIGEST_MISMATCH");
        return snapshot;
    }

    String label() { return manifest.label(); }
    RollbackRegion region() { return manifest.region(); }
    String digest() { return manifest.digest(); }
    Map<CellKey, CapturedBlock> cells() { return cells; }
    CapturedBlock cell(CellKey key) { return cells.get(key); }

    List<CellKey> changedCells(Map<CellKey, String> currentFingerprints) { return manifest.changedCells(currentFingerprints); }
}
