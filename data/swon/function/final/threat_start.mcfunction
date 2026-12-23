# 终局威胁：从圈心上方持续投放，间隔 8 秒线性加速到 1 秒
scoreboard players set #threat_elapsed swon_tmp 0
scoreboard players set #threat_interval swon_tmp 160
scoreboard players set #threat_160 swon_tmp 160
scoreboard players set #threat_140 swon_tmp 140
scoreboard players set #threat_1200 swon_tmp 1200
schedule clear swon:final/threat_tick
schedule clear swon:final/drop
execute store result storage swon:final t int 1 run scoreboard players get #threat_interval swon_tmp
function swon:final/schedule_drop with storage swon:final
schedule function swon:final/threat_tick 1t
