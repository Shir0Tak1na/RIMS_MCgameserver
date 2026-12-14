execute as @a[scores={rims_stats=1}] run function pubb:stats/panel
execute as @a[scores={rims_stats=2}] run function pubb:stats/attack_panel
scoreboard players set @a[scores={rims_stats=1..}] rims_stats 0
