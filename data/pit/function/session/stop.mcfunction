# 天坑会话的唯一下线清理实现：幂等，只清理自己的状态与场地，不触碰计划槽。
# 由 pit:stop（管理员结束）或 pit:plan/abort（计划取消）调用。
execute unless score #state pit_state matches 1 run return 0
scoreboard players set #state pit_state 0
schedule clear pit:tick
tellraw @a {"text":"[天坑] 对局已结束，所有玩家已返回主世界。","color":"yellow"}
execute as @a[tag=pit_player] run function pit:player/exit
scoreboard players reset * pit_rank
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
execute in pit:arena run forceload remove -4 -4 4 4
scoreboard players set #uptime pit_tmp 0
scoreboard players set #hud_t pit_tmp 0
scoreboard players set #scan_t pit_tmp 0
function pit:ui/release
