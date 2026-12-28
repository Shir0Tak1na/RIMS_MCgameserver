# 停掉本系统可能放过的全部曲目（按 id 精确停，不动原版音乐）
# 声道必须与播放入口一致（music），否则 stopsound 匹配不到
stopsound @a music extrarims:music.aiobahn_81_velvet_wake
stopsound @a music extrarims:music.aiobahn_81_grim_wake
stopsound @a music extrarims:music.aiobahn_81_mad_wake
stopsound @a music extrarims:music.aiobahn_81_last_wake
stopsound @a music extrarims:music.aiobahn_81_welcome_shot
stopsound @a music extrarims:music.aiobahn_81_vice
stopsound @a music extrarims:music.aiobahn_81_reckoning
stopsound @a music extrarims:music.aiobahn_81_omen
stopsound @a music extrarims:music.aiobahn_81_black_mass_1
scoreboard players set music_playing rims_music 0
# 停歌同时撤销尚未到点的延迟播放，避免 stop 后 4t 又被 pending 重新起歌。
schedule clear rims:music/play_pending
data remove storage rims:music pending.id
