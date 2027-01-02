package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;

/**
 * Pure formatting of the {@code /pubbgame} feedback and of the round-decision log line, split out so
 * the operator-visible wording is locked by a plain unit test instead of a command invocation.
 *
 * <p>Every method returns one complete chat line including the {@code [RIMS] } prefix; the command
 * sends them verbatim.</p>
 */
final class RimsMatchFormat {
    private static final String PREFIX = "[RIMS] ";

    /** Prefix of the public round announcements; the legacy {@code tellraw} used {@code [PUBB]}. */
    private static final String PUBB_PREFIX = "[PUBB] ";

    private RimsMatchFormat() {
    }

    /**
     * {@code /pubbgame status}: state, timer, participants, survivors, eliminations, the most recent
     * elimination and the last decided outcome.
     *
     * @param state current match state
     * @param timer ticks spent in that state
     * @param players registered participants, the legacy {@code #match_players}
     * @param alive participants still alive, the legacy {@code alive}
     * @param eliminated participants eliminated in this round, {@code players - alive}
     * @param recent participant eliminated most recently, empty when nobody was eliminated yet
     * @param last last decided outcome of this server run, empty until a round was decided
     */
    static String statusLine(MatchState state, long timer, int players, int alive, int eliminated,
            Optional<String> recent, Optional<RimsMatchOffice.Result> last) {
        return PREFIX + "pubbgame status: state=" + RimsFlowFormat.stateLabel(state)
                + " timer=" + timer + " players=" + players + " alive=" + alive
                + " eliminated=" + eliminated + " recent=" + recentLabel(recent)
                + " last=" + outcomeLabel(last);
    }

    /**
     * The second {@code /pubbgame status} line: whether the arena dimension is loaded and how many
     * registered participants are standing in it right now.
     *
     * <p>Kept as its own line instead of being appended to {@link #statusLine}: the round counters and
     * the world diagnostics answer different questions, and an operator reading the two replies wants
     * both verbatim.</p>
     *
     * @param arenaLoaded whether {@code rims:arena} resolved to a loaded level
     * @param arenaPlayers registered participants currently inside the arena
     */
    static String arenaStatusLine(boolean arenaLoaded, int arenaPlayers) {
        return PREFIX + "pubbgame arena: arena=" + (arenaLoaded ? "loaded" : "missing")
                + " arenaPlayers=" + arenaPlayers;
    }

    /**
     * The third {@code /pubbgame status} line: the most recent arena clean-up of this server run.
     *
     * <p>{@code arenaReset=<entitiesRemoved>/<blocksRestored> @tick=<tick>} is the same shape the
     * {@code /pubbgame stop} feedback uses, so an operator reading the log and chat sees the two
     * counters in one place. Before the first reset - and right after a server start - the value is
     * {@code arenaReset=none} instead of a fabricated zero, because no reset has run yet.</p>
     *
     * @param report the last clean-up of this server run, {@code null} before the first one
     */
    static String arenaResetLine(ResetReport report) {
        String detail = report == null
                ? "none"
                : report.entitiesRemoved() + "/" + report.blocksRestored() + " @tick=" + report.tick();
        return PREFIX + "pubbgame arenaReset=" + detail;
    }

    /** The most recently eliminated participant, or {@code none}. */
    static String recentLabel(Optional<String> recent) {
        if (recent == null || recent.isEmpty()) {
            return "none";
        }
        return recent.get();
    }

    /** {@code VICTORY winner=<id>}, {@code DRAW} or {@code none}. */
    static String outcomeLabel(Optional<RimsMatchOffice.Result> last) {
        if (last == null || last.isEmpty()) {
            return "none";
        }
        RimsMatchOffice.Result result = last.get();
        Optional<String> winner = result.winner();
        return winner.isEmpty()
                ? result.outcome().name()
                : result.outcome().name() + " winner=" + winner.get();
    }

    /** Feedback of {@code /pubbgame join}. */
    static String joined(String id, int players) {
        return PREFIX + "已加入对局：" + id + "；当前参赛 " + players + " 人";
    }

    /** Feedback of {@code /pubbgame leave}. */
    static String left(String id, int players) {
        return PREFIX + "已退出对局：" + id + "；当前参赛 " + players + " 人";
    }

    /** Feedback of {@code /pubbgame leave} for an id that was not registered. */
    static String notInRoster(String id, int players) {
        return PREFIX + "你不在参赛名单中：" + id + "；当前参赛 " + players + " 人";
    }

