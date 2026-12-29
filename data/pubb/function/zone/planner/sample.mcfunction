# 从合法整数矩形内直接均匀抽样；重试循环只作防御性保险
execute if score #lo_x zone_calc > #hi_x zone_calc run function pubb:zone/planner/fallback
execute if score #lo_x zone_calc > #hi_x zone_calc run return 1
execute if score #lo_z zone_calc > #hi_z zone_calc run function pubb:zone/planner/fallback
execute if score #lo_z zone_calc > #hi_z zone_calc run return 1
function pubb:zone/planner/try_once
