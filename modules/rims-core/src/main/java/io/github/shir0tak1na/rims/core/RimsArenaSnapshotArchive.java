package io.github.shir0tak1na.rims.core;

import com.mojang.serialization.DynamicOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The durable home of the pre-arena snapshots: one compressed NBT file inside the world folder.
 *
 * <h2>Why this exists</h2>
 * <p>The review's N-01/C-02 found the real hole in the round trip: the snapshot lived in a static map,
 * so a stop or a crash took it with it and the participants stayed in the arena with an emptied
 * backpack. This class is the root fix: every capture and every progress mark is written to
 * {@code <world>/rims/arena-snapshots.nbt}, and the next server start reads them back, so a
 * participant who reconnects after a crash still gets their state returned.</p>
 *
 * <h2>Format</h2>
 * <p>A {@code version} int plus a {@code snapshots} list; one entry per participant carries the
 * roster id, the player UUID (A-06: the durable identity), the origin, the game mode, the four
 * progress flags and the whole {@code 41} slot image. The image is opaque here and goes through a
 * {@link PayloadCodec}: the live composition root uses {@link ItemStack#CODEC}, a unit test uses a
 * value it can compare, and both drive the same file format.</p>
 *
 * <h2>Nothing is lost silently (R-002)</h2>
 * <ul>
 *   <li>an empty slot is an empty slot: a zero-field compound is the encoding of nothing, and it
 *       decodes as {@link ItemStack#EMPTY};</li>
 *   <li>a non-empty slot that does not decode - an unknown item id, a component this version cannot
 *       read - rejects the <em>whole record</em> instead of turning that slot into an empty one. The
 *       record is written to {@code arena-snapshots.rejected-<millis>.nbt} with the reasons, so the
 *       data survives for diagnosis instead of being laundered into a valid-looking backpack;</li>
 *   <li>one rejected record never takes the other records with it: they still load, and the player
 *       it belonged to is named in the log;</li>
 *   <li>the record is not restored, so the participant keeps whatever they are carrying: the loader
 *       never touches a live inventory;</li>
 *   <li>every preserved copy carries a unique name, so a repeated start cannot overwrite the copy an
 *       earlier run saved.</li>
 * </ul>
 *
 * <h2>Failure policy</h2>
 * <ul>
 *   <li>a file that cannot be read, or whose version is not {@link #FORMAT_VERSION}, is moved aside
 *       as {@code arena-snapshots.corrupt-<millis>.nbt} and reported - never guessed at, never deleted,
 *       never overwriting an earlier copy;</li>
 *   <li>an entry that is not even shaped like a record (no player, no dimension, no game mode, no
 *       image) is skipped and counted;</li>
 *   <li>a save that cannot encode an image aborts before the file is replaced: a lossy archive is
 *       worse than an old one, because the old one still restores every slot;</li>
 *   <li>the write goes through a temporary file and a replace, so a crash during the save leaves the
 *       previous archive intact;</li>
 *   <li>nothing here throws into the server: a broken disk is a warning and a kept record in memory.</li>
 * </ul>
 *
 * @param <P> the inventory image this archive stores
 */
final class RimsArenaSnapshotArchive<P> {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Bumped when the on-disk shape changes; a mismatch is quarantined, never interpreted. */
    static final int FORMAT_VERSION = 1;

    /** File name under {@code <world>/rims/}. */
    static final String FILE_NAME = "arena-snapshots.nbt";

    /** Upper bound for the compressed read; a corrupt or hostile file must not exhaust the heap. */
    private static final long READ_QUOTA_BYTES = 32L * 1024L * 1024L;

    /**
     * How one inventory image becomes a tag and comes back.
     *
     * <p>Kept outside the archive so the file format itself - version, quarantine, the slot shape, the
     * atomic replace - is exercised by a plain JUnit test with a value it can compare, while the live
     * side encodes real {@link ItemStack}s.</p>
     *
     * @param <P> the image type
     */
    interface PayloadCodec<P> {
        /**
         * Encodes one whole image.
         *
         * @param image the image, never {@code null}
         * @return the tag, or {@code null} when this image cannot be encoded
         */
        Tag encode(P image);

        /**
         * Decodes one whole image, strictly.
         *
         * @param tag the tag {@link #encode(Object)} wrote
         * @return the image, or the reason it was refused; never {@code null}
         */
        Decoded<P> decode(Tag tag);
    }

    /**
     * What decoding one image produced: the image, or why it was refused.
     *
     * <p>A refusal is not an empty image. R-002 is about the difference: a record whose item data
     * cannot be read must be rejected and preserved, never quietly decoded into a backpack of
     * nothing.</p>
     *
     * @param image the decoded image, {@code null} when the decode was refused
     * @param problem why the image was refused, {@code null} when it decoded
     * @param <P> the image type
     */
    record Decoded<P>(P image, String problem) {
        Decoded {
            if ((image == null) == (problem == null)) {
                throw new IllegalArgumentException(
                        "a decode either produced an image or a reason, never both and never neither");
            }
        }

        /** An image that decoded. */
        static <P> Decoded<P> ok(P image) {
            return new Decoded<>(Objects.requireNonNull(image, "image"), null);
        }

        /** An image that was refused, with the reason. */
        static <P> Decoded<P> rejected(String problem) {
            return new Decoded<>(null, Objects.requireNonNull(problem, "problem"));
        }

        /** Whether the decode produced an image. */
        boolean ok() {
            return problem == null;
        }
    }

    /**
     * What one {@link #load()} found, so the composition root logs it once at server start.
     *
     * @param loaded records put back into the store
     * @param skipped entries that were not shaped like a record, or duplicates
     * @param rejected records whose item data refused to decode, preserved aside
     * @param quarantined whether the whole file was moved aside
     * @param detail one human-readable sentence
     */
    record LoadResult(int loaded, int skipped, int rejected, boolean quarantined, String detail) {
        /** {@code loaded=.. skipped=.. rejected=.. quarantined=..}. */
        String describe() {
            return "loaded=" + loaded + " skipped=" + skipped + " rejected=" + rejected
                    + " quarantined=" + quarantined + " (" + detail + ")";
        }
    }

    /** What one entry turned out to be. */
    private enum Admission {
        /** The record went into the store. */
        LOADED,
        /** Not a record at all, or a duplicate id: nothing was lost. */
        SKIPPED,
        /** A record whose item data refused to decode: preserved aside, never restored. */
        REJECTED
    }

    /** One admission decision plus the reason a rejection reports. */
    private record Decision(Admission admission, String reason) {
        static Decision loaded() {
            return new Decision(Admission.LOADED, null);
        }

        static Decision skipped() {
            return new Decision(Admission.SKIPPED, null);
        }

        static Decision rejected(String reason) {
            return new Decision(Admission.REJECTED, reason);
        }
    }

    private final Path file;
    private final PayloadCodec<P> codec;
    private final RimsArenaSnapshotStore<P> store;

    /**
     * Binds one archive file to one store.
     *
     * @param file the file to read and write
     * @param codec how to turn an image into a tag and back
     * @param store the snapshots this archive persists
     * @throws NullPointerException when an argument is {@code null}
     */
    RimsArenaSnapshotArchive(Path file, PayloadCodec<P> codec, RimsArenaSnapshotStore<P> store) {
        this.file = Objects.requireNonNull(file, "file");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.store = Objects.requireNonNull(store, "store");
    }

    /**
     * The archive of one server run: {@code <world>/rims/arena-snapshots.nbt} carrying item images.
     *
     * @param server the running server, whose world folder and registries are used
     * @param store the snapshots of this server run
     * @return an archive bound to that world
     * @throws NullPointerException when an argument is {@code null}
     */
    static RimsArenaSnapshotArchive<ItemStack[]> forItems(MinecraftServer server,
            RimsArenaSnapshotStore<ItemStack[]> store) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("rims").resolve(FILE_NAME);
        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        return new RimsArenaSnapshotArchive<>(file, new ItemImageCodec(ops), store);
    }

    /** The file this archive owns. */
    Path file() {
        return file;
    }

    /**
     * Replaces the store with what the archive holds; called once at server start.
     *
     * <p>The store is cleared first, so a reloaded server can never inherit the previous instance's
     * records from the static map (the A-03 half of the same problem).</p>
     *
     * @return what was read, never {@code null}
     */
    LoadResult load() {
        store.clear();
        if (!Files.isRegularFile(file)) {
            return new LoadResult(0, 0, 0, false, "no archive yet");
        }
        CompoundTag root;
        try {
            root = NbtIo.readCompressed(file, NbtAccounter.create(READ_QUOTA_BYTES));
        } catch (IOException | RuntimeException unreadable) {
            return quarantine("unreadable: " + unreadable);
        }
        int version = root.getIntOr("version", -1);
        if (version != FORMAT_VERSION) {
            return quarantine("format version " + version + " is not " + FORMAT_VERSION);
        }
        ListTag entries = root.getListOrEmpty("snapshots");
        int loaded = 0;
        int skipped = 0;
        List<CompoundTag> rejected = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        for (Tag element : entries) {
            if (!(element instanceof CompoundTag entry)) {
                skipped++;
                continue;
            }
            Decision decision = capture(entry);
            switch (decision.admission()) {
                case LOADED -> loaded++;
                case SKIPPED -> skipped++;
                case REJECTED -> {
                    rejected.add(entry.copy());
                    reasons.add(decision.reason());
                }
            }
        }
        if (!rejected.isEmpty()) {
            preserve(rejected, reasons);
        }
        if (skipped > 0) {
            LOGGER.warn("[RIMS] pre-arena archive {}: {} entr(y/ies) were not shaped like a record and"
                    + " were skipped", file, skipped);
        }
        return new LoadResult(loaded, skipped, rejected.size(), false,
                "read from " + file.getFileName());
    }

    /**
     * Writes every held record; called after each capture, progress mark and removal.
     *
     * @return {@code true} when the file was replaced, {@code false} when the previous file was kept
     */
    boolean save() {
        ListTag entries = new ListTag();
        for (String id : store.ids()) {
            RimsArenaSnapshotStore.Snapshot<P> held = store.snapshot(id).orElse(null);
            if (held == null) {
                continue;
            }
            CompoundTag encoded = encode(id, held);
            if (encoded == null) {
                LOGGER.warn("[RIMS] pre-arena archive {}: refusing to save {} because its image does"
                        + " not encode; the previous archive stays as it is", file, id);
                return false;
            }
            entries.add(encoded);
        }
        CompoundTag root = new CompoundTag();
        root.putInt("version", FORMAT_VERSION);
        root.put("snapshots", entries);
        Path temp = file.resolveSibling(FILE_NAME + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(root, temp);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException failed) {
            LOGGER.warn("[RIMS] pre-arena archive {} could not be written: {}; the records stay in"
                    + " memory for this run only", file, failed.toString());
            return false;
        }
    }

    /** One record as a tag, or {@code null} when its image cannot be encoded. */
    private CompoundTag encode(String id, RimsArenaSnapshotStore.Snapshot<P> snapshot) {
        Tag image = codec.encode(snapshot.payload());
        if (image == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("player", id);
        store.uuidOf(id).ifPresent(uuid -> tag.putString("uuid", uuid));
        tag.putString("dimension", snapshot.dimensionId());
        tag.putDouble("x", snapshot.x());
        tag.putDouble("y", snapshot.y());
        tag.putDouble("z", snapshot.z());
        tag.putFloat("yaw", snapshot.yaw());
        tag.putFloat("pitch", snapshot.pitch());
        tag.putString("gameMode", snapshot.gameMode());
        tag.putBoolean("itemsIsolated", snapshot.itemsIsolated());
        tag.putBoolean("itemsPurged", snapshot.itemsPurged());
        tag.putBoolean("positionRestored", snapshot.positionRestored());
        tag.putBoolean("gameModeRestored", snapshot.gameModeRestored());
        tag.put("items", image);
        return tag;
    }

    /** One tag back into the store, or the reason it was refused. */
    private Decision capture(CompoundTag entry) {
        String id = entry.getStringOr("player", "");
        String dimensionId = entry.getStringOr("dimension", "");
        String gameMode = entry.getStringOr("gameMode", "");
        Tag rawImage = entry.get("items");
        if (id.isBlank() || dimensionId.isBlank() || gameMode.isBlank() || rawImage == null) {
            return Decision.skipped();
        }
        Decoded<P> decoded = codec.decode(rawImage);
        if (!decoded.ok()) {
            // R-002: a non-empty slot that does not decode rejects the whole record. Substituting an
            // empty stack would turn corrupted item data into a valid-looking empty backpack.
            return Decision.rejected(id + ": " + decoded.problem());
        }
        RimsArenaSnapshotStore.Snapshot<P> snapshot;
        try {
            snapshot = new RimsArenaSnapshotStore.Snapshot<>(
                    dimensionId, entry.getDoubleOr("x", 0.0D), entry.getDoubleOr("y", 0.0D),
                    entry.getDoubleOr("z", 0.0D), entry.getFloatOr("yaw", 0.0F),
                    entry.getFloatOr("pitch", 0.0F), gameMode, decoded.image(),
                    entry.getBooleanOr("itemsIsolated", true),
                    entry.getBooleanOr("itemsPurged", false),
                    entry.getBooleanOr("positionRestored", false),
                    entry.getBooleanOr("gameModeRestored", false));
        } catch (RuntimeException invalid) {
            // A record with a NaN position or a blank field is not a record; keep the tag aside too.
            return Decision.rejected(id + ": " + invalid.getMessage());
        }
        return store.captureIfAbsent(id, entry.getStringOr("uuid", ""), snapshot)
                ? Decision.loaded()
                : Decision.skipped();
    }

    /** Writes the refused records to a unique sibling file, with the reason for each. */
    private void preserve(List<CompoundTag> entries, List<String> reasons) {
        Path aside = sibling("rejected");
        CompoundTag root = new CompoundTag();
        root.putInt("version", FORMAT_VERSION);
        ListTag snapshots = new ListTag();
        entries.forEach(snapshots::add);
        root.put("snapshots", snapshots);
        ListTag why = new ListTag();
        reasons.forEach(reason -> why.add(StringTag.valueOf(reason)));
        root.put("reasons", why);
        try {
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(root, aside);
            LOGGER.warn("[RIMS] pre-arena archive {}: {} record(s) could not be decoded and were kept"
                    + " in {} for diagnosis instead of being restored empty ({})",
                    file, entries.size(), aside.getFileName(), reasons);
        } catch (IOException | RuntimeException failed) {
            LOGGER.warn("[RIMS] pre-arena archive {}: {} record(s) could not be decoded, and the copy"
                    + " could not be written either: {} ({})",
                    file, entries.size(), failed.toString(), reasons);
        }
    }

    /** Moves an unusable archive aside, under a name no earlier run can have used. */
    private LoadResult quarantine(String reason) {
        Path aside = sibling("corrupt");
        try {
            Files.move(file, aside);
            LOGGER.warn("[RIMS] pre-arena archive {} was quarantined to {}: {}", file, aside, reason);
        } catch (IOException moveFailed) {
            LOGGER.warn("[RIMS] pre-arena archive {} is unusable ({}) and could not be moved aside: {}",
                    file, reason, moveFailed.toString());
        }
        return new LoadResult(0, 0, 0, true, reason);
    }

    /**
     * A unique sibling of the archive file.
     *
     * <p>The epoch millis is the whole point: a second run must never overwrite the copy the first run
     * preserved, or a repeated start would destroy the only evidence of the corruption.</p>
     */
    private Path sibling(String suffix) {
        String name = String.valueOf(file.getFileName());
        String base = name.endsWith(".nbt") ? name.substring(0, name.length() - ".nbt".length()) : name;
        return file.resolveSibling(base + "." + suffix + "-" + System.currentTimeMillis() + ".nbt");
    }

    /** The item-stack image: one {@code 41} entry list through {@link ItemStack#CODEC}. */
    private record ItemImageCodec(DynamicOps<Tag> ops) implements PayloadCodec<ItemStack[]> {
        @Override
        public Tag encode(ItemStack[] image) {
            ListTag slots = new ListTag();
            for (ItemStack stack : image) {
                if (stack == null || stack.isEmpty()) {
                    slots.add(new CompoundTag());
                    continue;
                }
                Tag encoded = ItemStack.CODEC.encodeStart(ops, stack).result().orElse(null);
                if (encoded == null) {
                    return null;
                }
                slots.add(encoded);
            }
            return slots;
        }

        @Override
        public Decoded<ItemStack[]> decode(Tag tag) {
            if (!(tag instanceof ListTag slots) || slots.size() != RimsArenaSnapshotStore.TOTAL_SLOTS) {
                return Decoded.rejected("the image is not a " + RimsArenaSnapshotStore.TOTAL_SLOTS
                        + " slot list");
            }
            ItemStack[] image = new ItemStack[RimsArenaSnapshotStore.TOTAL_SLOTS];
            for (int slot = 0; slot < image.length; slot++) {
                Tag element = slots.get(slot);
                if (element instanceof CompoundTag empty && empty.size() == 0) {
                    image[slot] = ItemStack.EMPTY;
                    continue;
                }
                Optional<ItemStack> parsed = ItemStack.CODEC.parse(ops, element).result();
                if (parsed.isEmpty()) {
                    // R-002: never substituted with EMPTY - the caller rejects and preserves the record.
                    return Decoded.rejected("slot " + slot + " does not decode: " + element);
                }
                image[slot] = parsed.get();
            }
            return Decoded.ok(image);
        }
    }

    /**
     * A {@link PayloadCodec} over plain strings, for the file-format test.
     *
     * <p>Not used by the server: it exists so a plain JUnit test can drive the real NBT file, the real
     * version check, the real rejection path and the real quarantine without bootstrapping the item
     * registry. A slot that is not a string tag refuses the image, which is how a test produces the
     * "non-empty but unreadable" slot that R-002 is about.</p>
     */
    record StringImageCodec() implements PayloadCodec<String[]> {
        /** Every slot starts out empty; a test writes only the slots it cares about. */
        static String[] emptyImage() {
            return new String[RimsArenaSnapshotStore.TOTAL_SLOTS];
        }

        @Override
        public Tag encode(String[] image) {
            ListTag slots = new ListTag();
            for (String value : image) {
                slots.add(StringTag.valueOf(value == null ? "" : value));
            }
            return slots;
        }

        @Override
        public Decoded<String[]> decode(Tag tag) {
            if (!(tag instanceof ListTag slots) || slots.size() != RimsArenaSnapshotStore.TOTAL_SLOTS) {
                return Decoded.rejected("the image is not a " + RimsArenaSnapshotStore.TOTAL_SLOTS
                        + " slot list");
            }
            String[] image = new String[RimsArenaSnapshotStore.TOTAL_SLOTS];
            for (int slot = 0; slot < image.length; slot++) {
                Tag element = slots.get(slot);
                if (element instanceof StringTag text) {
                    image[slot] = text.value();
                    continue;
                }
                return Decoded.rejected("slot " + slot + " is not a string: " + element);
            }
            return Decoded.ok(image);
        }
    }
}
