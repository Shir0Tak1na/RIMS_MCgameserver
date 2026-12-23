# cue 2 · PUBB 游戏开始：welcome shot
# 入场要换维度（drop/launch 或地面撒点），客户端换维度会清音，延迟 4t 再放
scoreboard players set music_cue rims_music 2
data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_welcome_shot"
data modify storage rims:music pending.id set from storage rims:music job.id
schedule function rims:music/play_pending 4t
