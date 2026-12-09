# 副手诸葛连弩开火：同上
scoreboard players set #mag rims_ammo 0
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag
scoreboard players remove #mag rims_ammo 1
execute store result storage rims:repeater mag int 1 run scoreboard players get #mag rims_ammo
execute if score #mag rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag set from storage rims:repeater mag
execute if score #mag rims_ammo matches 1.. run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #mag rims_ammo matches 1.. run scoreboard players operation @s rims_ammo = #mag rims_ammo
execute if score #mag rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩 剩余 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32"}]}
execute if score #mag rims_ammo matches ..0 run data modify entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag set value 0
execute if score #mag rims_ammo matches ..0 run title @s actionbar {"text":"诸葛连弩：弹匣已空。","color":"#ff5a5a"}
