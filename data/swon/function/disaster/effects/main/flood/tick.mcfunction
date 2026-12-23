scoreboard players add #flood_clock swon_tmp 1
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
# 上升节奏：I / II / III = 每 10 / 7 / 5 秒一格（200 / 140 / 100 tick）
execute if score #event_tier swon_tmp matches 1 if score #flood_clock swon_tmp matches 200.. run function swon:disaster/effects/main/flood/rise
execute if score #event_tier swon_tmp matches 2 if score #flood_clock swon_tmp matches 140.. run function swon:disaster/effects/main/flood/rise
execute if score #event_tier swon_tmp matches 3.. if score #flood_clock swon_tmp matches 100.. run function swon:disaster/effects/main/flood/rise
# 凋零：每 2 秒重上一次、时长 3 秒。
# 凋零的伤害判定看「剩余时长 % 40 == 0」；只给 1 秒会永远跨不过这个点，所以只看到图标不掉血。
scoreboard players add #flood_wither swon_tmp 1
execute if score #flood_wither swon_tmp matches 40.. run scoreboard players set #flood_wither swon_tmp 0
execute if score #flood_wither swon_tmp matches 0 as @a[tag=swon_alive] at @s if block ~ ~ ~ minecraft:water run effect give @s minecraft:wither 3 0 true
execute if score #flood_wither swon_tmp matches 0 as @a[tag=swon_alive] at @s if block ~ ~1 ~ minecraft:water run effect give @s minecraft:wither 3 0 true
