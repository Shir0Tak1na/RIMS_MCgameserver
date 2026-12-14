tag @s remove br_spec
gamemode survival @s
clear @s
effect clear @s
execute in minecraft:overworld run tp @s -361 92 -307
execute in minecraft:overworld run spawnpoint @s -361 92 -307
scoreboard players reset @s br_death
scoreboard players reset @s br_y
scoreboard players reset @s br_respawn
scoreboard players reset @s br_arrow
scoreboard players reset @s br_arrows
scoreboard players reset @s br_arrows_last
