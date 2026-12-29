scoreboard players add #z_tier zone_state 1
function pubb:zone/damage/set_base
# 第五次普通缩圈完成（旧5 → 新6）：锁定最终中心
execute if score #z_tier zone_state matches 6 run function pubb:zone/area/lock_final
function pubb:zone/planner/clear
function pubb:zone/planner/calculate
