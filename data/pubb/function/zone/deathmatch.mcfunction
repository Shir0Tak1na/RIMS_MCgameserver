# DEATHMATCH：边界从 7 → 3（3x3），60 秒压缩
scoreboard players set state rims_game 7
scoreboard players set #hud_src rims_game 7
scoreboard players set phasebare_time safe_zone 1200
bossbar set phase_bare max 1200
bossbar set phase_bare value 1200
bossbar set phase_bare color red
bossbar set phase_bare name {"text":"DEATHMATCH","color":"red","bold":true}
bossbar set phase_bare visible true
# 终局空投：去掉试炼之兆，改为在最终圈中心从空中随机投放物资与威胁
function pubb:final/start
title @a subtitle {"text":"边界压缩至 3×3 · 终局空投","color":"dark_red"}
title @a title {"text":"DEATHMATCH","color":"red","bold":true}
function pubb:border/bd5
execute in pubb:arena run worldborder set 3 1200t
schedule function pubb:zone/deathmatch/shrink 1t
# cue 5：Deathmatch 开始
function rims:music/pubg_deathmatch