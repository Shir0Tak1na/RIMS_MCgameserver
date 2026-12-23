# 回城：清掉所有对局内标签、药水与状态，切生存，送回等待区
tag @s remove trace_on
tag @s remove swon_alive
tag @s remove swon_eliminated
tag @s remove swon_participant
tag @s remove swon_in_arena
tag @s remove swon_hot_carrier
tag @s remove swon_hunter
tag @s remove swon_seer
tag @s remove swon_plague_carrier
tag @s remove swon_stimulant_upgrade
tag @s remove swon_drought_immune
tag @s remove swon_necro_pending
tag @s remove swon_necromancer
tag @s remove swon_link_guard
tag @s remove swon_hit_recv
tag @s remove swon_carrier
scoreboard players set @s swon_hit 0
scoreboard players reset @s swon_att
scoreboard players reset @s swon_ab_cd
title @s actionbar {"text":""}
scoreboard players reset @s swon_drought
scoreboard players reset @s swon_deaths
scoreboard players set @s swon_ext_use 0
effect clear @s
clear @s minecraft:elytra
# 回城把生命上限还原成原版 20 并回满；饱食/着火/氧气/摔落距离一起复位（PUBB 同款）
attribute @s minecraft:max_health base set 20
data modify entity @s foodLevel set value 20
data modify entity @s foodSaturationLevel set value 20.0f
data modify entity @s foodExhaustionLevel set value 0.0f
data modify entity @s fire set value 0s
data modify entity @s Air set value 300s
data modify entity @s fall_distance set value 0.0d
execute store result entity @s Health float 1 run attribute @s minecraft:max_health get
gamemode survival @s
execute in minecraft:overworld run tp @s -361 92 -307
execute in minecraft:overworld run spawnpoint @s -361 92 -307
