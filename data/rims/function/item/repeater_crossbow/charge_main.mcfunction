# 主手：以物品 mag 为准补膛；mag 为 0 时才真正装填（消耗 1 支箭）
scoreboard players set #mag rims_ammo 0
execute if data entity @s SelectedItem.components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s SelectedItem.components."minecraft:custom_data".mag
execute if score #mag rims_ammo matches 1.. run data modify entity @s SelectedItem.components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #mag rims_ammo matches ..0 run function rims:item/repeater_crossbow/load_main
