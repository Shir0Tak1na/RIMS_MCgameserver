# （macro）把「百分比 ×10」的分数 #$(k) 拆成 #$(k)i / #$(k)t（423 → 42.3）
$scoreboard players operation #$(k)i trace_vals = #$(k) trace_vals
$scoreboard players operation #$(k)i trace_vals /= #c10 trace_vals
$scoreboard players operation #$(k)t trace_vals = #$(k) trace_vals
$scoreboard players operation #$(k)t trace_vals %= #c10 trace_vals
