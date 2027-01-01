# 10次候选均不合法（或合法矩形为空）：沿用当前中心，不阻塞阶段推进
scoreboard players operation #z_plan_bx zone_state = #z_anchor_x zone_state
scoreboard players operation #z_plan_bz zone_state = #z_anchor_z zone_state
scoreboard players set #z_plan_fb zone_state 1
scoreboard players set #z_has_plan zone_state 1
