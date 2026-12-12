execute store result score #hp_now rims_dmg run data get entity @s Health 100
execute store result score #ab_now rims_dmg run data get entity @s AbsorptionAmount 100
scoreboard players operation #hp_total rims_dmg = #hp_now rims_dmg
scoreboard players operation #hp_total rims_dmg += #ab_now rims_dmg
execute unless score @s rims_hp_last matches -2147483648..2147483647 run scoreboard players operation @s rims_hp_last = #hp_total rims_dmg
scoreboard players operation #dmg rims_dmg = @s rims_hp_last
scoreboard players operation #dmg rims_dmg -= #hp_total rims_dmg
execute if score #dmg rims_dmg matches 1.. run function rims:damage/show
scoreboard players operation @s rims_hp_last = #hp_total rims_dmg
