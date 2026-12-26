# to_top：@s = 掉到淘汰线以下的存活玩家。先给最近一次玩家伤害的来源加分，然后立即重置并随机复活到八个出生点之一。
scoreboard players set #top_att fbo_tmp 0
scoreboard players operation #top_age fbo_tmp = #elapsed fbo_tmp
scoreboard players operation #top_age fbo_tmp -= @s fbo_hit_time
execute if score @s fbo_last_hit matches 1.. if score #top_age fbo_tmp matches 0.. if score #top_age fbo_tmp <= top_score_window fbo_cfg run scoreboard players operation #top_att fbo_tmp = @s fbo_last_hit
tag @s add fbo_fall_victim
execute if score #top_att fbo_tmp matches 1.. run function fbo:mode/award_top
tag @s remove fbo_fall_victim
scoreboard players set @s fbo_last_hit 0
scoreboard players set @s fbo_hit_time -1
# 立即复活：不进入旁观、没有等待时间；清状态、随机传送到一个出生点并补发全套装备。
clear @s
effect clear @s
gamemode adventure @s
# 地图接口：本次复活随机选 1..8 槽位交给当前地图的 spawn 钩子。
# fbo_slot 本身用于本局固定身份与击落归因，所以这里只临时替换它来选择复活点，传送后马上恢复原值。
scoreboard players operation #respawn_slot_save fbo_tmp = @s fbo_slot
execute store result score @s fbo_slot run random value 1..8
execute in fbo:arena run function #fbo:map/spawn
scoreboard players operation @s fbo_slot = #respawn_slot_save fbo_tmp
effect give @s minecraft:instant_health 1 10 true
effect give @s minecraft:saturation 1 10 true
function fbo:player/equip
effect give @s minecraft:regeneration infinite 4 true
function fbo:player/probe_height
title @s title {"text":"RESPAWN","color":"green","bold":true}
title @s subtitle {"text":"立即回到擂台，继续抢分！","color":"gray"}
