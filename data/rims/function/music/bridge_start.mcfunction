# cue 2 · 战桥游戏开始：vice
# game/go 会先把人换进 bridge:arena，延迟 4t 再放，避开换维度清音
scoreboard players set music_cue rims_music 2
data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_vice"
data modify storage rims:music pending.id set from storage rims:music job.id
schedule function rims:music/play_pending 4t
