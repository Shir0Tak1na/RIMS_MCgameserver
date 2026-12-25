# /function pit:join：报名/候场入口；对局运行中保留原有的中途加入战斗功能。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
execute if entity @s[tag=pit_player] run tellraw @s {"text":"[天坑] 你已在本场对局中。","color":"gray"}
execute if entity @s[tag=pit_player] run return 0
# 对局中：保留中途加入，但和旧入口一样只接受主世界发起的玩家（避免跨维度清包/传送）
execute if score #state pit_state matches 1 unless dimension minecraft:overworld run tellraw @s {"text":"[天坑] 请在主世界执行 /function pit:join。","color":"red"}
execute if score #state pit_state matches 1 unless dimension minecraft:overworld run return 0
# 对局中：先幂等恢复计时与侧栏（/reload 后仍可在中途加入时恢复服务），再进入战斗
execute if score #state pit_state matches 1 run function pit:session/activate
execute if score #state pit_state matches 1 run function pit:player/enter
execute if score #state pit_state matches 1 run return 0
# 空闲/报名中：加入报名候场（需在主世界；满员、重复、非报名计划等由通用模块拒绝）
function pit:signup/limits
function rims:signup/join_player
