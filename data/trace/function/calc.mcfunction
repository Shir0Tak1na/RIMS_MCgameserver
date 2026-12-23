# @s = 受害者；输入 #eff（有效攻）、#fa/#fr（护甲/抗性系数）、#abs、#dmg1k（实测 ×1000）
# 推演链：有效攻 → 护甲 → 抗性 → 扣掉吸收层
scoreboard players operation #prd1 trace_vals = #eff trace_vals
scoreboard players operation #prd1 trace_vals *= #fa trace_vals
scoreboard players operation #prd1 trace_vals /= #c1000 trace_vals
scoreboard players operation #prd2 trace_vals = #prd1 trace_vals
scoreboard players operation #prd2 trace_vals *= #fr trace_vals
scoreboard players operation #prd2 trace_vals /= #c1000 trace_vals
scoreboard players operation #prd trace_vals = #prd2 trace_vals
# 只扣「这一下真的被吸收掉」的部分；#abs 是伤害结算后的剩余吸收，拿它当扣减会低估推演
scoreboard players operation #prd trace_vals -= #abs_use trace_vals
execute if score #prd trace_vals matches ..0 run scoreboard players set #prd trace_vals 0
# 差额 = 实测 − 推演（暴击 / 蓄力 / 附魔 / 取整都会落在这里）
scoreboard players set #dif trace_vals 0
scoreboard players operation #dif trace_vals = #dmg1k trace_vals
scoreboard players operation #dif trace_vals -= #prd trace_vals
# 本应造成的伤害 = 基础 + 武器自带（锭剑 / 燧石 / 力量 / 暴击都算「临时加成」，不进分母）
scoreboard players operation #exp trace_vals = #bas trace_vals
scoreboard players operation #exp trace_vals += #wep trace_vals
# 百分比（×10，即一位小数）= 实测 / 本应 × 1000；1000 = 100.0%
scoreboard players set #pct trace_vals 0
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals = #dmg1k trace_vals
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals *= #c1000 trace_vals
execute if score #exp trace_vals matches 1.. run scoreboard players operation #pct trace_vals /= #exp trace_vals
