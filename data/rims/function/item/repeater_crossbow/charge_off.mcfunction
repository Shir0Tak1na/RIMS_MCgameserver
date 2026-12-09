# 副手：同上
scoreboard players set #mag rims_ammo 0
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag
execute if score #mag rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #mag rims_ammo matches ..0 run function rims:item/repeater_crossbow/load_off
