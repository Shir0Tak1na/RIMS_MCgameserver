# D(t)=D0*min(1+t/4000,3)；输出到 storage 的 amount 为点数（double），以百万分之一为单位。
scoreboard players operation #z_tcap zone_calc = @s zone_exposure
execute if score #z_tcap zone_calc > #c8000 zone_calc run scoreboard players set #z_tcap zone_calc 8000
scoreboard players add #z_tcap zone_calc 4000
# x1e6: D0(0.01)* (4000+t)/4000 * 1e6 = D0centi*(4000+t)*5/2
scoreboard players operation #z_num zone_calc = #z_d0 zone_state
scoreboard players operation #z_num zone_calc *= #z_tcap zone_calc
scoreboard players operation #z_num zone_calc *= #c5 zone_calc
scoreboard players operation #z_num zone_calc /= #c2 zone_calc
execute store result storage pubb:zone/damage amount double 0.000001 run scoreboard players get #z_num zone_calc
function pubb:zone/damage/apply with storage pubb:zone/damage
