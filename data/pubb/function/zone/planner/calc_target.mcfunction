# 按当前档位计算下一圈目标边长：floor(240×比例)，偶数减1；DM固定0
scoreboard players set #pct zone_calc 0
execute if score #z_tier zone_state matches 1 run scoreboard players set #pct zone_calc 85
execute if score #z_tier zone_state matches 2 run scoreboard players set #pct zone_calc 65
execute if score #z_tier zone_state matches 3 run scoreboard players set #pct zone_calc 45
execute if score #z_tier zone_state matches 4 run scoreboard players set #pct zone_calc 25
execute if score #z_tier zone_state matches 5 run scoreboard players set #pct zone_calc 5
scoreboard players operation #pt zone_calc = #c240 zone_calc
scoreboard players operation #pt zone_calc *= #pct zone_calc
scoreboard players operation #pt zone_calc /= #c100 zone_calc
scoreboard players operation #rem zone_calc = #pt zone_calc
scoreboard players operation #rem zone_calc %= #c2 zone_calc
execute if score #rem zone_calc matches 0 run scoreboard players remove #pt zone_calc 1
scoreboard players operation #z_plan_s zone_state = #pt zone_calc
