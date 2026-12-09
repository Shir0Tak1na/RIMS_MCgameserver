# 副手每 tick 检查：没装填且弹匣>=1 就补膛
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[0] run return 0
scoreboard players set #mag rims_ammo 0
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag
execute if score #mag rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #mag rims_ammo matches ..0 run function rims:item/repeater_crossbow/load_off
