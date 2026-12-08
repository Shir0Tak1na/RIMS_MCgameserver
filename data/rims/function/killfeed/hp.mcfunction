# 每 tick 记录血量（×10 精度），掉血时归因给 last_attacker
execute store result score #hp rims_kf run data get entity @s Health 10
execute unless score @s kf_hp matches -2147483648.. run scoreboard players operation @s kf_hp = #hp rims_kf
execute if score #hp rims_kf < @s kf_hp run function rims:killfeed/damage
scoreboard players operation @s kf_hp = #hp rims_kf
