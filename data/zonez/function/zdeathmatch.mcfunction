# DEATHMATCH：边界从 5 → 1（1x1），60 秒压缩
scoreboard players set state rims_game 7
scoreboard players set #hud_src rims_game 7
scoreboard players set phasebare_time safe_zone 1200
bossbar set phase_bare max 1200
bossbar set phase_bare value 1200
bossbar set phase_bare color red
bossbar set phase_bare name {"text":"DEATHMATCH","color":"red","bold":true}
bossbar set phase_bare visible true
# 试炼之兆：终局给存活玩家加压力（60 秒，与缩圈同步结束）
effect give @a[tag=alive,gamemode=!spectator] minecraft:trial_omen 60 0 true
title @a subtitle {"text":"边界压缩至 1×1 · 试炼之兆","color":"dark_red"}
title @a title {"text":"DEATHMATCH","color":"red","bold":true}
function rims:border/bd5
worldborder set 1 1200t
schedule function zonez:zdeathmatch_shrink 1t