# B 目标中心柱加强版：亮洋红 dust（大粒径、轻微径向散布、每点2枚）+ end_rod 明亮核心；y=60~180 每2格一点，每5tick刷新。
# 仅当非缩圈、has_plan=1 且 plan_fb=0 时调用；回退时仍不显示中心柱。
scoreboard players operation #c_fx zone_calc = #z_plan_bx zone_state
scoreboard players operation #c_fx zone_calc *= #c2 zone_calc
scoreboard players add #c_fx zone_calc 1
execute store result storage pubb:zone/pillar x double 0.5 run scoreboard players get #c_fx zone_calc
scoreboard players operation #c_fz zone_calc = #z_plan_bz zone_state
scoreboard players operation #c_fz zone_calc *= #c2 zone_calc
scoreboard players add #c_fz zone_calc 1
execute store result storage pubb:zone/pillar z double 0.5 run scoreboard players get #c_fz zone_calc
scoreboard players set #p_y zone_calc 60
function pubb:zone/display/pillar_step
