# 发射 RPG 火球：清除原版烟花，朝视线方向生成带爆炸的火球
execute at @s run kill @e[type=minecraft:firework_rocket,distance=..4]
function rims:item/firework_crossbow/rpg_aim
data modify storage generic:data arg.entity set value {id:"minecraft:fireball",nbt:{ExplosionPower:5,explosion_power:5}}
data modify storage generic:data arg.entity.nbt.Motion set from storage generic:data output.direction_vector
data modify storage generic:data arg.entity.nbt.power set from storage generic:data output.direction_vector
execute at @s anchored eyes positioned ^ ^ ^1 run function rims:util/summon/default with storage generic:data arg.entity
title @s actionbar {"text":"铁拳火箭筒 已发射！","color":"#ff9f43","bold":true}
