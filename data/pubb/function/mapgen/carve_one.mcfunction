# 单格挖洞标记：坐标钳制到场地 -120..119，Y 固定 65..97（基岩在 -64，64 是水面，都不动）
execute store result score #px mapgen run data get entity @s Pos[0]
execute store result score #pz mapgen run data get entity @s Pos[2]
# 标记整个落在场地外就不挖
execute unless score #px mapgen matches -120..119 run return 0
execute unless score #pz mapgen matches -120..119 run return 0

scoreboard players operation #x2 mapgen = #px mapgen
scoreboard players operation #z2 mapgen = #pz mapgen
scoreboard players add #x2 mapgen 47
scoreboard players add #z2 mapgen 47

# 场地右边界是 119：超过才压回 119（旧场地右边界是 0，迁移时这两行没跟着改）
execute if score #x2 mapgen matches 120.. run scoreboard players set #x2 mapgen 119
execute if score #z2 mapgen matches 120.. run scoreboard players set #z2 mapgen 119

execute store result storage pubb:mapgen carve.x1 int 1 run scoreboard players get #px mapgen
execute store result storage pubb:mapgen carve.z1 int 1 run scoreboard players get #pz mapgen
execute store result storage pubb:mapgen carve.x2 int 1 run scoreboard players get #x2 mapgen
execute store result storage pubb:mapgen carve.z2 int 1 run scoreboard players get #z2 mapgen
function pubb:mapgen/carve_fill with storage pubb:mapgen carve
