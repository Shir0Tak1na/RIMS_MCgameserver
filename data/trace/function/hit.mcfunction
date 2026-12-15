# @s = 受害者：一次伤害事件 —— 归因 → 双向记账 → 双方明细 → 推演 → 提示
# 刻度：#d_hp / #d_ab / #d_total 是 ×100（百分之一颗心）；展示用的 #dmg 是 ×1000
function trace:zero
# 抗性穿透标记：玩法在伤害瞬间置 #bypass（虚空 / 致命伤害），这里读一次就清，免得上一次的事件漏到这一次
scoreboard players set #byp trace_vals 0
scoreboard players operation #byp trace_vals = #bypass trace_vals
scoreboard players set #bypass trace_vals 0
scoreboard players operation #d_hp trace_vals = @s trace_pend
scoreboard players operation #d_ab trace_vals = @s trace_pendab
scoreboard players operation #d_total trace_vals = #d_hp trace_vals
scoreboard players operation #d_total trace_vals += #d_ab trace_vals
execute if score #d_total trace_vals matches ..0 run return 0
scoreboard players operation #dmg1k trace_vals = #d_total trace_vals
scoreboard players operation #dmg1k trace_vals *= #c10 trace_vals
scoreboard players operation #dmg trace_vals = #dmg1k trace_vals

# ---- 受害者记账：本局承伤 / 最近一击 ----
scoreboard players operation @s trace_in += #d_total trace_vals
scoreboard players operation @s trace_last = #d_total trace_vals
scoreboard players operation #pb trace_vals = @s trace_id

# ---- 归因：玩法写的 trace_att（一次性，读完即清） ----
scoreboard players operation #att trace_vals = @s trace_att
scoreboard players reset @s trace_att
execute if score #att trace_vals matches 1.. unless score @s trace_opp = #att trace_vals run scoreboard players set @s trace_oo 0
execute if score #att trace_vals matches 1.. unless score @s trace_opp = #att trace_vals run scoreboard players set @s trace_oh 0
execute if score #att trace_vals matches 1.. run scoreboard players operation @s trace_opp = #att trace_vals
# 只有「确实有人打」才记进交锋；环境伤害不该算成对手打的
execute if score #att trace_vals matches 1.. run scoreboard players operation @s trace_oi += #d_total trace_vals

# ---- 飘字：玩法自己的伤害数字（可选钩子） ----
data modify storage trace:data arg.f set from storage trace:data cfg.hook_float
execute if data storage trace:data arg.f run function trace:call_hook with storage trace:data arg

# ---- 双方明细 ----
scoreboard players set #pa trace_vals 0
execute if score #att trace_vals matches 1.. as @a if score @s trace_id = #att trace_vals run function trace:attack
function trace:side_def
execute if score #att trace_vals matches 1.. run function trace:calc

# ---- 环境伤害：抗性照样算，护甲不参与；反推原始伤害给个根据 ----
# 虚空 / 致命伤害在原版属于 bypasses_resistance，不吃抗性，也就不给「原始」这个数
scoreboard players set #envr trace_vals 0
execute if score #att trace_vals matches 0 if score #reslv trace_vals matches 1.. unless score #byp trace_vals matches 1 run scoreboard players set #envr trace_vals 1
execute if score #att trace_vals matches 0 run function trace:env_calc
# 没有攻击者时护甲不参与结算，面板里的减伤率不能冒充「护甲挡掉的」
execute unless score #att trace_vals matches 1.. run scoreboard players set #red trace_vals 0

# ---- 落成展示参数：h 是这一刻，last 留一份给 /trigger trace_panel set 2 ----
data modify storage trace:data b set value {p:"h"}
function trace:build with storage trace:data b
data modify storage trace:data last set from storage trace:data h
# 类别读完就清：这一击没有玩法给的类别时，下一击不会沿用上一击的
data remove storage trace:data ctx.kind

# ---- 提示：打的人看命中构成，挨打的人看减伤构成 ----
execute if score #att trace_vals matches 1.. as @a if score @s trace_id = #att trace_vals run function trace:msg_hit with storage trace:data h
execute if score #att trace_vals matches 1.. run function trace:msg_hurt with storage trace:data h
execute if score #envr trace_vals matches 1 run function trace:msg_hurt_er with storage trace:data h
execute unless score #att trace_vals matches 1.. unless score #envr trace_vals matches 1 run function trace:msg_hurt_e with storage trace:data h

