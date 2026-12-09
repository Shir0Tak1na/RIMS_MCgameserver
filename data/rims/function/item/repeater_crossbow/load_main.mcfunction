# 装填（主手）：消耗 1 支箭；弹匣写在物品自身 custom_data.mag
function rims:item/repeater_crossbow/get_slot
function rims:item/repeater_crossbow/pull with storage rims:rep
scoreboard players set #ar rims_ammo 0
execute store result score #ar rims_ammo run clear @s minecraft:arrow 0
execute if score #ar rims_ammo matches 1.. run clear @s minecraft:arrow 1
execute if score #ar rims_ammo matches 1.. run data modify storage rims:rep item.components."minecraft:custom_data".mag set value 32
execute if score #ar rims_ammo matches 1.. run data modify storage rims:rep item.components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #ar rims_ammo matches 1.. run function rims:item/repeater_crossbow/push with storage rims:rep
