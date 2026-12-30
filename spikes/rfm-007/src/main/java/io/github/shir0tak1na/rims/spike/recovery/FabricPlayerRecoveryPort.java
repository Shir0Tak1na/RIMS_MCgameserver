package io.github.shir0tak1na.rims.spike.recovery;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Spike adapter: only allowlisted player fields cross the immutable byte[] persistence boundary. */
final class FabricPlayerRecoveryPort implements PlayerRecoveryPort {
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm007");
    private final MinecraftServer server;
    private final ServerPlayer player;

    FabricPlayerRecoveryPort(MinecraftServer server, ServerPlayer player) {
        this.server = Objects.requireNonNull(server, "server");
        this.player = Objects.requireNonNull(player, "player");
    }

    @Override public UUID playerId() { return player.getUUID(); }
    @Override public Object sessionToken() { return player.connection; }
    @Override public boolean isCurrentSession(Object token) {
        return token == player.connection && !player.hasDisconnected() && !player.isRemoved() && server.getPlayerList().getPlayer(player.getUUID()) == player;
    }
    @Override public String readMarker() { return player.getAttached(RimsRecoverySpikeMod.RECOVERY_MARKER); }
    @Override public void writeMarker(String marker) { player.setAttached(RimsRecoverySpikeMod.RECOVERY_MARKER, Objects.requireNonNull(marker, "marker")); }
    @Override public void clearMarker() { player.removeAttached(RimsRecoverySpikeMod.RECOVERY_MARKER); }

    @Override public byte[] captureState() throws Exception {
        requireServerThread();
        CompoundTag tag = livePlayerTag();
        List<String> dropped = SnapshotFieldPolicy.discarded(tag.keySet());
        for (String field : dropped) tag.remove(field);
        List<String> retained = SnapshotFieldPolicy.retained(tag.keySet());
        byte[] snapshot = encodeNbt(tag);
        LOGGER.info("RIMS_RECOVERY capture thread={} player={} bytes={} retainedFields={} droppedFields={} state=[{}] attachmentsStripped=true",
                Thread.currentThread().getName(), player.getScoreboardName(), snapshot.length, retained, dropped, describe(player));
        return snapshot;
    }

    @Override public void applyState(byte[] snapshot) throws Exception {
        apply(snapshot, false, "");
    }

    @Override public boolean isOriginalTargetAvailable(byte[] snapshot) {
        requireServerThread();
        try {
            var dimension = readSnapshot(snapshot).getString("Dimension");
            if (dimension.isEmpty()) return false;
            Identifier id = Identifier.tryParse(dimension.get());
            if (id == null) return false;
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
            boolean available = server.getLevel(key) != null;
            if (!available) LOGGER.warn("RIMS_RECOVERY target_unavailable player={} dimension={}", player.getScoreboardName(), dimension.get());
            return available;
        } catch (Exception unreadable) {
            LOGGER.warn("RIMS_RECOVERY target_uncheckable player={} error={}", player.getScoreboardName(), unreadable.toString());
            return false;
        }
    }

    @Override public void applySafeReturn(byte[] snapshot, String reason) throws Exception {
        apply(snapshot, true, reason);
    }

    /** Overlay only owned saved fields onto a copy of the live NBT so unowned state is never reset by player.load. */
    private void apply(byte[] snapshot, boolean safeReturn, String reason) throws Exception {
        requireServerThread();
        Objects.requireNonNull(snapshot, "snapshot");
        CompoundTag saved = readSnapshot(snapshot);
        for (String field : SnapshotFieldPolicy.discarded(saved.keySet())) saved.remove(field);
        CompoundTag merged = livePlayerTag();
        for (String field : SnapshotFieldPolicy.OWNED_FIELDS) {
            if (safeReturn && SnapshotFieldPolicy.SAFE_RETURN_DROPPED_FIELDS.contains(field)) continue;
            if (saved.contains(field)) merged.put(field, saved.get(field).copy());
            else merged.remove(field);
        }
        LOGGER.info("RIMS_RECOVERY {}_before thread={} player={} owned={} dropped={} keptLocation={} reason={} marker={} state=[{}]",
                safeReturn ? "safe_return" : "apply", Thread.currentThread().getName(), player.getScoreboardName(),
                SnapshotFieldPolicy.retained(saved.keySet()), SnapshotFieldPolicy.discarded(readSnapshot(snapshot).keySet()),
                safeReturn, reason, readMarker(), describe(player));
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        player.load(TagValueInput.create(problems, server.registryAccess(), merged));
        if (problems.hasErrors()) throw new IOException("player restore reported errors: " + problems.getReport());
        if (problems.hasAnyProblems()) LOGGER.warn("RIMS_RECOVERY apply_warnings report={}", problems.getReport());
        syncClientState();
        LOGGER.info("RIMS_RECOVERY {}_after thread={} player={} marker={} state=[{}]", safeReturn ? "safe_return" : "apply",
                Thread.currentThread().getName(), player.getScoreboardName(), readMarker(), describe(player));
    }

