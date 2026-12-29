# 兼容镜像：只从权威 current 派生，任何模块都不应反向写回。
# size_x/size_z 仍是旧语义的「圈心方块坐标」，size_r 是当前圈半径（向下取整）。
execute if score #z_cx zone_state matches 0.. run scoreboard players operation size_x safe_zone = #z_cx zone_state
execute if score #z_cx zone_state matches 0.. run scoreboard players operation size_x safe_zone /= #c1000 zone_calc
execute if score #z_cx zone_state matches ..-1 run scoreboard players operation size_x safe_zone = #z_cx zone_state
execute if score #z_cx zone_state matches ..-1 run scoreboard players operation size_x safe_zone /= #c1000 zone_calc
execute if score #z_cz zone_state matches 0.. run scoreboard players operation size_z safe_zone = #z_cz zone_state
execute if score #z_cz zone_state matches 0.. run scoreboard players operation size_z safe_zone /= #c1000 zone_calc
execute if score #z_cz zone_state matches ..-1 run scoreboard players operation size_z safe_zone = #z_cz zone_state
execute if score #z_cz zone_state matches ..-1 run scoreboard players operation size_z safe_zone /= #c1000 zone_calc
scoreboard players operation size_r safe_zone = #z_s zone_state
scoreboard players operation size_r safe_zone /= #c2000 zone_calc
