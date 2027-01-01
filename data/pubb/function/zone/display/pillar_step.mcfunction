execute if score #p_y zone_calc matches 181.. run return 0
execute store result storage pubb:zone/pillar y int 1 run scoreboard players get #p_y zone_calc
function pubb:zone/display/pillar_point with storage pubb:zone/pillar
scoreboard players add #p_y zone_calc 2
function pubb:zone/display/pillar_step
