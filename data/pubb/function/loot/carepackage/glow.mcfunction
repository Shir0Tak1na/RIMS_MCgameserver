# 落地后的红色发光标记：隐形盔甲架，挂在 cp_red 队伍上
# 位置与箱子完全一致：整数方块坐标 bx/by/bz，居中偏移交给宏里的 .5
execute store result storage pubb:loot_glow x int 1 run scoreboard players get bx drop_info
execute store result storage pubb:loot_glow y int 1 run scoreboard players get by drop_info
execute store result storage pubb:loot_glow z int 1 run scoreboard players get bz drop_info
function pubb:loot/glow_summon with storage pubb:loot_glow
execute in pubb:arena run team join cp_red @e[type=armor_stand,tag=cp_glow]
# 标记烟花（飞行时间 2；大型球状 + 爆裂；拖尾 + 闪烁），每 6 秒补一发
# 起始高度抬高 2 格，避免烟花卡在地里
scoreboard players operation #gy drop_info = by drop_info
scoreboard players add #gy drop_info 3
execute store result storage pubb:loot_glow y int 1 run scoreboard players get #gy drop_info
function pubb:loot/glow_firework with storage pubb:loot_glow
schedule function pubb:loot/glow_firework_repeat 120t
# 空投落地后 15~30 秒触发一次轰炸区
function pubb:bomb/from_drop
