scoreboard players add #meteor_clock swon_tmp 1
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
# 投放间隔翻倍：每 40/20/10 tick（2/1/0.5 秒）投放一次
execute if score #event_tier swon_tmp matches 1 if score #meteor_clock swon_tmp matches 40.. run function swon:disaster/effects/main/meteor/roll
execute if score #event_tier swon_tmp matches 2 if score #meteor_clock swon_tmp matches 20.. run function swon:disaster/effects/main/meteor/roll
execute if score #event_tier swon_tmp matches 3.. if score #meteor_clock swon_tmp matches 10.. run function swon:disaster/effects/main/meteor/roll
execute if score #event_tier swon_tmp matches 1 if score #meteor_clock swon_tmp matches 40.. run scoreboard players set #meteor_clock swon_tmp 0
execute if score #event_tier swon_tmp matches 2 if score #meteor_clock swon_tmp matches 20.. run scoreboard players set #meteor_clock swon_tmp 0
execute if score #event_tier swon_tmp matches 3.. if score #meteor_clock swon_tmp matches 10.. run scoreboard players set #meteor_clock swon_tmp 0
execute as @e[tag=swon_meteor] at @s run particle minecraft:dust{color:[1.0,0.45,0.0],scale:1.5} ~ ~0.3 ~ 0.25 0.25 0.25 0.0 3 force
