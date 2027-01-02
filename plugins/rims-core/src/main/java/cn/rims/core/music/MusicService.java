package cn.rims.core.music;

import cn.rims.core.RimsCorePlugin;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 统一音乐播放服务（对应 rims:music）。
 * 使用资源包事件 extrarims:music.*，支持换维度延迟 4t 播放与精准停音。
 */
public final class MusicService {
    private static final Set<String> ALL_TRACKS = collectAllTracks();

    private final RimsCorePlugin core;
    private MusicCue currentCue;
    private String currentTrack;
    private BukkitTask pendingTask;

    public MusicService(RimsCorePlugin core) {
        this.core = core;
    }

    private static Set<String> collectAllTracks() {
        Set<String> set = new LinkedHashSet<>();
        for (MusicCue cue : MusicCue.values()) {
            set.addAll(cue.tracks());
        }
        return Set.copyOf(set);
    }

    public void playLobby() {
        playCue(MusicCue.LOBBY);
    }

    public void playCue(MusicCue cue) {
        stopAll();
        List<String> tracks = cue.tracks();
        if (cue == MusicCue.LOBBY) {
            List<String> custom = core.getConfig().getStringList("music.lobby-tracks");
            if (custom != null && !custom.isEmpty()) {
                tracks = custom;
            }
        }
        String track = tracks.get(ThreadLocalRandom.current().nextInt(tracks.size()));
        playTrackInternal(cue, track);
    }

    /**
     * 延迟播放（换维度后默认延迟 4 tick，避免客户端切换维度清音）。
     */
    public void playDelayed(MusicCue cue, long delayTicks) {
        cancelPending();
        pendingTask = Bukkit.getScheduler().runTaskLater(core, () -> {
            pendingTask = null;
            playCue(cue);
        }, Math.max(1L, delayTicks));
    }

    public void stopAll() {
        cancelPending();
        Sound.Source source = resolveSoundSource();
        for (Player player : Bukkit.getOnlinePlayers()) {
            for (String track : ALL_TRACKS) {
                player.stopSound(SoundStop.namedOnSource(Key.key(track), source));
            }
        }
        currentCue = null;
        currentTrack = null;
    }

    private void cancelPending() {
        if (pendingTask != null) {
            pendingTask.cancel();
            pendingTask = null;
        }
    }

    private void playTrackInternal(MusicCue cue, String track) {
        Sound sound = Sound.sound(Key.key(track), resolveSoundSource(), 1.0f, 1.0f);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(sound, Sound.Emitter.self());
        }
        this.currentCue = cue;
        this.currentTrack = track;
    }

    private Sound.Source resolveSoundSource() {
        String name = core.getConfig().getString("music.sound-source", "MUSIC").toUpperCase(Locale.ROOT);
        return switch (name) {
            case "MASTER" -> Sound.Source.MASTER;
            case "UI" -> Sound.Source.UI;
            case "RECORDS", "RECORD" -> Sound.Source.RECORD;
            default -> Sound.Source.MUSIC;
        };
    }

    public String statusSummary() {
        if (currentCue == null || currentTrack == null) {
            return "音乐：未在播放" + (pendingTask != null ? "（存在延迟待播曲目）" : "");
        }
        return "音乐：cue=" + currentCue.name() + " (" + currentCue.cueCode() + ") ｜ 曲目=" + currentTrack;
    }
}
