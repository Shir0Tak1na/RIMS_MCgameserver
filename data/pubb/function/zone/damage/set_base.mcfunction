# 当前档位的基础伤害 D0，以 0.01 点为单位（10=0.1）；0×0 后的终局 2.0 由 shrink/finish_final 写入
execute if score #z_tier zone_state matches 1 run scoreboard players set #z_d0 zone_state 10
execute if score #z_tier zone_state matches 2 run scoreboard players set #z_d0 zone_state 50
execute if score #z_tier zone_state matches 3 run scoreboard players set #z_d0 zone_state 75
execute if score #z_tier zone_state matches 4 run scoreboard players set #z_d0 zone_state 100
execute if score #z_tier zone_state matches 5 run scoreboard players set #z_d0 zone_state 125
execute if score #z_tier zone_state matches 6 run scoreboard players set #z_d0 zone_state 150
