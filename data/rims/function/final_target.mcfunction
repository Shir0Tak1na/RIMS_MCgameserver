# 终局 3x3 DM 内的随机落点：以圈心为中心，X/Z 各随机 -1..1（共 9 个格子）
function rims:final_center
execute store result score #fox safe_zone run random value -1..1
execute store result score #foz safe_zone run random value -1..1
scoreboard players operation #fox safe_zone *= #two safe_zone
scoreboard players operation #foz safe_zone *= #two safe_zone
scoreboard players operation #fx2 safe_zone += #fox safe_zone
scoreboard players operation #fz2 safe_zone += #foz safe_zone
execute store result storage rims:final x double 0.5 run scoreboard players get #fx2 safe_zone
execute store result storage rims:final z double 0.5 run scoreboard players get #fz2 safe_zone
