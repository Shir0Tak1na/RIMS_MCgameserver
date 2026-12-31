package io.github.shir0tak1na.rims.spike.rules;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Isolated RFM-009 alternative feasibility: instance-context behavior plus durable global rule arbitration. */
public final class RimsRuleSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm009-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final GameRule<Boolean> RULE = GameRules.KEEP_INVENTORY;
    private static final String RULE_ID = "keep_inventory";
    private static final String FILE_NAME = "rims-rfm009-arbiter.properties";
    private final GlobalRuleArbiter arbiter = new GlobalRuleArbiter(RULE_ID);
    private final Map<UUID, String> assignments = new LinkedHashMap<>();
    private volatile MinecraftServer server;

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::onStarted);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::allowDamage);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rimsrule")
                .executes(context -> help(context.getSource()))
                .then(literal("status").executes(context -> status(context.getSource())))
                .then(literal("acquire").then(argument("holder", IdentifierArgument.id()).then(literal("true").executes(context -> acquire(context.getSource(), IdentifierArgument.getId(context, "holder").toString(), true))).then(literal("false").executes(context -> acquire(context.getSource(), IdentifierArgument.getId(context, "holder").toString(), false)))))
                .then(literal("release").then(argument("holder", IdentifierArgument.id()).executes(context -> release(context.getSource(), IdentifierArgument.getId(context, "holder").toString()))))
                .then(literal("ack-drift").executes(context -> ackDrift(context.getSource())))
                .then(literal("assign").then(argument("player", EntityArgument.player()).then(literal("instance-alpha").executes(context -> assign(context.getSource(), EntityArgument.getPlayer(context, "player"), "instance-alpha"))).then(literal("instance-beta").executes(context -> assign(context.getSource(), EntityArgument.getPlayer(context, "player"), "instance-beta")))))));
    }

    private static boolean parseBool(String raw) { if ("true".equals(raw)) return true; if ("false".equals(raw)) return false; throw new IllegalArgumentException("EXPECTED_TRUE_OR_FALSE"); }
    private boolean value() { return server.getGameRules().get(RULE); }
    private void writeRule(boolean target) { server.getGameRules().set(RULE, target, server); server.saveEverything(false, true, true); }
    private Path file() { return server.getWorldPath(LevelResource.ROOT).resolve(FILE_NAME); }

    private void onStarted(MinecraftServer started) {
        this.server = started;
        LOGGER.info("RIMS009 runtime_started thread={} java={} rule={} actual={} gameruleClass={}", Thread.currentThread().getName(), Runtime.version(), RULE.getIdentifier(), value(), GameRules.class.getName());
        try {
            Optional<GlobalRuleArbiter.Snapshot> loaded = load();
            if (loaded.isEmpty()) { LOGGER.info("RIMS009 recovery record=none actual={}", value()); return; }
            GlobalRuleArbiter.Snapshot before = loaded.get(); boolean actual = value(); arbiter.installRestored(before);
            LOGGER.info("RIMS009 recovery_loaded rule={} original={} target={} holders={} persistedState={} actual={} thread={}", before.rule(), before.original(), before.target(), before.holders(), before.state(), actual, Thread.currentThread().getName());
            GlobalRuleArbiter.Action action = arbiter.recover(actual);
            if (action == GlobalRuleArbiter.Action.RESTORE_ORIGINAL) {
                boolean original = before.original(); writeRule(original); boolean after = value();
                LOGGER.info("RIMS009 recovery_action=restore_original actualBefore={} restoredValue={} actualAfter={} durable=true recordCleared={}", actual, original, after, !arbiter.hasRecord());
                if (after != original) throw new IllegalStateException("RESTORE_VERIFY_FAILED");
                delete();
            } else if (action == GlobalRuleArbiter.Action.CLEARED_ALREADY_ORIGINAL) { delete(); LOGGER.info("RIMS009 recovery_action=already_original actual={} preserved=true recordCleared=true", actual); }
            else if (action == GlobalRuleArbiter.Action.DRIFT_REPORTED) { save(arbiter.record()); LOGGER.warn("RIMS009 recovery_action=drift_reported actual={} original={} target={} preserved=true overwritten=false recordLocked=true", actual, before.original(), before.target()); }
            else LOGGER.info("RIMS009 recovery_action={} actual={}", action, actual);
        } catch (RuntimeException e) { LOGGER.error("RIMS009 recovery_failed error={} actual={} preserved=true", e.toString(), value()); }
    }

    private boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer player)) return true;
        String type = source.typeHolder().getRegisteredName(); if (!"minecraft:fall".equals(type)) return true;
        String instance = assignments.get(player.getUUID()); if (instance == null) return true;
        boolean allowed = !"instance-beta".equals(instance);
        LOGGER.info("RIMS009 behavior player={} instance={} behavior=fall_damage allowed={} amount={} sourceType={} globalFallDamageRule={} globalRuleStill={} thread={}", player.getScoreboardName(), instance, allowed, amount, type, server.getGameRules().get(GameRules.FALL_DAMAGE), value(), Thread.currentThread().getName());
        if (!allowed) LOGGER.info("RIMS009 behavior_cancel player={} instance={} reason=instance_policy globalGameruleUnchanged=true", player.getScoreboardName(), instance);
        return allowed;
    }

    private int assign(CommandSourceStack source, ServerPlayer player, String instance) {
        if (!permitted(source)) return 0;
        if (!instance.matches("[a-z0-9_-]{1,32}")) { source.sendFailure(Component.literal("[RIMS009] invalid instance")); return 0; }
        assignments.put(player.getUUID(), instance); LOGGER.info("RIMS009 assign player={} uuid={} instance={} policy={}", player.getScoreboardName(), player.getUUID(), instance, instance.equals("instance-beta") ? "deny_fall_damage" : "allow_fall_damage");
        source.sendSuccess(() -> Component.literal("[RIMS009] assigned " + player.getScoreboardName() + " -> " + instance), false); return 1;
    }

    private int acquire(CommandSourceStack source, String holder, boolean desired) {
        if (!permitted(source)) return 0;
        try { boolean actual = value(); GlobalRuleArbiter.Snapshot before = arbiter.record(); GlobalRuleArbiter.Action action = arbiter.acquire(holder, desired, actual);
            if (action == GlobalRuleArbiter.Action.APPLY_TARGET) { save(arbiter.record()); writeRule(desired); boolean after = value(); if (after != desired) throw new IllegalStateException("TARGET_WRITE_VERIFY_FAILED"); LOGGER.info("RIMS009 arbiter_acquire holder={} action={} original={} target={} actualBefore={} actualAfter={} holders={} persistedFirst=true ruleWrites=1", holder, action, arbiter.record().original(), desired, actual, after, arbiter.record().holders()); }
            else { if (arbiter.hasRecord() && (action == GlobalRuleArbiter.Action.SHARED || action == GlobalRuleArbiter.Action.DRIFT_REPORTED)) save(arbiter.record()); LOGGER.info("RIMS009 arbiter_acquire holder={} desired={} action={} actual={} holders={} ruleWrites=0", holder, desired, action, actual, arbiter.hasRecord() ? arbiter.record().holders() : Set.of()); }
            source.sendSuccess(() -> Component.literal("[RIMS009] acquire " + holder + " action=" + action + " actual=" + value()), false); return 1;
        } catch (RuntimeException e) { return fail(source, "acquire", e); }
    }

    private int release(CommandSourceStack source, String holder) {
        if (!permitted(source)) return 0;
        try { boolean actual = value(); GlobalRuleArbiter.Snapshot before = arbiter.record(); GlobalRuleArbiter.Action action = arbiter.release(holder, actual); int writes = 0;
            if (action == GlobalRuleArbiter.Action.RESTORE_ORIGINAL) { boolean original = before.original(); writeRule(original); writes = 1; boolean after = value(); if (after != original) throw new IllegalStateException("RESTORE_VERIFY_FAILED"); delete(); LOGGER.info("RIMS009 arbiter_release holder={} action={} actualBefore={} restoredOriginal={} actualAfter={} holders=[] recordCleared=true ruleWrites={}", holder, action, actual, original, after, writes); }
            else if (action == GlobalRuleArbiter.Action.CLEARED_ALREADY_ORIGINAL) { delete(); LOGGER.info("RIMS009 arbiter_release holder={} action={} actual={} recordCleared=true ruleWrites=0", holder, action, actual); }
            else { if (arbiter.hasRecord()) save(arbiter.record()); LOGGER.info("RIMS009 arbiter_release holder={} action={} actual={} holders={} recordCleared={} ruleWrites=0", holder, action, actual, arbiter.hasRecord() ? arbiter.record().holders() : Set.of(), !arbiter.hasRecord()); }
            source.sendSuccess(() -> Component.literal("[RIMS009] release " + holder + " action=" + action + " actual=" + value()), false); return 1;
        } catch (RuntimeException e) { return fail(source, "release", e); }
    }

    private int status(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try { boolean actual = value(); GlobalRuleArbiter.Action action = arbiter.inspect(actual); if (action == GlobalRuleArbiter.Action.DRIFT_REPORTED) { save(arbiter.record()); LOGGER.warn("RIMS009 drift_reported rule={} actual={} original={} target={} preserved=true overwritten=false recordLocked=true holders={} thread={}", RULE_ID, actual, arbiter.record().original(), arbiter.record().target(), arbiter.record().holders(), Thread.currentThread().getName()); }
            LOGGER.info("RIMS009 status rule={} actual={} record={} inspect={} behaviorAssignments={} globalFallDamageRule={}", RULE_ID, actual, arbiter.record(), action, assignments, server.getGameRules().get(GameRules.FALL_DAMAGE));
            source.sendSuccess(() -> Component.literal("[RIMS009] actual=" + actual + " record=" + arbiter.record() + " action=" + action), false); return 1;
        } catch (RuntimeException e) { return fail(source, "status", e); }
    }

    private int ackDrift(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try { boolean acked = arbiter.acknowledgeDrift(); boolean actual = value(); if (acked) delete(); LOGGER.info("RIMS009 ack_drift accepted={} actualValue={} preserved=true overwritten=false recordCleared={} ruleWrites=0", acked, actual, acked); source.sendSuccess(() -> Component.literal("[RIMS009] ack-drift accepted=" + acked + " actual=" + actual), false); return 1; } catch (RuntimeException e) { return fail(source, "ack-drift", e); }
    }

    private int help(CommandSourceStack source) { source.sendSuccess(() -> Component.literal("[RIMS009] /rimsrule status | acquire <holder> <true|false> | release <holder> | ack-drift | assign <player> <instance-alpha|instance-beta>"), false); return 1; }
    private static boolean permitted(CommandSourceStack source) { if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true; source.sendFailure(Component.literal("[RIMS009] Requires gamemaster permission (op level 2).")); return false; }
    private static int fail(CommandSourceStack source, String op, RuntimeException e) { LOGGER.error("RIMS009 error op={} type={} message={}", op, e.getClass().getSimpleName(), e.getMessage()); source.sendFailure(Component.literal("[RIMS009] " + op + " failed: " + e.getMessage())); return 0; }

    private void save(GlobalRuleArbiter.Snapshot s) {
        Path target = file(); Path temp = target.resolveSibling(FILE_NAME + ".tmp");
        String text = "version=1\nrule=" + s.rule() + "\noriginal=" + s.original() + "\ntarget=" + s.target() + "\nstate=" + s.state() + "\nholders=" + String.join(",", s.holders()) + "\n";
        try { Files.writeString(temp, text, StandardCharsets.UTF_8); try (FileChannel ch = FileChannel.open(temp, StandardOpenOption.WRITE)) { ch.force(true); } if (!text.equals(Files.readString(temp, StandardCharsets.UTF_8))) throw new IOException("TEMP_READBACK_MISMATCH"); Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); LOGGER.info("RIMS009 journal_saved rule={} original={} target={} state={} holders={} path={} durableBeforeMutation=true", s.rule(), s.original(), s.target(), s.state(), s.holders(), target.getFileName()); } catch (IOException e) { throw new IllegalStateException("JOURNAL_SAVE_FAILED", e); }
    }
    private Optional<GlobalRuleArbiter.Snapshot> load() {
        Path p = file(); if (!Files.isRegularFile(p)) return Optional.empty(); try { Map<String, String> kv = new LinkedHashMap<>(); for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) { int eq = line.indexOf('='); if (eq > 0) kv.put(line.substring(0, eq), line.substring(eq + 1)); } if (!"1".equals(kv.get("version")) || !RULE_ID.equals(kv.get("rule"))) throw new IllegalArgumentException("JOURNAL_HEADER_INVALID"); boolean original = parseBool(kv.getOrDefault("original", "")); boolean target = parseBool(kv.getOrDefault("target", "")); GlobalRuleArbiter.State state = GlobalRuleArbiter.State.valueOf(kv.getOrDefault("state", "")); Set<String> holders = new LinkedHashSet<>(); String raw = kv.getOrDefault("holders", ""); if (!raw.isBlank()) for (String h : raw.split(",")) holders.add(h); if (holders.isEmpty()) throw new IllegalArgumentException("JOURNAL_HOLDERS_INVALID"); return Optional.of(GlobalRuleArbiter.restored(RULE_ID, original, target, holders, state)); } catch (IOException | RuntimeException e) { throw new IllegalStateException("JOURNAL_LOAD_FAILED " + e.getMessage(), e); } }
    private void delete() { try { Files.deleteIfExists(file()); } catch (IOException e) { throw new IllegalStateException("JOURNAL_DELETE_FAILED", e); } }
}