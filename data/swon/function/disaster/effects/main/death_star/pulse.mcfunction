execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive] at @s if predicate swon:sky_exposed run damage @s 5 minecraft:magic
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive] at @s if predicate swon:sky_exposed run damage @s 7 minecraft:magic
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive] at @s if predicate swon:sky_exposed run damage @s 10 minecraft:magic
function swon:disaster/effects/main/death_star/scan_start
scoreboard players set #deathstar_clock swon_tmp 0
