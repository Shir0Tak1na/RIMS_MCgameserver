# 已在漂浮中的玩家不再被每秒重roll 续时长（旧版 II/III 漂浮率约 72%/93%，近乎常驻）；等本次漂浮结束才会再进入下一次抽签
execute unless score #event_clock swon_tmp matches 0 run return 0
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute store result score #air_roll swon_tmp run random value 1..100
execute if score #event_tier swon_tmp matches 1 if score #air_roll swon_tmp matches 1..8 run execute as @a[tag=swon_alive] unless data entity @s active_effects[{id:"minecraft:levitation"}] run effect give @s minecraft:levitation 5 0 true
execute if score #event_tier swon_tmp matches 2 if score #air_roll swon_tmp matches 1..12 run execute as @a[tag=swon_alive] unless data entity @s active_effects[{id:"minecraft:levitation"}] run effect give @s minecraft:levitation 10 0 true
execute if score #event_tier swon_tmp matches 3.. if score #air_roll swon_tmp matches 1..16 run execute as @a[tag=swon_alive] unless data entity @s active_effects[{id:"minecraft:levitation"}] run effect give @s minecraft:levitation 15 0 true