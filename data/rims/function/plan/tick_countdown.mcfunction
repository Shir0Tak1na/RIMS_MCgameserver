# 倒计时：逐 tick 递减；玩法钩子只负责显示（读 plan_timer）
scoreboard players remove plan_timer rims_plan 1
execute if score plan_timer rims_plan matches 0.. run function rims:plan/hook/countdown_tick
execute if score plan_timer rims_plan matches 0.. run function rims:lobby/tick
execute if score plan_timer rims_plan matches 1.. run return 0
# 归零：场地好了就入场（enter 可能把计划取消掉），没好就转入等待（并行模式）
execute if score plan_ready rims_plan matches 1 run function rims:plan/enter
execute unless score plan_phase rims_plan matches 3 run return 0
scoreboard players set plan_phase rims_plan 5
scoreboard players set plan_hold rims_plan 0
