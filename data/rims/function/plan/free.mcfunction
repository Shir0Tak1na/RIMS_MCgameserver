# 释放计划槽（不调用 abort 钩子）：玩法自己停局、或计划正常入场后调用
scoreboard players set plan_phase rims_plan 0
scoreboard players set plan_ready rims_plan 0
scoreboard players set plan_timer rims_plan 0
scoreboard players set plan_hold rims_plan 0
scoreboard players set plan_reject rims_plan 0
scoreboard players set plan_hold_stop rims_plan 0
scoreboard players set plan_age rims_plan 0
scoreboard players set plan_last_phase rims_plan 0
data modify storage rims:plan cur set value {}
