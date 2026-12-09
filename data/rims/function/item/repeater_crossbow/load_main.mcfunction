# 装填（主手）：消耗 1 支箭；弹匣数量写在物品自身 custom_data.mag（每把弩独立）
scoreboard players set #need rims_ammo 0
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] unless data entity @s SelectedItem.components."minecraft:charged_projectiles"[0] run scoreboard players set #need rims_ammo 1
execute if score #need rims_ammo matches 1 run scoreboard players set #ar rims_ammo 0
execute if score #need rims_ammo matches 1 store result score #ar rims_ammo run clear @s minecraft:arrow 0
execute if score #need rims_ammo matches 1 if score #ar rims_ammo matches 1.. run clear @s minecraft:arrow 1
execute if score #need rims_ammo matches 1 if score #ar rims_ammo matches 1.. run data modify entity @s SelectedItem.components."minecraft:custom_data".mag set value 32
execute if score #need rims_ammo matches 1 if score #ar rims_ammo matches 1.. run data modify entity @s SelectedItem.components."minecraft:charged_projectiles" set value [{id:"minecraft:arrow",count:1}]
