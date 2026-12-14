# 缩圈3的毒圈伤害（cfg_bd3，单位 0.01/秒/格）
execute store result storage pubb:border v double 0.01 run scoreboard players get cfg_bd3 rims_cfg
function pubb:border/damage with storage pubb:border
