# main/carnival 效果模块
scoreboard players add #carnival_clock swon_tmp 1
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
# 投放间隔翻倍：每 40/20/10 tick（2/1/0.5 秒）投放一次
execute if score #event_tier swon_tmp matches 1 if score #carnival_clock swon_tmp matches 40.. run function swon:disaster/effects/main/carnival/drop
execute if score #event_tier swon_tmp matches 2 if score #carnival_clock swon_tmp matches 20.. run function swon:disaster/effects/main/carnival/drop
execute if score #event_tier swon_tmp matches 3.. if score #carnival_clock swon_tmp matches 10.. run function swon:disaster/effects/main/carnival/drop
execute if score #event_tier swon_tmp matches 1 if score #carnival_clock swon_tmp matches 40.. run scoreboard players set #carnival_clock swon_tmp 0
execute if score #event_tier swon_tmp matches 2 if score #carnival_clock swon_tmp matches 20.. run scoreboard players set #carnival_clock swon_tmp 0
execute if score #event_tier swon_tmp matches 3.. if score #carnival_clock swon_tmp matches 10.. run scoreboard players set #carnival_clock swon_tmp 0
execute as @e[tag=swon_carnival_drop] at @s run particle minecraft:flame ~ ~ ~ 0 0 0 0 1 force
