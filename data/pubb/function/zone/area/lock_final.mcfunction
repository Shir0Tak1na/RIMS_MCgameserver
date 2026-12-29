# 最后一次普通缩圈完成：锁定最终中心，写入供终局空投读取的 final_center
scoreboard players set #z_final_lock zone_state 1
execute store result storage pubb:zone/area final_center.x int 1 run scoreboard players get #z_anchor_x zone_state
execute store result storage pubb:zone/area final_center.z int 1 run scoreboard players get #z_anchor_z zone_state
