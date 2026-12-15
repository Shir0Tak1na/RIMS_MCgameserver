# @s = 攻击者；#pb = 受害者 trace_id；#d_total = 本次伤害（×100）
# 交锋对象换了就重开一对计数：面板里只认「最近这个对手」
execute unless score @s trace_opp = #pb trace_vals run scoreboard players set @s trace_oo 0
execute unless score @s trace_opp = #pb trace_vals run scoreboard players set @s trace_oi 0
execute unless score @s trace_opp = #pb trace_vals run scoreboard players set @s trace_oh 0
scoreboard players operation @s trace_opp = #pb trace_vals
# 本局累计 + 本次交锋
scoreboard players operation @s trace_out += #d_total trace_vals
scoreboard players add @s trace_hits 1
scoreboard players operation @s trace_oo += #d_total trace_vals
scoreboard players add @s trace_oh 1
scoreboard players operation #pa trace_vals = @s trace_id
# 攻击侧明细（命中提示由 hit 统一发，那时展示参数才齐）
function trace:side_atk
