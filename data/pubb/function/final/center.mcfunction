# 终局中心 = 最后一次普通阶段锁定的 final_center（方块坐标 c，实际中心 c+0.5）
scoreboard players set #two safe_zone 2
execute store result score #fx2 safe_zone run data get storage pubb:zone/area final_center.x 1
execute store result score #fz2 safe_zone run data get storage pubb:zone/area final_center.z 1
scoreboard players operation #fx2 safe_zone *= #two safe_zone
scoreboard players add #fx2 safe_zone 1
scoreboard players operation #fz2 safe_zone *= #two safe_zone
scoreboard players add #fz2 safe_zone 1
execute store result storage pubb:final x double 0.5 run scoreboard players get #fx2 safe_zone
execute store result storage pubb:final z double 0.5 run scoreboard players get #fz2 safe_zone
