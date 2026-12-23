# 展示用分数先归零：scoreboard operation 读不到源分数时是静默失败，会留下上一次的残值
# （只清 trace_vals 里的展示键，#d_* 那份本次采样值不动）
# 归因键也要归零：环境伤害没有攻击者，不能沿用上一击的 #pa / 吸收量 / 武器名
scoreboard players set #pa trace_vals 0
scoreboard players set #pb trace_vals 0
scoreboard players set #abs_use trace_vals 0
data modify storage trace:data ctx.weapon set value "空手"
scoreboard players set #dmg trace_vals 0
scoreboard players set #exp trace_vals 0
scoreboard players set #eff trace_vals 0
scoreboard players set #atk trace_vals 0
scoreboard players set #bas trace_vals 0
scoreboard players set #wep trace_vals 0
scoreboard players set #ing trace_vals 0
scoreboard players set #str trace_vals 0
scoreboard players set #oth trace_vals 0
scoreboard players set #arm trace_vals 0
scoreboard players set #tou trace_vals 0
scoreboard players set #abs trace_vals 0
scoreboard players set #prd trace_vals 0
scoreboard players set #dif trace_vals 0
scoreboard players set #raw trace_vals 0
scoreboard players set #kdm trace_vals 0
scoreboard players set #b2a trace_vals 0
scoreboard players set #a2b trace_vals 0
scoreboard players set #out trace_vals 0
scoreboard players set #nin trace_vals 0
scoreboard players set #red trace_vals 0
scoreboard players set #pct trace_vals 0
scoreboard players set #flp trace_vals 0
scoreboard players set #dmg1k trace_vals 0
scoreboard players set #b2an trace_vals 0
scoreboard players set #a2bn trace_vals 0
scoreboard players set #dsg_neg trace_vals 0
# 附魔展示：没有攻击者（环境死亡）时 side_atk/enchant 不会跑，不清就会漏上一击的「锋利 V」
scoreboard players set #en1 trace_vals 0
scoreboard players set #en2 trace_vals 0
scoreboard players set #en3 trace_vals 0
data remove storage trace:data ctx.ench1
data remove storage trace:data ctx.ench2
data remove storage trace:data ctx.ench3
