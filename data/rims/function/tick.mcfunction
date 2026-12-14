# ============================================================
# R.I.M.S. 框架层 —— 每 tick 分发
# 三个玩法的 tick 链各自在**自己的维度**里跑：@a / @e 选择器是维度作用域的，
# 在主世界上下文里跑会看不见场地里的玩家与实体。
# ============================================================
# PUBB
execute in pubb:arena run function pubb:tick
execute in pubb:arena run function pubb:zone/tick
execute in pubb:arena run function pubb:drop/tick
execute in pubb:arena run function pubb:death/tick
execute in pubb:arena run function pubb:game/flow
execute in pubb:arena run function pubb:hud/tick
execute in pubb:arena run function pubb:item/paving_egg/tick
execute in pubb:arena run function pubb:bomb/tick
# 场地时钟兜底（每 100 tick 一次）
scoreboard players add #dim_t rims_game 1
execute if score #dim_t rims_game matches 100.. run function rims:dim/tick
execute if score #dim_t rims_game matches 100.. run scoreboard players set #dim_t rims_game 0

# 战桥 / 色盲派对
execute in bridge:arena run function bridge:tick
execute in colorparty:arena run function colorparty:tick
