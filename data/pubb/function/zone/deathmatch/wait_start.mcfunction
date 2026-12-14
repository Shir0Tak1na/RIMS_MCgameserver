# final stage 结束后：先等 3 分钟（180s / 3600t），再进入 DEATHMATCH
scoreboard players set #hud_src rims_game 7
scoreboard players set phasebare_time safe_zone 3600
bossbar set phase_bare max 3600
bossbar set phase_bare value 3600
bossbar set phase_bare color red
bossbar set phase_bare name {"text":"DEATHMATCH IN 3:00","color":"red","bold":true}
bossbar set phase_bare visible true
title @a actionbar {"text":"3 分钟后进入 DEATHMATCH","color":"red"}
schedule function pubb:zone/deathmatch/wait 1t