    /**
     * Feedback of {@code /pubbgame leave} during a running round, where the leave became an
     * elimination.
     *
     * <p>The wording states the rule instead of only the result: the player asked to leave, so the
     * reply has to say why they are now a spectator.</p>
     */
    static String leftAsEliminated(String id, int alive) {
        return PREFIX + "赛中退出视为淘汰：" + id + "；存活 " + alive + " 人";
    }

    /** Feedback of {@code /pubbgame leave} for a participant the round already eliminated. */
    static String alreadyEliminated(String id, int alive) {
        return PREFIX + "你已被淘汰，无需重复退出：" + id + "；存活 " + alive + " 人";
    }

    /**
     * Feedback of a rejected {@code /pubbgame join}: sign-up is closed once the fight started.
     *
     * <p>The wording names the phases that do accept a sign-up, because the player has no other way
     * to learn the rule.</p>
     */
    static String joinClosed(MatchState state) {
        return PREFIX + "对局已经开始（" + RimsFlowFormat.stateLabel(state)
                + "），只有 IDLE / AIRDROP 阶段可以报名；请等待下一局";
    }

    /** Feedback of a rejected {@code /pubbgame join} for a participant the round eliminated. */
    static String joinEliminated(String id, int alive) {
        return PREFIX + "你已被本局淘汰，不能重新报名：" + id + "；存活 " + alive + " 人";
    }

    /**
     * Feedback of a rejected {@code /pubbgame join} because an interrupted restore still owns the
     * participant's pre-arena state.
     */
    static String joinRestorePending(String id, RimsArenaRestore.Outcome outcome) {
        return PREFIX + "你的进场前状态尚未恢复（" + outcome + "），暂时不能加入：" + id
                + "；请稍后重试，或让管理员执行 /pubbgame stop";
    }

    /** Feedback of {@code /pubbgame border*}: the ring was pushed to the arena world border. */
    static String borderSet(int tier, int size) {
        return PREFIX + "世界边界已设为第 " + tier + " 阶：边长 " + size + " 格（仅 rims:arena）";
    }

    /** Feedback of {@code /pubbgame zone}: the ring timeline started. */
    static String zoneStarted(long seed) {
        return PREFIX + "毒圈已开始：seed=" + seed + "（准备 200 tick 后进入第 1 阶缩圈）";
    }

    /** Feedback of {@code /pubbgame trap*}. */
    static String trapPlaced(String itemId) {
        return PREFIX + "已放置 " + itemId + "（20 tick 后武装）";
    }

    /** Feedback of {@code /pubbgame rocket*}. */
    static String rocketFired(String itemId) {
        return PREFIX + "已发射 " + itemId;
    }

    /** Feedback of {@code /pubbgame rocket*} when the caller is not a player. */
    static String rocketNeedsPlayer() {
        return PREFIX + "火箭筒只能由玩家执行（需要朝向）。";
    }

    /** Feedback of {@code /pubbgame bomb}. */
    static String bombPlanned(boolean planned) {
        return PREFIX + (planned ? "轰炸区已排程（圈够大，等待随机延迟后报时）。"
                : "圈已不大于 24 格，轰炸区不会启用。");
    }

    /** Feedback of {@code /pubbgame final}. */
    static String finalStarted() {
        return PREFIX + "终局空投已开始：全图投放，间隔从 160 tick 递减至 20 tick。";
    }

    /** Feedback of {@code /pubbgame zonestop}. */
    static String zoneStopped(boolean stopped) {
        return PREFIX + (stopped ? "毒圈已停止。" : "当前没有毒圈在跑。");
    }

    /** Feedback of {@code /pubbgame ring*}: the particle ring was drawn once. */
    static String ringDrawn(int tier, int size, int receivers, int particles) {
        if (receivers == 0) {
            return PREFIX + "第 " + tier + " 阶毒圈：边长 " + size + " 格（粒子按玩家裁剪发送，"
                    + "当前无玩家在场内，本次未发送）";
        }
        return PREFIX + "第 " + tier + " 阶毒圈已用粒子画出：边长 " + size + " 格，"
                + receivers + " 名玩家，裁剪后 " + particles + " 个粒子点";
    }

    /** Feedback of {@code /pubbgame borderreset}. */
    static String borderReset() {
        return PREFIX + "世界边界已恢复默认（仅 rims:arena）";
    }

    /** Feedback of {@code /pubbgame loot} and {@code /lootall}: the container that was placed. */
    static String lootPlaced(String describe) {
        return PREFIX + "已放置物资箱：" + describe;
    }

