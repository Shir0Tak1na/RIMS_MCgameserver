# 环境伤害：护甲不参与，但「抗性提升」照样按百分比递减
# 反推出抗性生效前的原始伤害：原始 × 抗性系数 = 实测
# 输入 #dmg1k（实测 ×1000）、#fr（抗性系数 ×1000）；输出 #raw / #exp / #pct
scoreboard players set #raw trace_vals 0
execute if score #fr trace_vals matches 1.. run scoreboard players operation #raw trace_vals = #dmg1k trace_vals
execute if score #fr trace_vals matches 1.. run scoreboard players operation #raw trace_vals *= #c1000 trace_vals
execute if score #fr trace_vals matches 1.. run scoreboard players operation #raw trace_vals /= #fr trace_vals
# 环境伤害的「本应」就是抗性之前的值
scoreboard players operation #exp trace_vals = #raw trace_vals
scoreboard players set #pct trace_vals 0
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals = #dmg1k trace_vals
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals *= #c1000 trace_vals
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals /= #exp trace_vals
