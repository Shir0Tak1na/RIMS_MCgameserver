# Sn <= 240：中心方块坐标须让完整安全区落在地图 -120..119 内
scoreboard players operation #mapoff zone_calc = #pt zone_calc
scoreboard players remove #mapoff zone_calc 1
scoreboard players operation #mapoff zone_calc /= #c2 zone_calc
scoreboard players set #maplo zone_calc -120
scoreboard players operation #maplo zone_calc += #mapoff zone_calc
scoreboard players set #maphi zone_calc 119
scoreboard players operation #maphi zone_calc -= #mapoff zone_calc
execute if score #lo_x zone_calc < #maplo zone_calc run scoreboard players operation #lo_x zone_calc = #maplo zone_calc
execute if score #hi_x zone_calc > #maphi zone_calc run scoreboard players operation #hi_x zone_calc = #maphi zone_calc
execute if score #lo_z zone_calc < #maplo zone_calc run scoreboard players operation #lo_z zone_calc = #maplo zone_calc
execute if score #hi_z zone_calc > #maphi zone_calc run scoreboard players operation #hi_z zone_calc = #maphi zone_calc
