# 装填诸葛连弩（主手）：消耗 1 支箭，背包没箭就保持空弩
execute store result score #ar rims_ammo run clear @s minecraft:arrow 0
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run clear @s minecraft:arrow 1
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run scoreboard players set @s rims_ammo 32
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
