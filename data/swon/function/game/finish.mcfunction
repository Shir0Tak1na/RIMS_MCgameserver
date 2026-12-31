function trace:reset
function rims:music/stop
execute as @a[tag=swon_participant] in minecraft:overworld run function swon:player/return_player
# 兜底：观众 / 没报名的也送出场地，重建前场地必须是空的
function rims:dim/evacuate
# 下一局要重铺地图
function swon:gamerule/release
scoreboard players set #map_dirty swon_map 1
scoreboard players set #state swon_state 0
scoreboard players set #phase swon_phase 0
scoreboard players set #timer swon_timer 0
scoreboard players set #solo swon_tmp 0
scoreboard players set #solo_clock swon_tmp 0
scoreboard players set #solo_elapsed swon_tmp 0
scoreboard players set #prepare_wait swon_tmp 0
scoreboard players set #prepare_grace swon_tmp 0
scoreboard players set #roster swon_tmp 0
scoreboard players set #elim swon_tmp 0
scoreboard players set #pending swon_tmp 0
scoreboard players set #missing swon_tmp 0
scoreboard players set #dc_clock swon_tmp 0
tag @a remove swon_skydiving
execute in swon:arena run worldborder center 119.5 119.5
execute in swon:arena run worldborder set 1024
function swon:arena/release
# 立即重建场地：把洪水 / 熔岩 / 裂谷清干净，下一局进场看到的是恢复后的图
schedule function swon:arena/build 1t
function swon:ui/cleanup
execute in minecraft:overworld run tellraw @a {"text":"[天弃之子] 对局已结束，已送回等待区。","color":"green"}
