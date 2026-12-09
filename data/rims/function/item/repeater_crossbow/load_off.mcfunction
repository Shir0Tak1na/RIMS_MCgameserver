# 装填诸葛连弩（副手）
execute store result score #ar rims_ammo run clear @s minecraft:arrow 0
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run clear @s minecraft:arrow 1
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run scoreboard players set @s rims_ammo 32
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] if score #ar rims_ammo matches 1.. run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow/loaded