    private CompoundTag livePlayerTag() throws IOException {
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        TagValueOutput output = TagValueOutput.createWithContext(problems, server.registryAccess());
        player.saveWithoutId(output);
        if (problems.hasErrors()) throw new IOException("player capture reported errors: " + problems.getReport());
        if (problems.hasAnyProblems()) LOGGER.warn("RIMS_RECOVERY capture_warnings report={}", problems.getReport());
        CompoundTag tag = output.buildResult();
        tag.remove(AttachmentTarget.NBT_ATTACHMENT_KEY);
        return tag;
    }

    private static byte[] encodeNbt(CompoundTag tag) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream data = new DataOutputStream(bytes)) { NbtIo.write(tag, data); }
        byte[] snapshot = bytes.toByteArray();
        if (snapshot.length > RecoveryRecord.MAX_PAYLOAD_BYTES) throw new IOException("player snapshot exceeds payload bound: " + snapshot.length);
        return snapshot;
    }

    private static CompoundTag readSnapshot(byte[] snapshot) throws IOException {
        if (snapshot == null) throw new IOException("missing player snapshot");
        if (snapshot.length > RecoveryRecord.MAX_PAYLOAD_BYTES) throw new IOException("player snapshot exceeds payload bound");
        CompoundTag tag;
        try (DataInputStream data = new DataInputStream(new ByteArrayInputStream(snapshot))) {
            tag = NbtIo.read(data, NbtAccounter.create(RecoveryRecord.MAX_PAYLOAD_BYTES + 65_536L));
        }
        if (tag == null) throw new IOException("empty player snapshot NBT");
        tag.remove(AttachmentTarget.NBT_ATTACHMENT_KEY);
        return tag;
    }

    /** Deliberate visible mutation for the experiment: replace inventory kit, alter XP and health. */
    @Override public void armMutation() throws Exception {
        requireServerThread();
        LOGGER.info("RIMS_RECOVERY mutate_before state=[{}]", describe(player));
        var inventory = player.getInventory();
        inventory.clearContent();
        ItemStack probe = new ItemStack(Items.DIAMOND, 3);
        probe.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS Recovery Mutation Probe"));
        inventory.setItem(0, probe);
        inventory.setChanged();
        player.setExperienceLevels(player.experienceLevel + 111);
        player.setExperiencePoints(player.totalExperience + 123);
        player.setHealth(Math.max(1.0f, player.getHealth() - 3.0f));
        syncClientState();
        LOGGER.info("RIMS_RECOVERY mutate_after state=[{}]", describe(player));
    }

    @Override public void saveNow() throws Exception {
        requireServerThread();
        LOGGER.info("RIMS_RECOVERY save_all_begin player={}", player.getScoreboardName());
        boolean saved = server.saveEverything(false, true, true);
        if (!saved) throw new IOException("MinecraftServer.saveEverything returned false");
        LOGGER.info("RIMS_RECOVERY save_all_done player={}", player.getScoreboardName());
    }

    @Override public void blockJoin(String reason) {
        LOGGER.error("RIMS_RECOVERY join_blocked player={} reason={}", player.getScoreboardName(), reason);
        player.connection.disconnect(Component.literal(reason));
    }

    private void syncClientState() {
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) player.containerMenu.broadcastChanges();
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
    }

    private void requireServerThread() {
        if (!server.isSameThread()) throw new IllegalStateException("RFM-007 player state touched off the server thread");
    }

    static String describe(ServerPlayer player) {
        if (player == null) return "<none>";
        List<String> items = new ArrayList<>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) items.add(slot + ":" + stack.getCount() + "x" + stack.getHoverName().getString() + "[" + stack.getItem() + "]");
        }
        return "xpLevel=" + player.experienceLevel + ",xpTotal=" + player.totalExperience + ",xpProgress=" + player.experienceProgress
                + ",health=" + player.getHealth() + ",food=" + player.getFoodData().getFoodLevel() + ",items=" + items;
    }

    String summary() { requireServerThread(); return describe(player); }
}
