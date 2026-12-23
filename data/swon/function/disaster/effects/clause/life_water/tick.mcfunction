# 再生 VI 每 tick 回复 1 点；上一轮的 1/2/3 tick 计时结束后立即清除，避免变成持续回血
scoreboard players add @a[tag=swon_life_water_healing] swon_life_water 0
execute as @a[tag=swon_life_water_healing] run scoreboard players remove @s swon_life_water 1
execute as @a[tag=swon_life_water_healing,scores={swon_life_water=..0}] run effect clear @s minecraft:regeneration
execute as @a[tag=swon_life_water_healing,scores={swon_life_water=..0}] run tag @s remove swon_life_water_healing
execute unless score #event_clock swon_tmp matches 0 run return 0
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive] at @s if block ~ ~ ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive] at @s unless block ~ ~ ~ minecraft:water if block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive] at @s if predicate swon:sky_raining unless block ~ ~ ~ minecraft:water unless block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive] at @s if block ~ ~ ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive] at @s unless block ~ ~ ~ minecraft:water if block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive] at @s if predicate swon:sky_raining unless block ~ ~ ~ minecraft:water unless block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive] at @s if block ~ ~ ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive] at @s unless block ~ ~ ~ minecraft:water if block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive] at @s if predicate swon:sky_raining unless block ~ ~ ~ minecraft:water unless block ~ ~1 ~ minecraft:water run function swon:disaster/effects/clause/life_water/heal
