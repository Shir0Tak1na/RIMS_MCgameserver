# cue 2 · 天弃之子游戏开始：welcome shot
# 发车会先换进 swon:arena，延迟 4t 再放，避开换维度清音
scoreboard players set music_cue rims_music 2
data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_welcome_shot"
data modify storage rims:music pending.id set from storage rims:music job.id
schedule function rims:music/play_pending 4t
