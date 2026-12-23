# ============================================================
# R.I.M.S. 框架层 —— 每 tick 分发
# 各玩法的 tick 链各自在**自己的维度**里跑：@a / @e 选择器是维度作用域的，
# 在主世界上下文里跑会看不见场地里的玩家与实体。
# ============================================================
# 通用层：伤害追溯（靠 tag 取追踪名单，跨维度）
function trace:tick

# PUBB
execute in pubb:arena run function pubb:tick
execute in pubb:arena run function pubb:zone/tick
execute in pubb:arena run function pubb:drop/tick
execute in pubb:arena run function pubb:death/tick
execute in pubb:arena run function pubb:game/flow
execute in pubb:arena run function pubb:hud/tick
execute in pubb:arena run function pubb:item/paving_egg/tick
execute in pubb:arena run function pubb:bomb/tick
# 战桥 / 色盲派对 / 天弃之子
execute in bridge:arena run function bridge:tick
execute in colorparty:arena run function colorparty:tick
execute in swon:arena run function swon:tick

# 通用开场计划（受理 → 备场 → 倒计时 → 入场）：放在各玩法 tick 之后，
# 这样「本 tick 刚建好场地」的 ready 能在同一 tick 推进到倒计时 / 入场
function rims:plan/tick
