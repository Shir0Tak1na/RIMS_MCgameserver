# ============================================================
# R.I.M.S. 框架层 —— 每 tick 分发
# PUBB 的整条 tick 链在 pubb:arena 里跑：这样 @e / 方块命令才作用在场地维度，
# 不会误伤主世界。bridge / colorparty 的 tick 直接挂在 minecraft:tags/function/tick.json。
# ============================================================
execute in pubb:arena run function pubb:tick
execute in pubb:arena run function pubb:zone/tick
execute in pubb:arena run function pubb:drop/tick
execute in pubb:arena run function pubb:death/tick
execute in pubb:arena run function pubb:game/flow
execute in pubb:arena run function pubb:hud/tick
execute in pubb:arena run function pubb:item/paving_egg/tick
execute in pubb:arena run function pubb:bomb/tick
