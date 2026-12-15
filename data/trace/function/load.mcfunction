# ============================================================
# trace —— 伤害追溯（通用层）
# 只做「测量 + 拆解 + 展示」，不认识任何具体玩法。四种挂点：
#   · 追踪谁      → 给玩家加 tag=trace_on（谁在算伤害就标谁）
#   · 攻击者是谁  → 玩法写 @s trace_att = 攻击者的 trace_id（受伤窗口 2 tick 内有效）
#   · 玩家编号    → 玩法写 @s trace_id（trace 用它配对，不要求等于玩法自己的编号）
#   · 文案/播报   → trace:data cfg 里的 cause / hook_* （见 trace:cfg）
# 由 rims:load 调；玩法自己的 load 里再覆盖 cfg。
# ============================================================
# 分数：每个字段一个 objective（scoreboard 是「每实体每 objective 一个分数」）
scoreboard objectives add trace_vals dummy "Trace Vals"
scoreboard objectives add trace_panel trigger "Trace Panel"
scoreboard objectives add trace_id dummy "Trace ID"
scoreboard objectives add trace_att dummy "Trace Attacker"
scoreboard objectives add trace_win dummy "Trace Window"
# 伤害上下文（受害者自己的）：原因代码 / 类别代码 / 抗性穿透标记
scoreboard objectives add trace_cause dummy "Trace Cause"
scoreboard objectives add trace_kind dummy "Trace Kind"
scoreboard objectives add trace_byp dummy "Trace Bypass"
scoreboard objectives add trace_hp dummy "Trace HP"
scoreboard objectives add trace_ab dummy "Trace Absorption"
scoreboard objectives add trace_pend dummy "Trace Pending"
scoreboard objectives add trace_pendab dummy "Trace Pending Absorption"
scoreboard objectives add trace_last dummy "Trace Last Hit"
scoreboard objectives add trace_out dummy "Trace Damage Out"
scoreboard objectives add trace_in dummy "Trace Damage In"
scoreboard objectives add trace_hits dummy "Trace Hit Count"
scoreboard objectives add trace_opp dummy "Trace Opponent"
scoreboard objectives add trace_oo dummy "Trace Out vs Opponent"
scoreboard objectives add trace_oi dummy "Trace In from Opponent"
scoreboard objectives add trace_oh dummy "Trace Hits vs Opponent"
# 常量：一律以 ×1000（千分之一点）为基准刻度
scoreboard players set #c5 trace_vals 5
scoreboard players set #c10 trace_vals 10
scoreboard players set #c25 trace_vals 25
scoreboard players set #c100 trace_vals 100
scoreboard players set #c200 trace_vals 200
scoreboard players set #c1000 trace_vals 1000
scoreboard players set #c3000 trace_vals 3000
scoreboard players set #c4000 trace_vals 4000
scoreboard players set #c8000 trace_vals 8000
scoreboard players set #c20000 trace_vals 20000
scoreboard players set #cm1 trace_vals -1
function trace:reset
