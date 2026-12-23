# 直接给予再生 VI（每 tick 回复 1 点），由 tick 在等级对应的 1/2/3 tick 后清除
effect give @s minecraft:regeneration 1 5 true
scoreboard players operation @s swon_life_water = #event_tier swon_tmp
tag @s add swon_life_water_healing
