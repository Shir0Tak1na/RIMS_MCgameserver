# DEATHMATCH：第五次普通缩圈（→11）完成后先等180秒，再切state7并用60秒同中心缩到0×0
scoreboard players set state rims_game 7
scoreboard players set #hud_src rims_game 7
scoreboard players set phasebare_time safe_zone 1200
bossbar set phase_bare max 1200
bossbar set phase_bare value 1200
bossbar set phase_bare name {"text":"DEATHMATCH","color":"red","bold":true}
bossbar set phase_bare visible true
bossbar set phase_bare style progress
bossbar set phase_bare color red
bossbar set phase_bare players @a
# 终局空投：从最高建筑高度+1的最终中心标记；落点为全地图随机，清柱范围仍为最终中心±2（5×5）
function pubb:final/start
title @a subtitle {"text":"边界压缩至 0×0 · 终局空投","color":"dark_red"}
title @a title {"text":"DEATHMATCH","color":"red","bold":true}
# 提交 DM 计划：tier=6 固定目标0×0、中心=final_center，时长1200t
function pubb:zone/shrink/start
schedule function pubb:zone/deathmatch/shrink 1t
# cue 5：Deathmatch 开始
function rims:music/pubg_deathmatch
