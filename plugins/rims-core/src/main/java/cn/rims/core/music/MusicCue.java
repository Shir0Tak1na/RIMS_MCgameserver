package cn.rims.core.music;

import java.util.List;

public enum MusicCue {
    LOBBY(0, List.of(
        "extrarims:music.aiobahn_81_velvet_wake",
        "extrarims:music.aiobahn_81_grim_wake",
        "extrarims:music.aiobahn_81_mad_wake",
        "extrarims:music.aiobahn_81_last_wake"
    )),
    PUBB_START(2, List.of("extrarims:music.aiobahn_81_welcome_shot")),
    PUBB_SHRINK(3, List.of(
        "extrarims:music.aiobahn_81_vice",
        "extrarims:music.aiobahn_81_reckoning"
    )),
    PUBB_FINAL(4, List.of(
        "extrarims:music.aiobahn_81_reckoning",
        "extrarims:music.aiobahn_81_omen"
    )),
    PUBB_DEATHMATCH(5, List.of("extrarims:music.aiobahn_81_black_mass_1")),
    SWON_START(2, List.of("extrarims:music.aiobahn_81_welcome_shot")),
    SWON_TRANSITION(3, List.of(
        "extrarims:music.aiobahn_81_omen",
        "extrarims:music.aiobahn_81_vice"
    )),
    BRIDGE_START(2, List.of("extrarims:music.aiobahn_81_vice"));

    private final int cueCode;
    private final List<String> tracks;

    MusicCue(int cueCode, List<String> tracks) {
        this.cueCode = cueCode;
        this.tracks = tracks;
    }

    public int cueCode() {
        return cueCode;
    }

    public List<String> tracks() {
        return tracks;
    }
}
