# 开启或加入天坑：玩家在主世界调用时建场/加入；控制台或命令方块调用时仅建场/恢复服务。
function pit:load
execute if entity @s[type=minecraft:player] unless dimension minecraft:overworld run tellraw @s {"text":"[天坑] 请在主世界执行 /function pit:join 或 /function pit:start。","color":"red"}
execute if entity @s[type=minecraft:player] unless dimension minecraft:overworld run return 0
# 已在运行：只恢复服务并让玩家加入，不重复申请计划槽
execute if score #state pit_state matches 1 run function pit:session/activate
execute if score #state pit_state matches 1 if entity @s[type=minecraft:player] run function pit:player/enter
execute if score #state pit_state matches 1 run return 0
# 空闲：通过通用开场计划受理、建场和入场；被其他玩法占用时由 rims:plan/open 拒绝
scoreboard players set req_game rims_plan 6
scoreboard players set req_mode rims_plan 2
scoreboard players set req_parallel rims_plan 0
scoreboard players set req_ticks rims_plan 0
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
