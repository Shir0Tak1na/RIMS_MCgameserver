scoreboard players operation #dmg_i rims_dmg = #dmg rims_dmg
scoreboard players operation #dmg_i rims_dmg /= #100 rims_dmg
scoreboard players operation #dmg_t rims_dmg = #dmg rims_dmg
scoreboard players operation #dmg_t rims_dmg %= #100 rims_dmg
scoreboard players operation #dmg_t rims_dmg /= #10 rims_dmg
execute store result storage rims:damage args.i int 1 run scoreboard players get #dmg_i rims_dmg
execute store result storage rims:damage args.t int 1 run scoreboard players get #dmg_t rims_dmg
execute at @s run function rims:damage/number with storage rims:damage args
execute at @s run playsound minecraft:entity.player.hurt player @a ~ ~ ~ 0.5 1.4
execute at @s run particle minecraft:damage_indicator ~ ~1 ~ 0.2 0.2 0.2 0 4 normal
schedule function rims:damage/clean 20t
