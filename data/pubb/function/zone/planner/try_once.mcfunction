execute store result storage pubb:zone/planner min int 1 run scoreboard players get #lo_x zone_calc
execute store result storage pubb:zone/planner max int 1 run scoreboard players get #hi_x zone_calc
function pubb:zone/planner/rand with storage pubb:zone/planner
scoreboard players operation #cand_x zone_calc = #rnd zone_calc
execute store result storage pubb:zone/planner min int 1 run scoreboard players get #lo_z zone_calc
execute store result storage pubb:zone/planner max int 1 run scoreboard players get #hi_z zone_calc
function pubb:zone/planner/rand with storage pubb:zone/planner
scoreboard players operation #cand_z zone_calc = #rnd zone_calc
scoreboard players set #valid zone_calc 1
function pubb:zone/planner/validate
execute if score #valid zone_calc matches 1 run function pubb:zone/planner/accept
execute if score #valid zone_calc matches 1 run return 1
scoreboard players remove #attempt zone_calc 1
execute if score #attempt zone_calc matches 1.. run function pubb:zone/planner/try_once
execute if score #attempt zone_calc matches ..0 run function pubb:zone/planner/fallback
