# 终局全地图随机落点：x/z 各在 -120..119 的 240×240 个方块中均匀抽取，转成方块中心坐标
scoreboard players set #two safe_zone 2
execute store result score #fx2 safe_zone run random value -120..119
execute store result score #fz2 safe_zone run random value -120..119
scoreboard players operation #fx2 safe_zone *= #two safe_zone
scoreboard players operation #fz2 safe_zone *= #two safe_zone
scoreboard players add #fx2 safe_zone 1
scoreboard players add #fz2 safe_zone 1
execute store result storage pubb:final x double 0.5 run scoreboard players get #fx2 safe_zone
execute store result storage pubb:final z double 0.5 run scoreboard players get #fz2 safe_zone
