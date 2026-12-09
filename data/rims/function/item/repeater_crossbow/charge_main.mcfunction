# 主手每 tick 检查：拉取槽位物品，没装填且弹匣>=1 就补膛（不扣箭）
function rims:item/repeater_crossbow/get_slot
function rims:item/repeater_crossbow/pull with storage rims:rep
execute if data storage rims:rep item.components."minecraft:charged_projectiles"[0] run return 0
scoreboard players set #mag rims_ammo 0
execute if data storage rims:rep item.components."minecraft:custom_data".mag store result score #mag rims_ammo run data get storage rims:rep item.components."minecraft:custom_data".mag
execute if score #mag rims_ammo matches 1.. run data modify storage rims:rep item.components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
execute if score #mag rims_ammo matches 1.. run function rims:item/repeater_crossbow/push with storage rims:rep
execute if score #mag rims_ammo matches ..0 run function rims:item/repeater_crossbow/load_main
