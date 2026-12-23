# add/gravity 效果模块
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 run execute as @a[tag=swon_alive] run attribute @s minecraft:gravity base set 0.064
execute if score #event_tier swon_tmp matches 2 run execute as @a[tag=swon_alive] run attribute @s minecraft:gravity base set 0.056
execute if score #event_tier swon_tmp matches 3.. run execute as @a[tag=swon_alive] run attribute @s minecraft:gravity base set 0.048
