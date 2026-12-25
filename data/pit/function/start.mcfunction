# 管理员开启天坑报名：空闲时走通用开场计划，开启 signup_time 秒报名并由计划并行计时；
# 对局中重复调用只提示（玩家中途加入用 pit:join）。mode 2 直开仅供调试/兼容旧入口。
function pit:load
execute if entity @s[type=minecraft:player] unless dimension minecraft:overworld run tellraw @s {"text":"[天坑] 请在主世界执行 /function pit:join 或 /function pit:start。","color":"red"}
execute if entity @s[type=minecraft:player] unless dimension minecraft:overworld run return 0
execute if score #state pit_state matches 1 run tellraw @s {"text":"[天坑] 对局进行中，报名已结束；等待本局结束，或在主世界用 /function pit:join 中途加入战斗。","color":"yellow"}
execute if score #state pit_state matches 1 run return 0
scoreboard players set req_game rims_plan 6
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players operation req_ticks rims_plan = signup_time pit_cfg
scoreboard players set #signup20 pit_tmp 20
scoreboard players operation req_ticks rims_plan *= #signup20 pit_tmp
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
