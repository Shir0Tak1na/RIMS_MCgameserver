# 其他玩法运行中时，在天弃之子「受理」阶段就拒绝，避免先消费报名并传送、到 game/start 才被拒。
execute if score state rims_game matches 1..7 run tellraw @a {"text":"[天弃之子] PUBB 正在运行，请先结束该局。","color":"red"}
execute if score state rims_game matches 1..7 run scoreboard players set plan_reject rims_plan 1
execute if score state br_state matches 1..5 run tellraw @a {"text":"[天弃之子] 战桥正在运行，请先结束该局。","color":"red"}
execute if score state br_state matches 1..5 run scoreboard players set plan_reject rims_plan 1
execute if score state cp_state matches 1..6 run tellraw @a {"text":"[天弃之子] 色盲派对正在运行，请先结束该局。","color":"red"}
execute if score state cp_state matches 1..6 run scoreboard players set plan_reject rims_plan 1
