package io.github.shir0tak1na.rims.core;

import com.mojang.serialization.DynamicOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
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
 * backpack. The {@code SERVER_STOPPING} restore softened an ordinary stop, but it cannot cover an
 * offline participant or a killed process. This class is the root fix: every capture and every
 * progress mark is written to {@code <world>/rims/arena-snapshots.nbt}, and the next server start
 * reads them back, so a participant who reconnects after a crash still gets their state returned.</p>
 *
 * <h2>Format</h2>
 * <p>A {@code version} int plus a {@code snapshots} list; one entry per participant carries the
 * roster id, the player UUID (A-06: the durable identity), the origin, the game mode, the four
 * progress flags and the whole {@code 41} slot image. The image is opaque here and goes through a
 * {@link PayloadCodec}: the live composition root uses {@link ItemStack#CODEC}, a unit test uses a
 * value it can compare, and both drive the same file format.</p>
 *
 * <h2>Failure policy</h2>
 * <ul>
 *   <li>a file that cannot be read, or whose version is not {@link #FORMAT_VERSION}, is moved aside
 *       to {@code .corrupt} and reported - never guessed at, and never deleted;</li>
 *   <li>an entry whose shape does not match the slot model is skipped and counted, so one broken
 *       record cannot take the others with it;</li>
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
         * Decodes one whole image.
         *
         * @param tag the tag {@link #encode(Object)} wrote
         * @return the image, or {@code null} when the tag is not an image of
         *         {@link RimsArenaSnapshotStore#TOTAL_SLOTS} slots
         */
        P decode(Tag tag);
    }

    /** What one {@link #load()} found, so the composition root logs it once at server start. */
    record LoadResult(int loaded, int skipped, boolean quarantined, String detail) {
        /** {@code loaded=.. skipped=.. quarantined=..}. */
        String describe() {
            return "loaded=" + loaded + " skipped=" + skipped + " quarantined=" + quarantined
                    + " (" + detail + ")";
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
            return new LoadResult(0, 0, false, "no archive yet");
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
        for (Tag element : entries) {
            if (element instanceof CompoundTag entry && capture(entry)) {
                loaded++;
            } else {
                skipped++;
            }
        }
        if (skipped > 0) {
            LOGGER.warn("[RIMS] pre-arena archive {}: {} entr(y/ies) did not match the {} slot model"
                    + " and were skipped", file, skipped, RimsArenaSnapshotStore.TOTAL_SLOTS);
        }
        return new LoadResult(loaded, skipped, false, "read from " + file.getFileName());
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

    /** One tag back into the store; {@code false} when the entry does not describe a whole image. */
    private boolean capture(CompoundTag entry) {
        String id = entry.getStringOr("player", "");
        String dimensionId = entry.getStringOr("dimension", "");
        String gameMode = entry.getStringOr("gameMode", "");
        Tag rawImage = entry.get("items");
        if (id.isBlank() || dimensionId.isBlank() || gameMode.isBlank() || rawImage == null) {
            return false;
        }
        P image = codec.decode(rawImage);
        if (image == null) {
            return false;
        }
        RimsArenaSnapshotStore.Snapshot<P> snapshot = new RimsArenaSnapshotStore.Snapshot<>(
                dimensionId, entry.getDoubleOr("x", 0.0D), entry.getDoubleOr("y", 0.0D),
                entry.getDoubleOr("z", 0.0D), entry.getFloatOr("yaw", 0.0F),
                entry.getFloatOr("pitch", 0.0F), gameMode, image,
                entry.getBooleanOr("itemsIsolated", true),
                entry.getBooleanOr("itemsPurged", false),
                entry.getBooleanOr("positionRestored", false),
                entry.getBooleanOr("gameModeRestored", false));
        return store.captureIfAbsent(id, entry.getStringOr("uuid", ""), snapshot);
    }

    /** Moves an unusable archive aside so the next run starts empty instead of failing again. */
    private LoadResult quarantine(String reason) {
        Path aside = file.resolveSibling(FILE_NAME + ".corrupt");
        try {
            Files.move(file, aside, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("[RIMS] pre-arena archive {} was quarantined to {}: {}", file, aside, reason);
        } catch (IOException moveFailed) {
            LOGGER.warn("[RIMS] pre-arena archive {} is unusable ({}) and could not be moved aside: {}",
                    file, reason, moveFailed.toString());
        }
        return new LoadResult(0, 0, true, reason);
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
        public ItemStack[] decode(Tag tag) {
            if (!(tag instanceof ListTag slots) || slots.size() != RimsArenaSnapshotStore.TOTAL_SLOTS) {
                return null;
            }
            ItemStack[] image = new ItemStack[RimsArenaSnapshotStore.TOTAL_SLOTS];
            for (int slot = 0; slot < image.length; slot++) {
                Tag element = slots.get(slot);
                boolean blank = element instanceof CompoundTag empty && empty.size() == 0;
                image[slot] = blank
                        ? ItemStack.EMPTY
                        : ItemStack.CODEC.parse(ops, element).result().orElse(ItemStack.EMPTY);
            }
            return image;
        }
    }

    /**
     * A {@link PayloadCodec} over plain strings, for the file-format test.
     *
     * <p>Not used by the server: it exists so a plain JUnit test can drive the real NBT file, the real
     * version check and the real quarantine path without bootstrapping the item registry.</p>
     */
    record StringImageCodec() implements PayloadCodec<String[]> {
        @Override
        public Tag encode(String[] image) {
            ListTag slots = new ListTag();
            for (String value : image) {
                slots.add(StringTag.valueOf(value == null ? "" : value));
            }
            return slots;
        }

        @Override
        public String[] decode(Tag tag) {
            if (!(tag instanceof ListTag slots) || slots.size() != RimsArenaSnapshotStore.TOTAL_SLOTS) {
                return null;
            }
            String[] image = new String[RimsArenaSnapshotStore.TOTAL_SLOTS];
            for (int slot = 0; slot < image.length; slot++) {
                Tag element = slots.get(slot);
                image[slot] = element instanceof StringTag text ? text.value() : "";
            }
            return image;
        }
    }
}
