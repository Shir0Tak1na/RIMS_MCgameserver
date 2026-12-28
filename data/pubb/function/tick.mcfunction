# ============================================================
# PUBB —— 每 tick 内部心跳（由 rims:tick 调用）
# 对局主循环 pubb:game/flow、空投、缩圈、HUD 等由 minecraft:tags/function/tick.json 直接挂载
# ============================================================
# /trigger 命令索引入口：玩家执行 /trigger rims_help set N 后在这里分发
execute in pubb:arena run execute as @a[scores={rims_help=1..}] run function pubb:help/dispatch
execute in pubb:arena run scoreboard players set @a[scores={rims_help=1..}] rims_help 0
function pubb:final/skull_tick
# 伤害追溯（trace:）在 rims:tick 里跨维度跑，不在这里
function pubb:stats/tick
function pubb:tracker/tick
function pubb:mushroom/tick
function pubb:ext/tick
function pubb:loot/runtime/tick
