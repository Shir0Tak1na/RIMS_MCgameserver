# 独立验证嵌套约束与地图约束；候选必须是整数方块中心坐标
scoreboard players operation #dfx zone_calc = #cand_x zone_calc
scoreboard players operation #dfx zone_calc -= #z_anchor_x zone_state
execute if score #dfx zone_calc matches ..-1 run scoreboard players operation #dfx zone_calc *= #cneg1 zone_calc
scoreboard players operation #dfz zone_calc = #cand_z zone_calc
scoreboard players operation #dfz zone_calc -= #z_anchor_z zone_state
execute if score #dfz zone_calc matches ..-1 run scoreboard players operation #dfz zone_calc *= #cneg1 zone_calc
execute if score #dfx zone_calc > #half zone_calc run scoreboard players set #valid zone_calc 0
execute if score #dfz zone_calc > #half zone_calc run scoreboard players set #valid zone_calc 0
execute if score #cand_x zone_calc < #maplo zone_calc run scoreboard players set #valid zone_calc 0
execute if score #cand_x zone_calc > #maphi zone_calc run scoreboard players set #valid zone_calc 0
execute if score #cand_z zone_calc < #maplo zone_calc run scoreboard players set #valid zone_calc 0
execute if score #cand_z zone_calc > #maphi zone_calc run scoreboard players set #valid zone_calc 0
