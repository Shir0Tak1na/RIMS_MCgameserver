# ============================================================
# R.I.M.S. 框架层 —— 每 tick 分发
# 各玩法的 tick 链各自在**自己的维度**里跑。注意：execute in 只切换执行维度，
# 单独使用并不会限制无位置参数的 @a / @e——它们仍扫描全部已加载维度。
# 因此场内选择器必须自带 distance=… 等位置条件；按 trace_on / br_* 等名单 tag
# 的跨维度操作是有意设计。这里的 execute in 为各 tick 链提供正确的执行维度。
# （历史注释曾误称选择器自动按 execute in 限域，已按 26.3 实测修正。）
# ============================================================
# 通用层：伤害追溯（靠 tag 取追踪名单，跨维度）
function rims:signup/heartbeat
function trace:tick
# 各玩法的离线残留身份清理：只清在线且 session 不属于本局的身份标签，不传送、不背包操作。
function bridge:cleanup_stale
function colorparty:cleanup_stale
function fbo:cleanup_stale
function swon:cleanup_stale
# 天坑离线残留身份：不属于当前会话/空闲时仍带 pit_player 的在线玩家退回主世界
function pit:session/reap

# 通用层：主世界自定义物品栏编辑器（/trigger rims_layout_cmd 与防丢弃守卫）
execute in minecraft:overworld run function rims:layout/tick

# PUBB
execute in pubb:arena run function pubb:tick
execute in pubb:arena run function pubb:zone/tick
execute in pubb:arena run function pubb:drop/tick
execute in pubb:arena run function pubb:death/tick
execute in pubb:arena run function pubb:game/flow
execute in pubb:arena run function pubb:hud/tick
execute in pubb:arena run function pubb:item/paving_egg/tick
execute in pubb:arena run function pubb:bomb/tick
# 战桥 / 色盲派对 / 天弃之子 / 单挑
execute in bridge:arena run function bridge:tick
execute in colorparty:arena run function colorparty:tick
execute in swon:arena run function swon:tick
execute in duel:arena run function duel:tick

# 通用开场计划（受理 → 备场 → 倒计时 → 入场）：放在各玩法 tick 之后，
# 这样「本 tick 刚建好场地」的 ready 能在同一 tick 推进到倒计时 / 入场
function rims:plan/tick
