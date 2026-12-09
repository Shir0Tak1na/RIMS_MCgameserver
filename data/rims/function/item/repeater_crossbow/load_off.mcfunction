# 装填（副手）：副手槽位固定 -106b，直接原地改
scoreboard players set #ar rims_ammo 0
execute store result score #ar rims_ammo run clear @s minecraft:arrow 0
execute if score #ar rims_ammo matches 1.. run clear @s minecraft:arrow 1
execute if score #ar rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag set value 32
execute if score #ar rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
