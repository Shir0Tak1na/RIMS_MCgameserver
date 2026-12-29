# 缩圈完成：直接写入目标值（避免累计误差），随后切换档位并生成下一份计划。
scoreboard players set #z_shrinking zone_state 0
scoreboard players operation #z_cx zone_state = #z_tx zone_state
scoreboard players operation #z_cz zone_state = #z_tz zone_state
scoreboard players operation #z_s zone_state = #z_ts zone_state
scoreboard players operation #z_anchor_x zone_state = #z_plan_bx zone_state
scoreboard players operation #z_anchor_z zone_state = #z_plan_bz zone_state
scoreboard players operation #old_tier zone_calc = #z_tier zone_state
execute if score #old_tier zone_calc matches 1..5 run function pubb:zone/shrink/finish_normal
execute if score #old_tier zone_calc matches 6 run function pubb:zone/shrink/finish_final
function pubb:zone/area/bounds
function pubb:zone/area/sync_legacy
