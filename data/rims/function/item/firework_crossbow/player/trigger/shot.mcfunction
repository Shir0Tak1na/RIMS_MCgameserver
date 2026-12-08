advancement revoke @s only rims:player/shot_firework_crossbow
# 用 clear 0 计数：背包里有没有烟花火箭（不消耗）
execute store result score #fw rims_ammo run clear @s minecraft:firework_rocket 0
execute if score #fw rims_ammo matches 1.. run function rims:item/firework_crossbow/reload
execute if score #fw rims_ammo matches 0 run function rims:item/firework_crossbow/empty
