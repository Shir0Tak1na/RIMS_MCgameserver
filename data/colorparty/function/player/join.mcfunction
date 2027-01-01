gamemode adventure @s
clear @s
effect clear @s
tag @s add cp_joined
scoreboard players operation @s rims_roster = #cp_session rims_roster
tag @s remove cp_alive
tag @s remove cp_eliminated
