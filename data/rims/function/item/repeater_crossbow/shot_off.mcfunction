# 副手开火：同上，副手槽位 -106b 直接原地改
scoreboard players set #mag rims_ammo 32
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag
execute if score #mag rims_ammo matches ..0 run scoreboard players set #mag rims_ammo 32
scoreboard players remove #mag rims_ammo 1
execute if score #mag rims_ammo matches ..0 run scoreboard players set #mag rims_ammo 0
execute store result storage rims:rep mag int 1 run scoreboard players get #mag rims_ammo
data modify entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".mag set from storage rims:rep mag
execute if score #mag rims_ammo matches 1.. run scoreboard players operation @s rims_ammo = #mag rims_ammo
execute if score #mag rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩 剩余 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32"}]}
execute if score #mag rims_ammo matches ..0 run title @s actionbar {"text":"诸葛连弩：弹匣已空。","color":"#ff5a5a"}
