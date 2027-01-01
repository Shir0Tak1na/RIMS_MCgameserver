# 入场时只把原版世界边界固定为极远（不显示、不移动、不伤害），真正的毒圈由 zone/area 权威状态与粒子显示负责。
execute in pubb:arena run worldborder damage buffer 0
execute in pubb:arena run worldborder damage amount 0
execute in pubb:arena run worldborder set 10000000
execute in pubb:arena run worldborder center 0 0
execute if score #z_init zone_state matches 1 run scoreboard players set #z_run zone_state 1
execute if score #z_init zone_state matches 1 run scoreboard players set #z_disp_t zone_state 0
execute if score #z_init zone_state matches 1 run scoreboard players set #z_centre_t zone_state 0
function pubb:zone/area/sync_legacy
