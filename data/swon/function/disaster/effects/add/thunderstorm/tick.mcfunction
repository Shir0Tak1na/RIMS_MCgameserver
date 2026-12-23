# add/thunderstorm 效果模块
execute unless score #event_clock swon_tmp matches 0 run return 0
execute store result score #lightning_roll swon_tmp run random value 1..4
execute if score #lightning_roll swon_tmp matches 1 as @a[tag=swon_alive,sort=random,limit=1] at @s run summon minecraft:lightning_bolt ~ ~ ~
