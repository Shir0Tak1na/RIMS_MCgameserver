# to_top：@s = 掉到淘汰线以下的存活玩家。先给最近一次玩家伤害的来源加分，然后立即重置并复活到原出生点。
scoreboard players set #top_att fbo_tmp 0
scoreboard players operation #top_age fbo_tmp = #elapsed fbo_tmp
scoreboard players operation #top_age fbo_tmp -= @s fbo_hit_time
execute if score @s fbo_last_hit matches 1.. if score #top_age fbo_tmp matches 0.. if score #top_age fbo_tmp <= top_score_window fbo_cfg run scoreboard players operation #top_att fbo_tmp = @s fbo_last_hit
tag @s add fbo_fall_victim
execute if score #top_att fbo_tmp matches 1.. run function fbo:mode/award_top
tag @s remove fbo_fall_victim
scoreboard players set @s fbo_last_hit 0
scoreboard players set @s fbo_hit_time -1
# 立即复活：不进入旁观、没有等待时间；清状态、回原出生点并补发全套装备。
clear @s
effect clear @s
gamemode adventure @s
# 地图接口：回 to_top 出生点同样由当前地图的 spawn 钩子负责。
execute in fbo:arena run function #fbo:map/spawn
effect give @s minecraft:instant_health 1 10 true
effect give @s minecraft:saturation 1 10 true
function fbo:player/equip
effect give @s minecraft:regeneration infinite 4 true
function fbo:player/probe_height
title @s title {"text":"RESPAWN","color":"green","bold":true}
title @s subtitle {"text":"立即回到擂台，继续抢分！","color":"gray"}
