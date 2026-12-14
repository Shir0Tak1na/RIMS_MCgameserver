# 空投标记烟花：每 6 秒补一发，直到标记被收掉（30 秒标记期）
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=cp_glow,limit=1] run return 0
execute store result storage pubb:loot_glow x int 1 run scoreboard players get bx drop_info
execute store result storage pubb:loot_glow z int 1 run scoreboard players get bz drop_info
# 起始高度抬高 2 格，避免烟花卡在地里
scoreboard players operation #gy drop_info = by drop_info
scoreboard players add #gy drop_info 3
execute store result storage pubb:loot_glow y int 1 run scoreboard players get #gy drop_info
function pubb:loot/glow_firework with storage pubb:loot_glow
schedule function pubb:loot/glow_firework_repeat 120t
