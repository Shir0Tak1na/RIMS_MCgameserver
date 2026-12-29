# 当前中心确定后立即前向计算一份 next_plan；本函数不改 current。
scoreboard players set #z_has_plan zone_state 0
scoreboard players set #z_plan_fb zone_state 0
# Deathmatch：固定缩到 0×0、中心锁为 final_center，不属于随机回退
execute if score #z_tier zone_state matches 6 run scoreboard players operation #z_plan_bx zone_state = #z_anchor_x zone_state
execute if score #z_tier zone_state matches 6 run scoreboard players operation #z_plan_bz zone_state = #z_anchor_z zone_state
execute if score #z_tier zone_state matches 6 run scoreboard players set #z_plan_s zone_state 0
execute if score #z_tier zone_state matches 6 run scoreboard players set #z_has_plan zone_state 1
execute if score #z_tier zone_state matches 6 run return 1
function pubb:zone/planner/calc_target
# 嵌套约束（方块坐标）：|c'-c| <= (Sc-Sn)/2
scoreboard players operation #cur zone_calc = #z_s zone_state
scoreboard players operation #cur zone_calc /= #c1000 zone_calc
scoreboard players operation #half zone_calc = #cur zone_calc
scoreboard players operation #half zone_calc -= #pt zone_calc
scoreboard players operation #half zone_calc /= #c2 zone_calc
scoreboard players operation #lo_x zone_calc = #z_anchor_x zone_state
scoreboard players operation #lo_x zone_calc -= #half zone_calc
scoreboard players operation #hi_x zone_calc = #z_anchor_x zone_state
scoreboard players operation #hi_x zone_calc += #half zone_calc
scoreboard players operation #lo_z zone_calc = #z_anchor_z zone_state
scoreboard players operation #lo_z zone_calc -= #half zone_calc
scoreboard players operation #hi_z zone_calc = #z_anchor_z zone_state
scoreboard players operation #hi_z zone_calc += #half zone_calc
# 默认哨兵范围（仅 Sn>240 时使用）
scoreboard players set #maplo zone_calc -2000000000
scoreboard players set #maphi zone_calc 2000000000
execute if score #pt zone_calc matches ..240 run function pubb:zone/planner/map_bounds
scoreboard players set #attempt zone_calc 10
function pubb:zone/planner/sample
