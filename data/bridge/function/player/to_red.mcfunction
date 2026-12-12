gamemode adventure @s
clear @s
effect clear @s
tag @s add br_alive
tag @s remove br_respawning
tag @s remove br_scored
scoreboard players set @s br_death 0
scoreboard players set @s br_y 201
scoreboard players set @s br_respawn 0
scoreboard players set @s br_arrows 0
scoreboard players operation @s br_arrow = arrow_regen br_cfg
tp @s 1970.5 201 0.5 270 0
spawnpoint @s 1970 201 0
