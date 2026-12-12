# 幂等停止：还原场地、清理状态、送回准备区
schedule clear bridge:debug/build_now
execute if score #ready br_tmp matches 1 run function bridge:arena/restore
function bridge:arena/forceload_off

execute as @a[tag=br_red] run function bridge:player/to_lobby
execute as @a[tag=br_blue] run function bridge:player/to_lobby

team remove bridge_red
team remove bridge_blue
tag @a remove br_red
tag @a remove br_blue
tag @a remove br_alive
tag @a remove br_respawning
tag @a remove br_scored

gamerule keep_inventory false
gamerule pvp true
gamerule immediate_respawn true

scoreboard players set state br_state 0
scoreboard players set #solo br_tmp 0
scoreboard players set #lock br_tmp 0
scoreboard players set #overtime br_tmp 0
scoreboard players set #reset br_tmp 0
scoreboard players set #over br_tmp 0
scoreboard players set 红队 br_score 0
scoreboard players set 蓝队 br_score 0
scoreboard players set timer br_time 0
function bridge:ui/cleanup
tellraw @a {"text":"[战桥] 已停止并返回准备区。","color":"yellow"}
