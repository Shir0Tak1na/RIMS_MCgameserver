execute unless score #event_clock swon_tmp matches 0 run return 0
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive] at @s if predicate swon:sky_raining run damage @s 1 minecraft:magic
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive] at @s if predicate swon:sky_raining run damage @s 2 minecraft:magic
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive] at @s if predicate swon:sky_raining run damage @s 4 minecraft:magic
