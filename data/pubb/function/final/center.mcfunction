# 计算终局圈心 = 世界边界中心，XZ 各 +0.5（与 pubb:zone/select_centre 同一套算法，保证落点在最终圈中心；DM 现为 3x3）
scoreboard players set #two safe_zone 2
scoreboard players operation #fx2 safe_zone = size_x safe_zone
scoreboard players operation #fx2 safe_zone *= #two safe_zone
scoreboard players add #fx2 safe_zone 1
scoreboard players operation #fz2 safe_zone = size_z safe_zone
scoreboard players operation #fz2 safe_zone *= #two safe_zone
scoreboard players add #fz2 safe_zone 1
execute store result storage pubb:final x double 0.5 run scoreboard players get #fx2 safe_zone
execute store result storage pubb:final z double 0.5 run scoreboard players get #fz2 safe_zone
