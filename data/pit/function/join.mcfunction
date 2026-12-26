# /function pit:join：随时直接进入天坑（主世界玩家；对局中为中途加入，空闲时自动开启并进入本局）。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
execute if entity @s[tag=pit_player] run tellraw @s {"text":"[天坑] 你已在本场对局中。","color":"gray"}
execute if entity @s[tag=pit_player] run return 0
# 只接受主世界发起的玩家，避免跨维度清包/传送。
execute unless dimension minecraft:overworld run tellraw @s {"text":"[天坑] 请在主世界执行 /function pit:join。","color":"red"}
execute unless dimension minecraft:overworld run return 0
# 对局中：先幂等恢复计时与侧栏（/reload 后仍可在中途加入时恢复服务），再进入战斗。
execute if score #state pit_state matches 1 run function pit:session/activate
execute if score #state pit_state matches 1 run function pit:player/enter
execute if score #state pit_state matches 1 run return 0
# 空闲：天坑不设报名倒计时/人数门槛，立即建场开启会话（失败提示由 pit:map/build_failed 给出）。
function pit:session/begin
execute if score #state pit_state matches 1 run function pit:player/enter
