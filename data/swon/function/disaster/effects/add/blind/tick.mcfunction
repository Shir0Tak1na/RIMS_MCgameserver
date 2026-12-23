# add/blind 效果模块
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 run effect give @a[tag=swon_alive] minecraft:blindness 2 0 true
execute if score #event_tier swon_tmp matches 1 run effect give @a[tag=swon_alive] minecraft:darkness 2 0 true
execute if score #event_tier swon_tmp matches 2 run effect give @a[tag=swon_alive] minecraft:blindness 2 1 true
execute if score #event_tier swon_tmp matches 2 run effect give @a[tag=swon_alive] minecraft:darkness 2 1 true
execute if score #event_tier swon_tmp matches 3.. run effect give @a[tag=swon_alive] minecraft:blindness 2 2 true
execute if score #event_tier swon_tmp matches 3.. run effect give @a[tag=swon_alive] minecraft:darkness 2 2 true
