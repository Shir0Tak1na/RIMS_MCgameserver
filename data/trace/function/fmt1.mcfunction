# （macro）把 ×1000 的分数 #$(k) 拆成 #$(k)i / #$(k)t 两段，供 tellraw 显示成 i.t
$scoreboard players operation #$(k)i trace_vals = #$(k) trace_vals
$scoreboard players operation #$(k)i trace_vals /= #c1000 trace_vals
$scoreboard players operation #$(k)t trace_vals = #$(k) trace_vals
$scoreboard players operation #$(k)t trace_vals %= #c1000 trace_vals
$scoreboard players operation #$(k)t trace_vals /= #c100 trace_vals