    /** Feedback of {@code /pubbgame map}: the build started, with the seed that decides its plan. */
    static String mapStarted(long seed) {
        return PREFIX + "建图开始：seed=" + seed + "（清空 225 柱 → 25 格放置 → 挖空，按 tick 推进）";
    }

    /** Feedback of {@code /pubbgame map <seed>} when the seed is not a number. */
    static String mapSeedInvalid(String rawSeed) {
        return PREFIX + "建图失败：seed 必须是整数，收到 \"" + rawSeed + "\"。";
    }

    /** Feedback of {@code /pubbgame map} when the arena is not loaded. */
    static String mapArenaMissing() {
        return PREFIX + "建图失败：" + RimsArenaPlacement.ARENA_DIMENSION_ID + " 未加载。";
    }

    /** {@code /pubbgame mapstatus}: the counters line of the current build. */
    static String mapStatus(String status) {
        return PREFIX + status;
    }

    /** Feedback of {@code /pubbgame mapcancel}. */
    static String mapCancelled(boolean cancelled) {
        return PREFIX + (cancelled ? "建图已取消。" : "当前没有建图任务。");
    }

    /**
     * Feedback of a refused {@code /pubbgame go}: the ready check did not pass, so the round did not
     * start and the participants that were already moved have been put back.
     */
    static String readyCheckFailed(String failList) {
        return PREFIX + "开局就绪检查未通过，没有进入对局：" + failList
                + "（离线或未能送入 arena；已把已送入的参与者送回原状态）";
    }

    /** Feedback of a rejected {@code /pubbgame start}. */
    static String startRejected(String reason) {
        return PREFIX + "无法开始对局：" + reason;
    }

    /** Feedback of a rejected {@code /pubbgame go}. */
    static String runningRejected(String reason) {
        return PREFIX + "无法进入对局：" + reason;
    }

    /** Feedback of an accepted round transition, for example {@code 对局开始：IDLE(0) -> AIRDROP(3)}. */
    static String transitioned(String action, MatchState from, MatchState to) {
        return PREFIX + action + "：" + RimsFlowFormat.stateLabel(from) + " -> "
                + RimsFlowFormat.stateLabel(to);
    }

    /** Feedback of {@code /pubbgame stop}: the roster is gone and the flow is back to idle. */
    static String stopped(int clearedPlayers) {
        return PREFIX + "对局已停止：参赛名单清空 " + clearedPlayers + " 人；state="
                + RimsFlowFormat.stateLabel(MatchState.IDLE);
    }

    /**
     * Announcement of one death-caused elimination, broadcast to every player.
     *
     * <p>Keeps the legacy {@code [PUBB]} prefix and wording instead of the operator {@code [RIMS]}
     * feedback, because this line is public round chat, not a command reply.</p>
     */
    static String eliminationBroadcast(String id) {
        return PUBB_PREFIX + id + " 被淘汰";
    }

    /** Feedback of {@code /pubbgame eliminate} when the participant was alive. */
    static String eliminated(String id, int alive) {
        return PREFIX + "已淘汰 " + id + "；存活 " + alive + " 人";
    }

    /**
     * Feedback of {@code /pubbgame eliminate} for a participant without an online player: the roster
     * was updated, but nothing was announced, because there was nobody to switch, move or tell.
     */
    static String eliminatedOffline(String id, int alive) {
        return PREFIX + "已淘汰 " + id + "（离线，仅更新名单）；存活 " + alive + " 人";
    }

    /** Feedback of {@code /pubbgame eliminate} for an id that is not a surviving participant. */
    static String eliminateRejected(String id) {
        return PREFIX + "无法淘汰 " + id + "：不在参赛名单中或已被淘汰";
    }

    /** Feedback of a player-only subcommand executed by a non-player source. */
    static String notPlayer() {
        return PREFIX + "/pubbgame join 与 /pubbgame leave 只能由玩家执行。";
    }

    /** Feedback of an operator subcommand executed without gamemaster permission. */
    static String permissionDenied(String action) {
        return PREFIX + "/pubbgame " + action
                + " requires gamemaster command permission (op level 2).";
    }

    /** Log line emitted on the tick the roster decided the round. */
    static String outcomeLogLine(RimsMatchOffice.Result result) {
        return PREFIX + "match decided: " + outcomeLabel(Optional.of(result)) + "; state="
                + RimsFlowFormat.stateLabel(MatchState.SETTLE);
    }
}
