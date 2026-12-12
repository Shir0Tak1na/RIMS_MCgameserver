gamemode adventure @s
clear @s
effect clear @s
tag @s remove br_red
tag @s remove br_spec
tag @s add br_alive
tag @s remove br_respawning
tag @s remove br_scored
scoreboard players set @s br_death 0
scoreboard players set @s br_y 85
scoreboard players set @s br_respawn 0
scoreboard players set @s br_arrows 0
scoreboard players operation @s br_arrow = arrow_regen br_cfg
tp @s -851.5 85 -218.5 180 0
spawnpoint @s -852 85 -219
