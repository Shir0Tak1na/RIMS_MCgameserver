# 预选/换队只允许空闲时或战桥自己的 mode1 报名/备场；mode2 直开准备及对局中拒绝
scoreboard players set #pick_ok br_tmp 0
execute if score state br_state matches 0 run scoreboard players set #pick_ok br_tmp 1
execute if score state br_state matches 1..2 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 2 if score plan_mode rims_plan matches 1 run scoreboard players set #pick_ok br_tmp 1
execute unless score #pick_ok br_tmp matches 1 run tellraw @s {"text":"[战桥] 仅报名/备场阶段可预选或更换队伍；对局进行中或直开准备中不能更改。","color":"red"}
